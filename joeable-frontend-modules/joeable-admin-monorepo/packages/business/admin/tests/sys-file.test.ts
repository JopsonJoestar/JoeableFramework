import { useAccessStore } from '@vben/stores';

import { requestClient } from '@joeable/core/api/request';
import { createPinia, setActivePinia } from 'pinia';
import { assert, beforeEach, describe, expect, it, vi } from 'vitest';

import {
  deleteSysFileById,
  downloadSysFile,
  getSysFilePage,
  getSysFileThumbnail,
  maxUploadBytes,
  previewSysFile,
  uploadSysFile,
} from '../src/api/basedata/sys-file';
import { getSysUserAvatar } from '../src/api/rights/sys-user';
import basedata from '../src/resources/basedata.json';
import {
  buildFileQuery,
  formatFileSize,
  previewType,
} from '../src/views/basedata/sys-file/sys-file-presentation';

const { expire, initialize, error } = vi.hoisted(() => ({
  expire: vi.fn(),
  initialize: vi.fn(),
  error: vi.fn(),
}));
vi.mock('@vben/hooks', () => ({ useAppConfig: () => ({ apiURL: '/api' }) }));
vi.mock('@vben/locales', () => ({
  i18n: { global: { locale: { value: 'zh-CN' } } },
  $t: (s: string) => s,
}));
vi.mock('@vben/preferences', () => ({
  preferences: { app: { locale: 'zh-CN' } },
}));
vi.mock('@joeable/core/locales', () => ({ $t: (s: string) => s }));
vi.mock('@joeable/core/store', () => ({
  useAuthStore: () => ({ expire, initialize }),
}));
vi.mock('antdv-next', () => ({ message: { error } }));

