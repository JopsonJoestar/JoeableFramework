import type { Component, SetupContext } from 'vue';

import { createApp, effectScope, h, nextTick, ref } from 'vue';

import { useTableActions } from '@joeable/core/hooks/use-table-actions';
import { afterEach, assert, beforeEach, expect, it, vi } from 'vitest';

import StockSelect from '../src/components/stock/stock-select.vue';
import GroupDrawer from '../src/views/locout/job-wave/components/locout-job-wave-group-drawer.vue';
import LoadEditor from '../src/views/locout/load/components/locout-load-editor.vue';
import { useLocoutExecutionGrid } from '../src/views/locout/shared/execution/use-locout-execution-grid';

const ui = vi.hoisted(() => ({
  stock: vi.fn(),
  preview: vi.fn(),
  confirm: vi.fn(),
  warning: vi.fn(),
  page: vi.fn(),
  choose: vi.fn(),
  change: vi.fn(),
  setField: vi.fn(),
  loadLines: vi.fn(),
  submit: vi.fn(),
  create: vi.fn(),
  resetPage: vi.fn(),
  resetReserve: vi.fn(),
  fields: { warehouseId: 'A', automatic: 'manual' },
  rows: vi.fn(),
}));

vi.mock('@joeable/core/locales', () => ({ $t: (key: string) => key }));
vi.mock('@joeable/core/hooks/use-sys-rights', () => ({
  useSysRights: () => ({ hasPermission: () => true }),
}));
const laptop = ref(true);
vi.mock('@vben/preferences', () => ({
  usePreferences: () => ({ isMobile: ref(false), locale: ref('en-US') }),
}));
vi.mock('#/components/basedata', () => ({
  WarehouseSelect: {},
  VehicleSelect: {},
}));
vi.mock('#/api/stock/item', () => ({ stockDetails: ui.stock }));
vi.mock('#/api/locout/load', () => ({ loadCandidates: vi.fn() }));
vi.mock('#/api/locout/job-wave', () => ({
  waveCandidates: vi.fn(),
  previewWave: ui.preview,
  createWave: ui.create,
}));
vi.mock('#/components/stock/stock-label', () => ({
  label: (name: string) => name,
}));
vi.mock('@joeable/ui', () => ({ JoeDictTag: 'span', JoeTableAction: 'span' }));
vi.mock('antdv-next', () => ({
  useResponsive: () => ({ laptop }),
  Button: 'button',
  InputNumber: 'input',
  Checkbox: 'input',
  message: { warning: ui.warning },
}));
vi.mock('@vben/common-ui', () => ({
  confirm: ui.confirm,
  useVbenDrawer: () => ['section', { open: vi.fn() }],
  useVbenModal: (opts: { onOpened: () => void; onConfirm: () => void }) => {
    ui.submit.mockImplementation(opts.onConfirm);
    return ['section', { open: opts.onOpened, close: vi.fn() }];
  },
}));
vi.mock('#/hooks/use-operation-drawer', () => ({
  useOperationDrawer: ({ submit }: { submit: () => Promise<boolean> }) => {
    ui.submit.mockImplementation(submit);
    return { Drawer: 'section', busy: ref(false) };
  },
}));
vi.mock('@joeable/core/adapter/form', () => ({
  useVbenForm: ({ handleValuesChange }: { handleValuesChange: () => void }) => {
    ui.change.mockImplementation(handleValuesChange);
    return [
      'div',
      { getValues: async () => ui.fields, setFieldValue: ui.setField },
    ];
  },
}));

