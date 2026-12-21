import type { Component, SetupContext } from 'vue';

import { createApp, h, nextTick, shallowRef } from 'vue';

import { globalShareState } from '@vben/common-ui';

import { initSetupVbenForm } from '@joeable/core/adapter/form';
import { afterEach, assert, beforeAll, expect, it, vi } from 'vitest';

import ExtEditor from '../src/views/basedata/ext-field-config/components/ext-field-config-editor.vue';
import PackEditor from '../src/views/basedata/pack/components/pack-editor.vue';
import Trial from '../src/views/basedata/pack/components/pack-trial-modal.vue';

const panel = vi.hoisted(() => ({
  submit: vi.fn<() => Promise<void>>(),
  write: vi.fn(),
  set: vi.fn<(key: string, value: unknown) => Promise<void>>(),
  warn: vi.fn(),
}));
vi.mock('@joeable/core/adapter/form', async (original) => {
  const module = await original<typeof import('@joeable/core/adapter/form')>();
  return {
    ...module,
    useVbenForm: (config: Parameters<typeof module.useVbenForm>[0]) => {
      const pair = module.useVbenForm(config);
      panel.set.mockImplementation((key, value) =>
        pair[1].setFieldValue(key, value),
      );
      return pair;
    },
  };
});
vi.mock('@joeable/core/adapter/vxe-table', () => ({
  useVbenVxeGrid: ({
    gridOptions,
  }: {
    gridOptions: {
      columns: { slots: { default: string }; visible?: boolean }[];
    };
  }) => {
    const rows = shallowRef<{ index: number }[]>([]);
    return [
      (_: unknown, { slots }: SetupContext) =>
        h(
          'div',
          { 'data-options': '' },
          rows.value.map((row) =>
            h(
              'div',
              { key: row.index },
              gridOptions.columns
                .filter((column) => column.visible !== false)
                .map((column) => slots[column.slots.default]?.({ row })),
            ),
          ),
        ),
      {
        setGridOptions({ data }: { data: { index: number }[] }) {
          rows.value = data;
        },
      },
    ];
  },
}));
vi.mock('@vben/common-ui', async (original) => {
  const module = await original<typeof import('@vben/common-ui')>();
  function popup({ onConfirm }: { onConfirm: () => Promise<void> }) {
    panel.submit.mockImplementation(onConfirm);
    return [
      (_: unknown, { slots }: SetupContext) => h('section', slots.default?.()),
      { open: vi.fn(), close: vi.fn(), lock: vi.fn(), unlock: vi.fn() },
    ];
  }
  return { ...module, useVbenDrawer: popup, useVbenModal: popup };
});
vi.mock('vue-router', async (original) => ({
  ...(await original<typeof import('vue-router')>()),
  onBeforeRouteLeave: vi.fn(),
}));
vi.mock('antdv-next', () => ({
  Button: 'button',
  Input: (props: { 'onUpdate:value': (value: string) => void }) =>
    h('input', {
      ...props,
      onInput: (event: Event) =>
        props['onUpdate:value']((event.target as HTMLInputElement).value),
    }),
  message: { success: vi.fn(), warning: panel.warn },
}));
vi.mock('@joeable/ui', () => ({
  JoeTableAction: ({
    actions,
  }: {
    actions: { onClick: () => void; text: string }[];
  }) => h('button', { onClick: actions[0]?.onClick }, actions[0]?.text),
}));
vi.mock('#/components/basedata', () => ({
  UnitSelect: () => h('select'),
  CustomerSelect: () => h('select'),
}));
vi.mock('#/api/basedata/pack', () => ({
  savePack: panel.write,
  convertPack: panel.write,
}));
vi.mock('#/api/basedata/ext-field-config', () => ({
  saveExtFieldConfig: panel.write,
}));
vi.mock('@joeable/core/locales', () => ({ $t: (key: string) => key }));

beforeAll(async () => {
  globalShareState.setComponents({
    Input: () => h('input'),
    InputNumber: () => h('input', { type: 'number' }),
    Switch: () => h('input', { type: 'checkbox' }),
    JoeDictSelect: () => h('select'),
    Textarea: () => h('textarea'),
  });
  await initSetupVbenForm();
});
const host = document.createElement('div');
let app: ReturnType<typeof createApp>;
afterEach(() => {
  app.unmount();
  host.remove();
  vi.clearAllMocks();
});
async function display(component: Component, props: Record<string, unknown>) {
  app = createApp(component, props);
  document.body.append(host);
  app.mount(host);
  await nextTick();
  const labels = host.querySelectorAll('label');
  expect(labels.length).toBeGreaterThan(0);
  for (const label of labels) expect(label.closest('.flex-row')).not.toBeNull();
}

