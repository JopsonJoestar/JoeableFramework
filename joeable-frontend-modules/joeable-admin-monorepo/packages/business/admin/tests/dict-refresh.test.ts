import type { SetupContext } from 'vue';

import { createApp, h, nextTick, ref } from 'vue';

import { expect, it, vi } from 'vitest';

import Dictionaries from '../src/views/basedata/sys-dict/index.vue';

const data = vi.hoisted(() => ({
  page: vi.fn().mockResolvedValue({
    total: 2,
    items: [
      { sysDictId: 'a', sysDictCode: 'A' },
      { sysDictId: 'b', sysDictCode: 'B' },
    ],
  }),
  items: vi.fn().mockResolvedValue([]),
  refresh: vi.fn(),
  key: Symbol('source'),
}));
vi.mock('../src/api/basedata/sys-dict', () => ({ getSysDictPage: data.page }));
vi.mock('../src/api/basedata/sys-dict-item', () => ({
  listSysDictItems: data.items,
}));
vi.mock('@joeable/core/locales', () => ({ $t: (key: string) => key }));
vi.mock('@joeable/core/hooks/use-table-actions', () => ({
  useTableActions: () => ({ actionWidth: ref(200) }),
}));
vi.mock('@joeable/core/adapter/form', () => ({
  getEnabledFilterSchema: () => ({ fieldName: 'enabled' }),
  queryFormOptions: {},
  useVbenForm: () => ['form', {}],
}));
vi.mock('@joeable/core/adapter/vxe-table', () => ({
  useVbenVxeGrid: () => [
    (_: unknown, { slots }: SetupContext) =>
      h('div', slots['toolbar-tools']?.()),
    { setGridOptions: vi.fn() },
  ],
}));
vi.mock('@vben/common-ui', () => ({
  Page: 'main',
  useVbenModal: () => ['section', {}],
}));
vi.mock('@joeable/ui', () => ({
  joeDictKey: data.key,
  JoeCardList: {
    emits: ['update:modelValue'],
    setup(_: unknown, { emit }: SetupContext) {
      return () =>
        h('button', {
          id: 'switch',
          onClick: () => emit('update:modelValue', 'b'),
        });
    },
  },
  JoeTableAction: 'div',
}));
vi.mock('antdv-next', () => ({
  Button: 'button',
  Card: 'section',
  Input: 'input',
  Pagination: 'div',
  Tooltip: 'div',
  Tag: 'span',
}));
vi.mock(
  '../src/views/basedata/sys-dict/components/sys-dict-badges.vue',
  () => ({
    default: 'div',
  }),
);
vi.mock(
  '../src/views/basedata/sys-dict/components/sys-dict-editor.vue',
  () => ({
    default: {
      emits: ['closed', 'saved'],
      setup(_: unknown, { emit }: SetupContext) {
        return () =>
          h('button', {
            id: 'save',
            onClick: () => {
              emit('closed');
              emit('saved', 'a', 'A', 'item');
            },
          });
      },
    },
  }),
);
it.each([false, true])(
  '写入明细只刷新所属字典，保存时已切换字典 %s',
  async (switched) => {
    vi.clearAllMocks();
    const root = document.createElement('div');
    const app = createApp(Dictionaries);
    app.provide(data.key, { refresh: data.refresh });
    async function click(selector: string) {
      const button = root.querySelector<HTMLButtonElement>(selector);
      if (!button) throw new Error(selector);
      button.click();
      await nextTick();
    }
    try {
      app.mount(root);
      await vi.waitFor(() => expect(data.items).toHaveBeenCalledWith('a'));
      await click('[title="admin.sysDict.addItem"]');
      if (switched) await click('#switch');
      await click('#save');
      expect(data.page).toHaveBeenCalledOnce();
      expect(data.refresh).toHaveBeenCalledExactlyOnceWith('A');
      expect(data.items.mock.calls).toEqual([['a'], [switched ? 'b' : 'a']]);
    } finally {
      app.unmount();
    }
  },
);
