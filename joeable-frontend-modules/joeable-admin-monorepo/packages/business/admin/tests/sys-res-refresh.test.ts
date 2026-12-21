import type { SetupContext } from 'vue';

import { createApp, h, ref } from 'vue';

import { afterEach, beforeEach, expect, it, vi } from 'vitest';

import Resources from '../src/views/rights/sys-res/index.vue';

const state = vi.hoisted(() => ({
  auth: { initialize: vi.fn(), permissionRevision: 0 },
  access: { accessToken: 'current' },
  load: vi.fn(),
  rows: vi.fn(),
  save: vi.fn(),
}));
vi.mock('@joeable/core/store', () => ({ useAuthStore: () => state.auth }));
vi.mock('@vben/stores', () => ({ useAccessStore: () => state.access }));
vi.mock('@vben/preferences', () => ({
  usePreferences: () => ({ isMobile: ref(false) }),
}));
vi.mock('vue-router', () => ({
  useRoute: () => ({ name: 'SysRes', fullPath: '/resources', query: {} }),
  useRouter: () => ({}),
}));
vi.mock('@joeable/core/locales', () => ({ $t: (key: string) => key }));
vi.mock('../src/api/rights/sys-res', () => ({ getSysResTree: state.load }));
vi.mock('@joeable/core', () => ({
  useApplication: () => ({ businessViews: [] }),
}));
vi.mock('../src/hooks/use-sys-res-trees', () => ({
  useSysResTrees: () => ({
    treeOptions: ref([]),
    defaultTreeOption: ref({ value: 'test', website: true }),
  }),
}));
vi.mock('@joeable/core/hooks/use-table-actions', () => ({
  useTableActions: () => ({ actionWidth: ref(200) }),
}));
vi.mock('@joeable/core/adapter/form', () => ({
  getEnabledFilterSchema: vi.fn(),
  rangeQueryClass: '',
}));
vi.mock('@joeable/core/adapter/vxe-table', () => ({
  useVbenVxeGrid: () => [
    (_: unknown, { slots }: SetupContext) =>
      h('div', [slots['toolbar-tools']?.(), slots.empty?.()]),
    {
      grid: {
        loadData: state.rows,
        getTreeExpandRecords: () => [],
        clearTreeExpand: vi.fn(),
        setAllTreeExpand: vi.fn(),
      },
      setLoading: vi.fn(),
      setGridOptions: vi.fn(),
    },
  ],
}));
vi.mock('@vben/common-ui', () => ({ Page: 'main' }));
vi.mock('@joeable/ui', () => ({ JoeDictTag: 'span', JoeTableAction: 'div' }));
vi.mock('antdv-next', () => ({
  Button: 'button',
  message: { success: vi.fn() },
  Segmented: 'div',
  Select: 'div',
  Modal: {},
  Tag: 'span',
}));
vi.mock(
  '../src/views/rights/sys-res/components/sys-res-import-modal.vue',
  () => ({
    default: 'div',
  }),
);
vi.mock('../src/views/rights/sys-res/components/sys-res-editor.vue', () => ({
  default: {
    emits: ['closed', 'saved'],
    setup(_: unknown, { emit }: SetupContext) {
      return () =>
        h('button', {
          id: 'save',
          onClick: () => {
            state.save();
            emit('saved');
            emit('closed');
          },
        });
    },
  },
}));

const root = document.createElement('div');
let app: ReturnType<typeof createApp>;
async function click(selector: string) {
  const button = root.querySelector<HTMLButtonElement>(selector);
  if (!button) throw new Error(selector);
  button.click();
  await new Promise((resolve) => setTimeout(resolve, 0));
}
beforeEach(async () => {
  vi.clearAllMocks();
  state.auth.permissionRevision = 0;
  state.access.accessToken = 'current';
  state.load.mockResolvedValue({ children: [] });
  state.auth.initialize.mockResolvedValue(true);
  app = createApp(Resources);
  app.mount(root);
  await vi.waitUntil(() => state.rows.mock.calls.length > 0);
  await click('[title="admin.sysRes.addResource"]');
});
afterEach(() => app.unmount());

it('上下文失败后清空旧树，重试只刷新上下文和资源树', async () => {
  state.auth.initialize.mockResolvedValueOnce(false);
  await click('#save');
  expect(root.textContent).toContain('admin.sysRes.contextFailed');
  expect(state.load).toHaveBeenCalledOnce();
  expect(state.rows).toHaveBeenLastCalledWith([]);
  await click('button:not([title])');
  expect(state.auth.initialize).toHaveBeenCalledTimes(2);
  expect(state.load).toHaveBeenCalledTimes(2);
  expect(state.save).toHaveBeenCalledOnce();
});
it('资源树失败后只重试读树', async () => {
  state.load.mockRejectedValueOnce(new Error('offline'));
  await click('#save');
  expect(root.textContent).toContain('admin.sysRes.failed');
  await click('button:not([title])');
  expect(state.auth.initialize).toHaveBeenCalledOnce();
  expect(state.load).toHaveBeenCalledTimes(3);
  expect(state.save).toHaveBeenCalledOnce();
});
it.each(['permissions', 'session'])(
  '页面重挂或会话变化后停止刷新 %s',
  async (change) => {
    state.auth.initialize.mockImplementationOnce(async () => {
      if (change === 'permissions') state.auth.permissionRevision++;
      else state.access.accessToken = '';
      return change === 'permissions';
    });
    await click('#save');
    expect(state.load).toHaveBeenCalledOnce();
    expect(root.textContent).not.toContain('admin.sysRes.contextFailed');
  },
);
