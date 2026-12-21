import type { SetupContext } from 'vue';

import { createApp, h, shallowRef } from 'vue';

import { Modal } from 'antdv-next';
import { afterEach, assert, expect, it, vi } from 'vitest';

import SysOrg from '../src/views/rights/sys-org/index.vue';

const { get, post } = vi.hoisted(() => ({ get: vi.fn(), post: vi.fn() }));
vi.mock('antdv-next', async () => {
  const { default: Modal } = await import('antdv-next/dist/modal/index');
  return {
    Button: 'button',
    useResponsive: () => ({ laptop: shallowRef(true) }),
    Modal,
    Tag: 'span',
    message: { success: vi.fn() },
  };
});
vi.mock('@vben/icons', () => ({
  ChevronsDown: 'span',
  LayoutGrid: 'span',
  List: 'span',
  Plus: 'span',
  RotateCw: 'span',
}));
vi.mock('@joeable/core/api/request', () => ({ requestClient: { get, post } }));
vi.mock('@joeable/core/locales', () => ({ $t: (key: string) => key }));
vi.mock('@joeable/core/hooks/use-sys-rights', () => ({
  useSysRights: () => ({
    currentRights: { value: { sysOrgId: 'current' } },
    isAdmin: { value: true },
    hasPermission: () => true,
  }),
}));
vi.mock('@vben/preferences', () => ({
  usePreferences: () => ({
    isMobile: { value: false },
    locale: { value: 'zh-CN' },
  }),
}));
vi.mock('@joeable/ui', async (importOriginal) => ({
  ...(await importOriginal<typeof import('@joeable/ui')>()),
  JoeDictTag: 'span',
}));
vi.mock('../src/views/rights/sys-org/components/sys-org-editor.vue', () => ({
  default: 'div',
}));
const query = vi.hoisted(() => ({
  submit: vi.fn<(values: Record<string, unknown>) => Promise<void>>(),
  rows: vi.fn(),
}));
vi.mock('@joeable/core/adapter/form', () => ({
  getEnabledFilterSchema: vi.fn(),
  queryFormOptions: {},
  useVbenForm: ({
    handleSubmit,
  }: {
    handleSubmit: (values: Record<string, unknown>) => Promise<void>;
  }) => {
    query.submit.mockImplementation(handleSubmit);
    return ['form', {}];
  },
}));
vi.mock('@vben/common-ui', () => ({
  Page: 'main',
}));
vi.mock('@joeable/core/adapter/vxe-table', () => ({
  useVbenVxeGrid: () => {
    const rows = shallowRef<unknown[]>([]);
    return [
      (_: unknown, { slots }: SetupContext) =>
        h(
          'div',
          rows.value.map((row) => slots.actions?.({ row })),
        ),
      {
        grid: {
          loadData(data: unknown[]) {
            rows.value = data;
            query.rows(data);
          },
          setAllTreeExpand: vi.fn(),
          getTreeExpandRecords: () => [],
          clearTreeExpand: vi.fn(),
        },
        setLoading: vi.fn(),
      },
    ];
  },
}));

const host = document.createElement('div');
let app: ReturnType<typeof createApp>;

afterEach(async () => {
  Modal.destroyAll();
  app.unmount();
  host.remove();
  await vi.waitUntil(() => !document.querySelector('[role="dialog"]'));
  vi.clearAllMocks();
});