it('包装通过横向表单提交，主单位倍率冲突时阻止保存', async () => {
  await display(PackEditor, {
    mode: 'edit',
    row: {
      packId: 'P',
      version: 0,
      packName: '标准',
      mainUnit: '001',
      innerUnit: '002',
      innerQty: 6,
    },
  });
  await panel.set('innerUnit', '001');
  await panel.submit();
  expect(panel.warn).toHaveBeenCalledWith('goods.ratio');
  expect(panel.write).not.toHaveBeenCalled();
  await panel.set('innerUnit', '002');
  await panel.submit();
  expect(panel.write).toHaveBeenCalledWith(
    expect.objectContaining({
      packId: 'P',
      version: 0,
      innerUnit: '002',
      innerQty: 6,
    }),
  );
});

it('清除包装层级后不带回旧倍率和单位', async () => {
  await display(PackEditor, {
    mode: 'edit',
    row: {
      packId: 'P',
      version: 0,
      packName: '标准',
      mainUnit: '001',
      outerUnit: '002',
      outerQty: 24,
    },
  });
  await panel.set('outerUnit', undefined);
  await panel.set('outerQty', null);
  await panel.submit();
  expect(panel.write).toHaveBeenCalledTimes(1);
  const [payload] = panel.write.mock.calls[0];
  expect(payload.outerUnit).toBeUndefined();
  expect(payload.outerQty).toBeNull();
});

it('试算只显示已有层级，输入改变后清空上次试算结果', async () => {
  await display(Trial, {
    row: { packId: 'P', packName: '标准', mainUnit: '001', outerUnit: '002' },
  });
  expect(host.querySelectorAll('input')).toHaveLength(2);
  panel.write.mockResolvedValueOnce(49);
  await panel.set('mainQty', 1);
  await panel.set('outerQty', 2);
  await panel.submit();
  await nextTick();
  expect(panel.write).toHaveBeenCalledWith({
    packId: 'P',
    mainQty: 1,
    outerQty: 2,
  });
  expect(host.textContent).toContain('49');
  await panel.set('outerQty', 3);
  await nextTick();
  expect(host.textContent).not.toContain('49');
});

it('切换扩展字段类型时同步控件，不提交已隐藏的选项', async () => {
  await display(ExtEditor, { mode: 'create' });
  await panel.set('entrusterId', 'client');
  await panel.set('fieldName', 'count');
  await panel.set('displayName', '数量');
  await panel.set('controlType', 'RADIO');
  await nextTick();
  expect(host.querySelector('[data-options]')).not.toBeNull();
  await panel.set('dataType', 'INTEGER');
  await nextTick();
  expect(host.querySelector('[data-options]')).toBeNull();
  await panel.submit();
  expect(panel.write).toHaveBeenCalledWith(
    expect.objectContaining({
      dataType: 'INTEGER',
      controlType: 'NUMBER',
      options: [],
    }),
  );
});

it('扩展字段锁定旧选项编码，必填时同步勾选表单显示', async () => {
  await display(ExtEditor, {
    mode: 'edit',
    row: {
      extFieldConfigId: 'F',
      version: 0,
      entrusterId: 'E',
      fieldName: 'color',
      displayName: '颜色',
      locked: true,
      formVisible: false,
      controlType: 'SELECT',
      dataType: 'STRING',
      options: [{ code: '01', label: '蓝色' }],
    },
  });
  const first = host.querySelector('[data-options] input');
  assert.instanceOf(first, HTMLInputElement);
  expect(first.disabled).toBe(true);
  expect(host.textContent).not.toContain('goods.remove');
  const add = [...host.querySelectorAll('button')].find(
    (button) => button.textContent === 'goods.addOption',
  );
  assert.instanceOf(add, HTMLButtonElement);
  add.click();
  add.click();
  await nextTick();
  const optionInputs = host.querySelectorAll('[data-options] input');
  expect(optionInputs).toHaveLength(6);
  for (const [index, value] of [
    [1, '深蓝色'],
    [4, '002'],
    [5, '黄色'],
  ] as const) {
    const input = optionInputs[index];
    assert.instanceOf(input, HTMLInputElement);
    expect(input.disabled).toBe(false);
    input.value = value;
    input.dispatchEvent(new Event('input'));
  }
  const remove = host.querySelector('[data-options] button');
  assert.instanceOf(remove, HTMLButtonElement);
  remove.click();
  await nextTick();
  expect(host.querySelectorAll('[data-options] input')).toHaveLength(4);
  await panel.set('required', true);
  await nextTick();
  await panel.submit();
  expect(panel.write).toHaveBeenCalledWith(
    expect.objectContaining({
      formVisible: true,
      required: true,
      options: [
        { code: '01', label: '深蓝色' },
        { code: '002', label: '黄色' },
      ],
    }),
  );
});

it('扩展字段详情只读，不能新增、修改或移除选项', async () => {
  await display(ExtEditor, {
    mode: 'detail',
    row: {
      controlType: 'RADIO',
      dataType: 'STRING',
      options: [{ code: 'A', label: 'A' }],
    },
  });
  expect(host.querySelectorAll('[data-options] input:disabled')).toHaveLength(
    2,
  );
  expect(host.textContent).not.toContain('goods.remove');
  expect(host.textContent).not.toContain('goods.addOption');
  await panel.submit();
  expect(panel.write).not.toHaveBeenCalled();
});