// 保留真实的查询代理、选择和提交逻辑，只替换表格渲染及网络边界。
vi.mock('@joeable/core/adapter/vxe-table', () => ({
  useVbenVxeGrid({
    gridOptions,
    gridEvents,
  }: {
    gridOptions: {
      proxyConfig?: {
        ajax: { beforeQuery: (ctx: unknown) => Promise<boolean> };
      };
    };
    gridEvents?: { checkboxChange: () => void };
  }) {
    const grid = {
      loadData: ui.loadLines,
      getCheckboxRecords: ui.rows,
      getCheckboxReserveRecords: () => [],
      clearCheckboxRow: ui.resetPage,
      clearCheckboxReserve: ui.resetReserve,
    };
    const proxy = gridOptions.proxyConfig;
    if (proxy) {
      ui.page.mockImplementation((currentPage = 1) =>
        proxy.ajax.beforeQuery({
          $grid: grid,
          page: { currentPage, pageSize: 20 },
        }),
      );
    }
    if (gridEvents) ui.choose.mockImplementation(gridEvents.checkboxChange);
    return [
      (_: unknown, { slots }: SetupContext) =>
        h('div', [slots['toolbar-tools']?.(), slots.empty?.()]),
      {
        grid,
        query: ui.page,
        setLoading: vi.fn(),
        formApi: {
          getValues: async () => ui.fields,
          getLatestSubmissionValues: () => ({ ...ui.fields }),
        },
      },
    ];
  },
}));

const root = document.createElement('div');
let app: ReturnType<typeof createApp>;
function mount(component: Component, props: Record<string, unknown> = {}) {
  app = createApp(component, { warehouseId: 'A', ...props });
  app.mount(root);
}
function button(label: string) {
  const el = [...root.querySelectorAll('button')].find((node) =>
    node.textContent?.includes(label),
  );
  assert.isDefined(el);
  return el;
}
beforeEach(() => {
  vi.resetAllMocks();
  laptop.value = true;
  ui.fields = { warehouseId: 'A', automatic: 'manual' };
  ui.rows.mockReturnValue([]);
});
afterEach(() => app?.unmount());

it('平板收起固定列操作，查看入口保留，回到桌面恢复原布局', () => {
  const actions = useTableActions();
  const view = useTableActions('view');
  const desktopWidth = actions.actionWidth.value;
  laptop.value = false;
  expect(actions.maxVisible.value).toBe(0);
  expect(actions.actionWidth.value).toBeLessThan(desktopWidth);
  expect(view.maxVisible.value).toBeUndefined();
  laptop.value = true;
  expect(actions.maxVisible.value).toBeUndefined();
  expect(actions.actionWidth.value).toBe(desktopWidth);
});

it('无可选库存及失败时禁止勾选上一页，重试后保留跨页选择', async () => {
  const first = { stockItemId: 's1', freeQty: 3 };
  const second = { stockItemId: 's2', freeQty: 2 };
  const pending = Promise.withResolvers<unknown>();
  ui.stock
    .mockResolvedValueOnce({ items: [first], total: 22 })
    .mockReturnValueOnce(pending.promise)
    .mockResolvedValueOnce({ items: [], total: 0 })
    .mockResolvedValueOnce({
      items: [{ stockItemId: 's3', freeQty: 0 }],
      total: 1,
    })
    .mockResolvedValueOnce({ items: [second], total: 22 });
  const update = vi.fn();
  mount(StockSelect, { 'onUpdate:value': update });
  button('selectStock').click();
  await vi.waitFor(() => expect(button('selectPage').disabled).toBe(false));
  button('selectPage').click();
  await nextTick();
  expect(button('clearPage').disabled).toBe(false);
  const load = ui.page(2);
  await nextTick();
  expect(button('selectPage').disabled).toBe(true);
  ui.submit();
  pending.reject(new Error('offline'));
  await load;
  button('selectPage').click();
  ui.submit();
  expect(update).not.toHaveBeenCalled();
  button('common.message.retryHint').click();
  await vi.waitFor(() =>
    expect(root.textContent).toContain('common.message.noMatches'),
  );
  expect(button('selectPage').disabled).toBe(true);
  await ui.page();
  expect(button('selectPage').disabled).toBe(true);
  await ui.page(2);
  button('selectPage').click();
  ui.submit();
  expect(update).toHaveBeenCalledExactlyOnceWith([first, second]);
});

