import { createApp, nextTick } from 'vue';

import { joeDictKey } from '@joeable/ui';
import { message } from 'antdv-next';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { SysDictCode } from '../src/api/basedata/sys-dict/model';
import { requestClient } from '../src/api/request';
import config from '../src/resources/rights.json';
import SysResImportModal from '../src/views/rights/sys-res/components/import-modal.vue';

const request = vi.fn();
vi.mock('@vben/hooks', () => ({ useAppConfig: () => ({ apiURL: '/api' }) }));
vi.mock('@vben/preferences', () => ({
  preferences: { app: { locale: 'zh-CN' } },
}));
vi.mock('@vben/locales', () => ({
  $t: (key: string) => key,
  i18n: { global: { locale: { value: 'zh-CN' } } },
}));
vi.mock('@vben/stores', () => ({
  useAccessStore: () => ({ accessToken: 'admin', isAccessChecked: true }),
}));
const auth = vi.hoisted(() => ({ expire: vi.fn(), initialize: vi.fn() }));
vi.mock('#/store', () => ({ useAuthStore: () => auth }));
vi.mock('#/locales', () => ({ $t: (key: string) => key }));
vi.mock('antdv-next', () => ({
  message: { error: vi.fn() },
  Alert: 'aside',
  Segmented: 'div',
  Select: 'div',
  Tag: 'span',
}));

let dialog: { onClosed: () => void; onConfirm: () => Promise<void> };
vi.mock('@vben/common-ui', async (importOriginal) => {
  const { VbenCheckbox } =
    await importOriginal<typeof import('@vben/common-ui')>();
  return {
    VbenCheckbox,
    useVbenModal(options: typeof dialog) {
      dialog = options;
      const state = { submitting: false };
      return [
        'section',
        {
          store: { state },
          open: vi.fn(),
          setState: vi.fn(),
          lock() {
            state.submitting = true;
          },
          unlock() {
            state.submitting = false;
          },
        },
      ];
    },
  };
});

describe('资源 JSON 导入', () => {
  const container = document.createElement('div');
  const saved = vi.fn();
  const conflictResult = {
    created: 0,
    skipped: 0,
    conflicts: 1,
    items: [
      {
        path: '目录 / 用户',
        action: 'CONFLICT',
        message: '文件中路由名称重复',
      },
    ],
  };
  let app: ReturnType<typeof createApp>;

  function respond(code: number, data: unknown) {
    request.mockImplementationOnce(async (options) => ({
      config: options,
      headers: {},
      status: 200,
      statusText: 'OK',
      data: { code, message: '请求失败', data },
    }));
  }

  beforeEach(() => {
    vi.clearAllMocks();
    requestClient.instance.defaults.adapter = request;
    app = createApp(SysResImportModal, {
      treeCode: config.treeCode,
      treeLabel: '网页后台',
      onSaved: saved,
    });
    app.provide(joeDictKey, {
      items: new Map([
        [
          SysDictCode.SYS_RES_IMPORT_ACTION,
          [
            { code: 'SKIP', label: '已跳过', enabled: true, color: null },
            { code: 'CONFLICT', label: '冲突', enabled: true, color: 'red' },
          ],
        ],
      ]),
      loading: new Set<string>(),
      load: vi.fn(),
      refresh: vi.fn(),
    });
    app.mount(container);
  });
  afterEach(() => app.unmount());

  it('选择内置配置不发请求，重复确认只提交一次，关闭结果后才刷新', async () => {
    await nextTick();
    expect(request).not.toHaveBeenCalled();
    respond(0, { created: 0, skipped: 27, conflicts: 0, items: [] });
    await Promise.all([dialog.onConfirm(), dialog.onConfirm()]);
    await nextTick();
    expect(request).toHaveBeenCalledExactlyOnceWith(
      expect.objectContaining({
        url: '/rights/sys-res/import',
        data: JSON.stringify(config),
        responseReturn: 'data',
      }),
    );
    expect(container.textContent).toMatch(/已跳过\s*27/);
    expect(saved).not.toHaveBeenCalled();
    dialog.onClosed();
    expect(saved).toHaveBeenCalledOnce();
  });

  it('展示冲突路径和原因，关闭后不刷新', async () => {
    respond(4124, conflictResult);
    await dialog.onConfirm();
    await nextTick();
    expect(message.error).not.toHaveBeenCalled();
    expect(container.textContent).toContain('目录 / 用户');
    expect(container.textContent).toContain('文件中路由名称重复');
    expect(container.textContent).not.toContain('权限管理 / 组织管理');
    const toggle =
      container.querySelector<HTMLButtonElement>('[role="checkbox"]');
    if (!toggle) throw new Error('未显示只看冲突开关');
    toggle.click();
    await nextTick();
    expect(container.textContent).toContain('权限管理 / 组织管理');
    expect(container.textContent).toContain('目录 / 用户');
    toggle.click();
    await nextTick();
    expect(container.textContent).not.toContain('权限管理 / 组织管理');
    expect(request).toHaveBeenCalledOnce();
    dialog.onClosed();
    expect(saved).not.toHaveBeenCalled();
  });

  it.each([
    [4124, null],
    [4124, { created: 0, skipped: 0, conflicts: 1, items: [] }],
    [4001, null],
    [4003, null],
    [4009, conflictResult],
    [4102, conflictResult],
    [4103, conflictResult],
    [4104, conflictResult],
    [5003, null],
    [5101, conflictResult],
  ] as const)(
    '导入失败 %i 只有 4124 且明细有效才展示冲突，其余统一提示',
    async (code, data) => {
      respond(code, data);
      await dialog.onConfirm();
      await nextTick();
      expect(message.error).toHaveBeenCalledOnce();
      expect(auth.expire).toHaveBeenCalledTimes(code === 4001 ? 1 : 0);
      expect(auth.initialize).toHaveBeenCalledTimes(code === 4003 ? 1 : 0);
      expect(container.textContent).not.toContain('rights.importConflict');
      expect(container.textContent).not.toContain('目录 / 用户');
      expect(request).toHaveBeenCalledOnce();
      dialog.onClosed();
      expect(saved).not.toHaveBeenCalled();
    },
  );

  it('网络中断时提示结果未确认，不自动重试', async () => {
    request.mockRejectedValueOnce(new Error('Network Error'));
    await dialog.onConfirm();
    await nextTick();
    expect(container.querySelector('aside')?.title).toBe(
      'rights.importUnconfirmed',
    );
    expect(request).toHaveBeenCalledOnce();
    dialog.onClosed();
    expect(saved).not.toHaveBeenCalled();
  });
});
