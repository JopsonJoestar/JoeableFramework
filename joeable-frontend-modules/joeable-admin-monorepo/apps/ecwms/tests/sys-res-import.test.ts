import type { SetupContext } from 'vue';

import { createApp, h, nextTick, shallowRef } from 'vue';

import { SysDictCode } from '@joeable/admin/api/basedata/sys-dict/model';
import logging from '@joeable/admin/resources/logging.json';
import config from '@joeable/admin/resources/rights.json';
import { applicationKey } from '@joeable/core';
import { requestClient } from '@joeable/core/api/request';
import designer from '@joeable/designer/resources/designer.json';
import { joeDictKey } from '@joeable/ui';
import { message } from 'antdv-next';
import {
  afterEach,
  assert,
  beforeEach,
  describe,
  expect,
  it,
  vi,
} from 'vitest';

import SysResImportModal from '../../../packages/business/admin/src/views/rights/sys-res/components/import-modal.vue';
import { application, basedata } from '../src/application';
import analysis from '../src/resources/analysis.json';
import cost from '../src/resources/cost.json';
import locin from '../src/resources/locin.json';
import locner from '../src/resources/locner.json';
import locout from '../src/resources/locout.json';
import pda from '../src/resources/pda.json';
import rule from '../src/resources/rule.json';
import stock from '../src/resources/stock.json';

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
vi.mock('@joeable/core/store', () => ({ useAuthStore: () => auth }));
vi.mock('@joeable/core/locales', () => ({ $t: (key: string) => key }));
vi.mock('@joeable/core/adapter/form', () => ({
  useVbenForm: () => [
    {
      setup(
        _props: unknown,
        { slots }: { slots: Record<string, () => unknown> },
      ) {
        return () => [slots.source?.(), slots.configuration?.()];
      },
    },
  ],
}));
vi.mock('@joeable/core/adapter/vxe-table', () => ({
  useVbenVxeGrid: () => {
    type Row = { path: string; message?: string };
    const rows = shallowRef<Row[]>([]);
    return [
      () =>
        h(
          'table',
          rows.value.map((row) =>
            h('tr', [h('td', row.path), h('td', row.message)]),
          ),
        ),
      {
        setGridOptions: ({ data }: { data: Row[] }) => {
          rows.value = data;
        },
      },
    ];
  },
}));
let beforeUpload: (file: File) => boolean;
vi.mock('antdv-next', () => ({
  message: { error: vi.fn() },
  Alert: 'aside',
  Button: 'button',
  Upload: {
    props: ['beforeUpload'],
    setup(props: { beforeUpload: typeof beforeUpload }) {
      beforeUpload = props.beforeUpload;
      return () => h('span');
    },
  },
  Segmented: {
    emits: ['update:value'],
    setup(
      _props: unknown,
      { emit }: { emit: (event: string, value: number) => void },
    ) {
      return () => [
        h('button', { onClick: () => emit('update:value', 0) }, 'builtin'),
        h('button', { onClick: () => emit('update:value', 1) }, 'local'),
      ];
    },
  },
  Select: (
    props: {
      mode: string;
      'onUpdate:value': (value: string[]) => void;
      options: { label: string; value: string }[];
      value: string[];
    },
    { slots }: SetupContext,
  ) =>
    slots.popupRender?.(
      h(
        'div',
        { 'data-mode': props.mode },
        props.options.map(({ label, value }) => {
          const selected = props.value.includes(value);
          return h(
            'button',
            {
              'aria-pressed': selected,
              onClick: () =>
                props['onUpdate:value'](
                  selected
                    ? props.value.filter((path) => path !== value)
                    : [...props.value, value],
                ),
            },
            label,
          );
        }),
      ),
    ),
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
  const allConfigs = {
    treeCode: config.treeCode,
    children: [
      ...analysis.children,
      ...config.children,
      ...designer.children,
      ...basedata.children,
      ...rule.children,
      ...locin.children,
      ...locner.children,
      ...locout.children,
      ...stock.children,
      ...cost.children,
      ...logging.children,
    ],
  };

  async function click(label: string) {
    const button = [...container.querySelectorAll('button')].find(
      (element) => element.textContent?.trim() === label,
    );
    assert.isDefined(button, label);
    button.click();
    await nextTick();
  }

  function respond(code: number, data: unknown) {
    request.mockImplementationOnce(async (options) => ({
      config: options,
      headers: {},
      status: 200,
      statusText: 'OK',
      data: { code, message: '请求失败', data },
    }));
  }

  function mount(treeCode = config.treeCode) {
    app = createApp(SysResImportModal, {
      treeCode,
      treeLabel: treeCode === config.treeCode ? '网页后台' : '手持终端',
      onSaved: saved,
    });
    app.provide(applicationKey, application);
    app.provide(joeDictKey, {
      items: new Map([
        [
          SysDictCode.SYS_RES_IMPORT_ACTION,
          [
            { code: 'CREATE', label: '新增', enabled: true, color: null },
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
  }

  beforeEach(() => {
    vi.clearAllMocks();
    requestClient.instance.defaults.adapter = request;
    mount();
  });
  afterEach(() => app.unmount());

  it('默认全选网页后台的十一份配置，重复确认只合并提交一次，关闭结果后才刷新', async () => {
    await nextTick();
    expect(
      container.querySelectorAll(
        '[data-mode="multiple"] [aria-pressed="true"]',
      ),
    ).toHaveLength(11);
    expect(request).not.toHaveBeenCalled();
    respond(0, { created: 37, skipped: 0, conflicts: 0, items: [] });
    await Promise.all([dialog.onConfirm(), dialog.onConfirm()]);
    await nextTick();
    expect(request).toHaveBeenCalledExactlyOnceWith(
      expect.objectContaining({
        url: '/rights/sys-res/import',
        data: JSON.stringify(allConfigs),
        responseReturn: 'data',
      }),
    );
    expect(container.textContent).toMatch(/新增\s*37/);
    expect(saved).not.toHaveBeenCalled();
    dialog.onClosed();
    expect(saved).toHaveBeenCalledOnce();
  });

  it('只保留权限管理时仍提交原配置，切换来源保留内置选择', async () => {
    await click('admin.sysRes.importGroups.baseData');
    await click('rule.title');
    await click('stock.inbound');
    await click('stock.internal');
    await click('stock.outbound');
    await click('analysis.title');
    await click('designer.area');
    await click('stock.title');
    await click('stock.cost');
    await click('admin.sysRes.importGroups.logging');
    await click('local');
    await click('builtin');
    expect(request).not.toHaveBeenCalled();
    respond(0, { created: 0, skipped: 27, conflicts: 0, items: [] });
    await dialog.onConfirm();
    expect(request).toHaveBeenCalledExactlyOnceWith(
      expect.objectContaining({ data: JSON.stringify(config) }),
    );
    expect(container.textContent).toMatch(/已跳过\s*27/);
  });

  it('清空后禁止提交，反向勾选仍按照选项顺序合并基础资料和日志管理', async () => {
    await click('common.action.clear');
    const dialogElement = container.querySelector('section');
    assert.isNotNull(dialogElement);
    expect(dialogElement.getAttribute('confirm-disabled')).toBe('true');
    await dialog.onConfirm();
    await click('admin.sysRes.importGroups.logging');
    await click('admin.sysRes.importGroups.baseData');
    expect(dialogElement.getAttribute('confirm-disabled')).toBe('false');
    expect(request).not.toHaveBeenCalled();
    respond(0, { created: 10, skipped: 0, conflicts: 0, items: [] });
    await dialog.onConfirm();
    expect(request).toHaveBeenCalledExactlyOnceWith(
      expect.objectContaining({
        data: JSON.stringify({
          treeCode: config.treeCode,
          children: [...basedata.children, ...logging.children],
        }),
      }),
    );
    expect(container.textContent).toMatch(/新增\s*10/);
  });

  it('重新全选并导入已有资源时展示全部跳过的结果', async () => {
    await click('common.action.clear');
    await click('admin.sysRes.selectAllConfigs');
    expect(request).not.toHaveBeenCalled();
    respond(0, { created: 0, skipped: 37, conflicts: 0, items: [] });
    await dialog.onConfirm();
    expect(request).toHaveBeenCalledExactlyOnceWith(
      expect.objectContaining({ data: JSON.stringify(allConfigs) }),
    );
    expect(container.textContent).toMatch(/已跳过\s*37/);
  });

  it('任一内置配置缺少根节点时拒绝整批提交', async () => {
    const children = basedata.children;
    try {
      basedata.children = [];
      await dialog.onConfirm();
      expect(request).not.toHaveBeenCalled();
      expect(container.querySelector('aside')?.title).toBe(
        'admin.sysRes.invalidBuiltIn',
      );
    } finally {
      basedata.children = children;
    }
  });

  it('手持端只导入本树的作业操作，不导入网页菜单', async () => {
    app.unmount();
    mount('SYS_RES_PDA_TREE');
    await nextTick();
    expect(container.textContent).toContain('stock.handheld');
    respond(0, { created: 11, skipped: 0, conflicts: 0, items: [] });
    await dialog.onConfirm();
    expect(request).toHaveBeenCalledExactlyOnceWith(
      expect.objectContaining({ data: JSON.stringify(pda) }),
    );
  });

  it('当前树没有内置配置时直接选择本地文件', async () => {
    app.unmount();
    mount('NO_BUILTINS');
    expect(container.querySelector('[data-mode]')).toBeNull();
    const data = { ...config, treeCode: 'NO_BUILTINS' };
    beforeUpload(new File([JSON.stringify(data)], 'pda.json'));
    respond(0, { created: 27, skipped: 0, conflicts: 0, items: [] });
    await dialog.onConfirm();
    expect(request).toHaveBeenCalledExactlyOnceWith(
      expect.objectContaining({ data: JSON.stringify(data) }),
    );
  });

  it('本地 JSON 仅在确认后读取并提交，拒绝不匹配的资源树和超限文件', async () => {
    await click('local');
    expect(
      beforeUpload(
        new File(
          [JSON.stringify({ ...config, treeCode: 'OTHER' })],
          'wrong.json',
        ),
      ),
    ).toBe(false);
    await dialog.onConfirm();
    beforeUpload(new File([new Uint8Array(2 * 1024 * 1024 + 1)], 'large.json'));
    await dialog.onConfirm();
    expect(
      beforeUpload(new File([JSON.stringify(config)], 'config.json')),
    ).toBe(false);
    expect(request).not.toHaveBeenCalled();
    respond(0, { created: 27, skipped: 0, conflicts: 0, items: [] });
    await dialog.onConfirm();
    expect(request).toHaveBeenCalledExactlyOnceWith(
      expect.objectContaining({ data: JSON.stringify(config) }),
    );
  });

  it('本地 JSON 包含不支持的子菜单图标时在提交前阻止整批导入', async () => {
    await click('local');
    const data = structuredClone(config);
    data.children[0].children[0].routeMeta.icon =
      'https://example.invalid/icon.svg';
    beforeUpload(new File([JSON.stringify(data)], 'remote.json'));
    await dialog.onConfirm();
    await nextTick();
    expect(request).not.toHaveBeenCalled();
    expect(container.querySelector('aside')?.title).toBe(
      'admin.sysRes.invalidImportIcon',
    );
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
    expect(container.textContent).toContain('基础资料 / 文件管理');
    expect(container.textContent).toContain('日志管理 / 登录日志');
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
      expect(container.textContent).not.toContain(
        'admin.sysRes.importConflict',
      );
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
      'admin.sysRes.importUnconfirmed',
    );
    expect(request).toHaveBeenCalledOnce();
    dialog.onClosed();
    expect(saved).not.toHaveBeenCalled();
  });
});