it('名称和编码各自匹配，状态与类型取交集，保留命中节点的祖先', async () => {
  get.mockResolvedValue([
    {
      sysOrgId: 'root',
      sysOrgName: '总组织',
      sysOrgCode: '001',
      enabled: true,
    },
    {
      sysOrgId: 'east',
      parentId: 'root',
      sysOrgName: 'East Depot',
      sysOrgCode: 'CN101',
      sysOrgType: 'D',
      enabled: false,
    },
    {
      sysOrgId: 'west',
      parentId: 'root',
      sysOrgName: 'West Depot',
      sysOrgCode: 'CN102',
      sysOrgType: 'D',
      enabled: true,
    },
  ]);
  app = createApp(SysOrg);
  app.mount(host);
  await vi.waitFor(() => expect(query.rows).toHaveBeenCalledOnce());
  await query.submit({ sysOrgName: 'cn101' });
  expect(query.rows).toHaveBeenLastCalledWith([]);
  await query.submit({ sysOrgCode: 'east' });
  expect(query.rows).toHaveBeenLastCalledWith([]);
  const both = { sysOrgName: 'EAST', sysOrgCode: 'cn10', sysOrgType: 'D' };
  await query.submit({ ...both, enabled: 0 });
  expect(query.rows).toHaveBeenLastCalledWith([
    expect.objectContaining({
      key: 'root',
      children: [expect.objectContaining({ key: 'east' })],
    }),
  ]);
  await query.submit({ ...both, enabled: 1 });
  expect(query.rows).toHaveBeenLastCalledWith([]);
  expect(get).toHaveBeenCalledOnce();
});

it('总组织保留详情，不能停用或删除', async () => {
  get.mockResolvedValue([
    {
      sysOrgId: 'root',
      sysOrgCode: '001',
      sysOrgName: '总组织',
      enabled: true,
    },
  ]);
  document.body.append(host);
  app = createApp(SysOrg);
  app.mount(host);
  await vi.waitFor(() =>
    expect(host.textContent).toContain('common.action.detail'),
  );
  expect(host.textContent).not.toContain('common.action.more');
  expect(host.textContent).not.toContain('common.action.delete');
  expect(post).not.toHaveBeenCalled();
});

async function openDialog(sysOrgId: string, enabled: boolean) {
  get.mockResolvedValue([{ sysOrgId, sysOrgName: '仓储部', enabled }]);
  document.body.append(host);
  app = createApp(SysOrg);
  app.mount(host);
  const action = enabled ? 'common.action.disable' : 'common.action.enable';
  const more = await vi.waitUntil(() =>
    [...host.querySelectorAll('button')].find(
      (b) => b.textContent === 'common.action.more',
    ),
  );
  more.click();
  const entry = await vi.waitUntil(() =>
    [...document.querySelectorAll<HTMLElement>('[role="menuitem"]')].find(
      (b) => b.textContent?.trim() === action,
    ),
  );
  entry.click();
  return vi.waitUntil(() =>
    document.querySelector<HTMLElement>('[role="dialog"]'),
  );
}

it.each([
  ['warehouse', 'admin.sysOrg.disableWarning'],
  ['current', 'admin.sysOrg.currentOrgWarning'],
])('停用 %s 时提示撤销额外授权，取消不提交', async (id, warning) => {
  const dialog = await openDialog(id, true);
  expect(dialog.textContent).toContain(warning);
  expect(dialog.textContent).toContain('admin.sysOrg.revokeWarning');
  const cancel = dialog.querySelector('button');
  assert.isNotNull(cancel);
  cancel.click();
  await vi.waitFor(() =>
    expect(document.querySelector('[role="dialog"]')).toBeNull(),
  );
  expect(post).not.toHaveBeenCalled();
  expect(get).toHaveBeenCalledTimes(1);
});

it.each([true, false])(
  '切换启用状态 %s 仅确认后提交并刷新',
  async (enabled) => {
    const dialog = await openDialog('warehouse', enabled);
    expect(dialog.textContent?.includes('admin.sysOrg.revokeWarning')).toBe(
      enabled,
    );
    expect(post).not.toHaveBeenCalled();
    const ok = [...dialog.querySelectorAll('button')].find((b) =>
      b.textContent?.startsWith('common.action.'),
    );
    assert.isDefined(ok);
    expect(ok.className.includes('danger')).toBe(enabled);
    ok.click();
    await vi.waitFor(() => expect(get).toHaveBeenCalledTimes(2));
    expect(post).toHaveBeenCalledExactlyOnceWith('/rights/sys-org/enabled', {
      sysOrgId: 'warehouse',
      enabled: !enabled,
    });
  },
);