describe('文件管理', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    setActivePinia(createPinia());
    useAccessStore().setAccessToken('file-session');
    useAccessStore().setIsAccessChecked(true);
  });
  it('基础资料菜单操作独立授权，上传无需功能权限', () => {
    const menu = basedata.children[0].children.find(
      (item) => item.routeName === 'SysFile',
    );
    if (!menu) throw new Error('缺少文件管理菜单');
    expect(menu.component).toBe('/basedata/sys-file/index');
    expect([menu, ...menu.children].map((item) => item.permission)).toEqual(
      ['Page', 'Preview', 'Download', 'DeleteById'].map(
        (action) => `Admin:BaseData:SysFile:${action}`,
      ),
    );
  });
  it('上传使用单文件表单、实际网络进度与取消信号，解包文件 ID', async () => {
    const progress = vi.fn();
    const { signal } = new AbortController();
    const file = new File(['sample'], '样例.txt', { type: 'text/plain' });
    requestClient.instance.defaults.adapter = async (config) => {
      expect(config.url).toBe('/basedata/sys-file/upload');
      expect(config.method).toBe('post');
      expect(config.timeout).toBe(0);
      expect(config.signal).toBe(signal);
      expect(config.data).toBeInstanceOf(FormData);
      expect(config.data.get('file').name).toBe(file.name);
      config.onUploadProgress?.({
        bytes: 5,
        loaded: 5,
        total: 20,
        lengthComputable: true,
      });
      return {
        config,
        data: { code: 0, data: { sysFileId: 'id', hasThumbnail: false } },
        headers: {},
        status: 200,
        statusText: 'OK',
      };
    };
    expect(await uploadSysFile(file, { signal, onProgress: progress })).toEqual(
      { sysFileId: 'id', hasThumbnail: false },
    );
    expect(progress.mock.calls).toEqual([[25]]);
  });

  it('拒绝空文件和超过 100 MiB 的文件，已取消的请求不发送', async () => {
    const adapter = vi.fn();
    requestClient.instance.defaults.adapter = adapter;
    await expect(uploadSysFile(new File([], 'empty'))).rejects.toThrow(
      RangeError,
    );
    const file = new File(['1'], 'file');
    Object.defineProperty(file, 'size', { value: maxUploadBytes + 1 });
    await expect(uploadSysFile(file)).rejects.toThrow(RangeError);
    await expect(
      uploadSysFile(new File(['1'], 'ok'), { signal: AbortSignal.abort() }),
    ).rejects.toBeDefined();
    expect(adapter).not.toHaveBeenCalled();
  });

  it('缩略图请求失败时由页面回退，服务端业务错误不弹窗', async () => {
    requestClient.instance.defaults.adapter = async (config) => {
      expect(config.url).toBe('/basedata/sys-file/thumbnail');
      expect(config.params).toEqual({ sysFileId: 'mine' });
      return {
        config,
        data: new Blob([JSON.stringify({ code: 4004 })], {
          type: 'application/json',
        }),
        headers: {},
        status: 200,
        statusText: 'OK',
      };
    };
    await expect(getSysFileThumbnail('mine')).rejects.toBeDefined();
    expect(error).not.toHaveBeenCalled();
  });

  it('分页、日期、对象筛选和删除请求使用约定参数', async () => {
    const params = buildFileQuery(
      { currentPage: 3, pageSize: 20 },
      {
        originalFileName: '单',
        fileExt: 'pdf',
        objectType: 'ORDER',
        objectId: '101',
        uploadDates: ['2026-01-01', '2026-01-03'],
      },
    );
    const calls: unknown[] = [];
    requestClient.instance.defaults.adapter = async (config) => {
      calls.push([config.method, config.url, config.params, config.data]);
      return {
        config,
        data: {
          code: 0,
          data: config.method === 'get' ? { items: [], total: 0 } : null,
        },
        headers: {},
        status: 200,
        statusText: 'OK',
      };
    };
    expect(await getSysFilePage(params)).toEqual({ items: [], total: 0 });
    expect(await deleteSysFileById('f1')).toBeNull();
    expect(calls).toEqual([
      [
        'get',
        '/basedata/sys-file/page',
        {
          page: 3,
          pageSize: 20,
          originalFileName: '单',
          fileExt: 'pdf',
          objectType: 'ORDER',
          objectId: '101',
          startDate: '2026-01-01',
          endDate: '2026-01-03',
        },
        undefined,
      ],
      [
        'post',
        '/basedata/sys-file/delete-by-id',
        { sysFileId: 'f1' },
        undefined,
      ],
    ]);
  });
  it.each([
    ['jpg', 'image'],
    ['WEBP', 'image'],
    ['PDF', 'pdf'],
    ['txt', 'text'],
    ['csv', 'text'],
    ['html', undefined],
    ['svg', undefined],
    ['zip', undefined],
    ['xlsx', undefined],
    [null, undefined],
  ])('扩展名 %s 的预览方式', (ext, kind) =>
    expect(previewType(ext)).toBe(kind),
  );
  it('文件大小区分零字节和未知大小', () => {
    expect(
      [null, undefined, -1, 0, 123, 1024, 1536, 1_048_576, 1_073_741_824].map(
        (bytes) => formatFileSize(bytes),
      ),
    ).toEqual([
      '',
      '',
      '',
      '0 B',
      '123 B',
      '1 KiB',
      '1.5 KiB',
      '1 MiB',
      '1 GiB',
    ]);
  });
  it('携带当前令牌获取预览与下载流', async () => {
    const blob = new Blob(['sample'], { type: 'text/plain' });
    const paths: string[] = [];
    requestClient.instance.defaults.adapter = async (config) => {
      expect(config.headers.Authorization).toBe('Bearer file-session');
      expect(config.responseType).toBe('blob');
      expect(config.timeout).toBe(0);
      expect(config.params).toEqual({ sysFileId: 'f1' });
      assert.isString(config.url);
      paths.push(config.url);
      return { config, data: blob, headers: {}, status: 200, statusText: 'OK' };
    };
    expect(await previewSysFile('f1')).toBe(blob);
    expect(await downloadSysFile('f1')).toBe(blob);
    expect(paths).toEqual([
      '/basedata/sys-file/preview',
      '/basedata/sys-file/download',
    ]);
  });
  it.each([4001, 4004, 5105])(
    '用户头像读取错误 %i 不弹窗且保持会话处理',
    async (code) => {
      requestClient.instance.defaults.adapter = async (config) => {
        expect(config.url).toBe('/rights/sys-user/avatar');
        expect(config.params).toEqual({ sysUserId: 'user', thumbnail: true });
        expect(config.headers.Authorization).toBe('Bearer file-session');
        return {
          config,
          data: new Blob([JSON.stringify({ code, message: '头像不可用' })], {
            type: 'application/json',
          }),
          headers: {},
          status: 200,
          statusText: 'OK',
        };
      };
      await expect(
        getSysUserAvatar('user', new AbortController().signal),
      ).rejects.toBeDefined();
      expect(error).not.toHaveBeenCalled();
      expect(expire).toHaveBeenCalledTimes(code === 4001 ? 1 : 0);
    },
  );

  it.each([4001, 4003, 4004, 5105])(
    '下载错误 %i 继续执行会话和错误处理',
    async (code) => {
      requestClient.instance.defaults.adapter = async (config) => ({
        config,
        data: new Blob([JSON.stringify({ code, message: '文件错误' })], {
          type: 'application/json;charset=UTF-8',
        }),
        headers: {},
        status: 200,
        statusText: 'OK',
      });
      await expect(downloadSysFile('missing')).rejects.toBeDefined();
      expect(error).toHaveBeenCalledTimes(1);
      expect(expire).toHaveBeenCalledTimes(code === 4001 ? 1 : 0);
      expect(initialize).toHaveBeenCalledTimes(code === 4003 ? 1 : 0);
    },
  );
});