it('出库新增只允许使用本次成功查询的仓库', async () => {
  const scope = effectScope();
  const fetch = vi.fn().mockResolvedValue({ items: [], total: 0 });
  try {
    const grid = scope.run(() =>
      useLocoutExecutionGrid({ query: fetch, title: 'load', keyField: 'id' }),
    );
    assert.isDefined(grid);
    await expect(grid.warehouse()).resolves.toBeUndefined();
    await ui.page();
    await expect(grid.warehouse()).resolves.toBe('A');
    ui.fields.warehouseId = 'B';
    await expect(grid.warehouse()).resolves.toBeUndefined();
    fetch.mockRejectedValueOnce(new Error('offline'));
    await ui.page();
    await expect(grid.warehouse()).resolves.toBeUndefined();
    const request = ui.page();
    await expect(grid.warehouse()).resolves.toBeUndefined();
    await request;
    await expect(grid.warehouse()).resolves.toBe('B');
  } finally {
    scope.stop();
  }
});

it('切换挑选方式前确认，取消保留清单及勾选，确认清空本页和跨页', async () => {
  mount(LoadEditor);
  ui.change({ selectionMode: 'REVIEW' }, ['selectionMode']);
  await nextTick();
  expect(ui.confirm).not.toHaveBeenCalled();
  ui.rows.mockReturnValue([
    {
      locoutJobId: 'j1',
      locoutJobReviewItemId: 'i1',
      reviewQty: '100',
      reviewPiece: '10',
    },
  ]);
  ui.choose();
  await nextTick();
  button('locoutExecution.add').click();
  await vi.waitFor(() => expect(ui.resetReserve).toHaveBeenCalledOnce());
  ui.rows.mockReturnValue([{ locoutJobId: 'j2' }]);
  ui.choose();
  ui.confirm.mockRejectedValueOnce(new Error('cancel'));
  ui.change({ selectionMode: 'JOB' }, ['selectionMode']);
  await vi.waitFor(() =>
    expect(ui.setField).toHaveBeenCalledWith('selectionMode', 'REVIEW', false),
  );
  expect(ui.loadLines).toHaveBeenCalledTimes(1);
  expect(ui.resetPage).toHaveBeenCalledTimes(1);
  expect(ui.resetReserve).toHaveBeenCalledTimes(1);
  ui.confirm.mockResolvedValueOnce(undefined);
  ui.change({ selectionMode: 'JOB' }, ['selectionMode']);
  await vi.waitFor(() => expect(ui.loadLines).toHaveBeenLastCalledWith([]));
  expect(ui.resetPage).toHaveBeenCalledTimes(2);
  expect(ui.resetReserve).toHaveBeenCalledTimes(2);
  expect(button('locoutExecution.add').disabled).toBe(true);
});

it('同数量替换作业和修改组波方式使预览失效，旧响应不能恢复预览', async () => {
  mount(GroupDrawer);
  const delayed = Promise.withResolvers<unknown>();
  ui.rows.mockReturnValue([{ locoutJobId: 'j1', version: 1 }]);
  ui.choose();
  await nextTick();
  ui.preview
    .mockReturnValueOnce(delayed.promise)
    .mockResolvedValue([{ jobs: ['new-job'], orderCount: 1 }]);
  button('locoutExecution.preview').click();
  await vi.waitFor(() => expect(ui.preview).toHaveBeenCalledOnce());
  ui.rows.mockReturnValue([{ locoutJobId: 'j2', version: 1 }]);
  ui.choose();
  delayed.resolve([{ jobs: ['old-job'], orderCount: 1 }]);
  await delayed.promise;
  await nextTick();
  expect(root.textContent).not.toContain('old-job');
  button('locoutExecution.preview').click();
  await vi.waitFor(() => expect(root.textContent).toContain('new-job'));
  ui.fields.automatic = 'auto';
  ui.change();
  await nextTick();
  expect(root.textContent).not.toContain('new-job');
  await expect(ui.submit()).resolves.toBe(false);
  expect(ui.create).not.toHaveBeenCalled();
  button('locoutExecution.preview').click();
  await vi.waitFor(() => expect(root.textContent).toContain('new-job'));
  ui.rows.mockReturnValue([{ locoutJobId: 'j3', version: 2 }]);
  ui.choose();
  await nextTick();
  expect(root.textContent).not.toContain('new-job');
});
