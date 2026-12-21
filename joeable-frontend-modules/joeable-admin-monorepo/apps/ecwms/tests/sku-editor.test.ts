import type { SetupContext } from 'vue';

import { createApp, h, nextTick } from 'vue';

import { globalShareState } from '@vben/common-ui';

import { initSetupVbenForm } from '@joeable/core/adapter/form';
import { afterEach, assert, beforeAll, expect, it, vi } from 'vitest';

import SkuEditor from '../src/views/basedata/sku/components/sku-editor.vue';

const { save, list } = vi.hoisted(() => ({ save: vi.fn(), list: vi.fn() }));
vi.mock('vue-router', async (original) => ({
  ...(await original<typeof import('vue-router')>()),
  onBeforeRouteLeave: vi.fn(),
}));
vi.mock('#/api/basedata/sku', () => ({ saveSku: save }));
vi.mock('#/api/basedata/ext-field-config', () => ({
  listExtFieldConfigs: list,
}));
vi.mock('#/components/basedata', () => ({
  UnitSelect: () => h('select'),
  CountrySelect: () => h('select'),
  CustomerSelect: () => h('select'),
  PackSelect: () => h('select'),
}));
vi.mock('@joeable/core/locales', () => ({ $t: (key: string) => key }));
vi.mock('@joeable/ui', () => ({
  JoeDictSelect: 'select',
  JoeTableAction: 'button',
}));
vi.mock('antdv-next', () => ({
  Button: 'button',
  Empty: 'div',
  Switch: 'input',
  Radio: 'input',
  Select: 'select',
  Input: 'input',
  Spin: (_: unknown, { slots }: SetupContext) => h('div', slots.default?.()),
  Tabs: (_: unknown, { attrs, emit }: SetupContext) =>
    h(
      'nav',
      (attrs.items as { key: string }[]).map(({ key }) =>
        h('button', { onClick: () => emit('update:activeKey', key) }, key),
      ),
    ),
  message: { warning: vi.fn(), success: vi.fn() },
}));
const host = document.createElement('div');
let app: ReturnType<typeof createApp>;
beforeAll(async () => {
  globalShareState.setComponents({
    Input: () => h('input'),
    InputNumber: (attrs: Record<string, unknown>, { emit }: SetupContext) =>
      h('input', {
        value: attrs.value,
        type: 'number',
        onInput: (event: Event) =>
          emit('update:value', (event.target as HTMLInputElement).value),
      }),
    Switch: () => h('input', { type: 'checkbox' }),
    JoeDictSelect: () => h('select'),
    Textarea: () => h('textarea'),
  });
  await initSetupVbenForm();
});
afterEach(() => {
  app.unmount();
  host.remove();
  vi.clearAllMocks();
});
function button(name: string) {
  const target = [...host.querySelectorAll('button')].find(
    (b) => b.textContent?.trim() === name,
  );
  assert.isDefined(target);
  target.click();
}
function field(name: string) {
  const label = [...host.querySelectorAll('label')].find((node) =>
    node.textContent?.includes(name),
  );
  assert.isDefined(label);
  const row = label.closest('.flex-row');
  assert.isNotNull(row);
  return row;
}
async function openEditor() {
  list.mockResolvedValue([
    {
      extFieldConfigId: 'X',
      fieldName: 'color',
      displayName: '颜色',
      formVisible: true,
      controlType: 'INPUT',
    },
  ]);
  app = createApp(SkuEditor, {
    mode: 'edit',
    row: {
      skuCode: '001',
      skuName: '商品',
      qtyUnit: '003',
      entrusterId: 'C',
      weightUnit: '001',
      packId: 'P',
      packs: [
        {
          packId: 'P',
          enabled: true,
          pack: { mainUnit: '003', enabled: true, packName: '单件' },
        },
      ],
      barcodes: [
        { packId: 'P', enabled: true, barcode: '0001', packLevel: 'MAIN' },
      ],
      skuExtJson: { color: 'blue' },
    },
  });
  document.body.append(host);
  app.mount(host);
  await nextTick();
  await nextTick();
}
it('商品主表、计量、海关、效期以及包装和扩展明细都由横向表单渲染', async () => {
  await openEditor();
  for (const key of [
    'goods.skuName',
    'goods.sizeUnit',
    'goods.skuLength',
    'goods.weightUnit',
    'goods.convertedNetWeight',
    'goods.convertedArea',
    'goods.volumeUnit',
    'goods.countryCode',
    'goods.expiryDays',
    'common.field.remark',
  ]) {
    expect(field(key).querySelector('input,select,textarea')).not.toBeNull();
  }
  for (const [tab, key] of [
    ['packs', 'goods.palletDesc'],
    ['barcodes', 'goods.barcode'],
    ['attributes', '颜色'],
  ] as const) {
    button(tab);
    await nextTick();
    expect(field(key).querySelector('input')).not.toBeNull();
  }
});
it('填入净重后切换分区，保存时仍提交实测值并保留扩展属性和明细', async () => {
  await openEditor();
  const input = field('goods.convertedNetWeight').querySelector('input');
  assert.isNotNull(input);
  input.value = '2.5';
  input.dispatchEvent(new Event('input'));
  await nextTick();
  button('customs');
  await nextTick();
  button('common.action.save');
  await vi.waitFor(() => expect(save).toHaveBeenCalledTimes(1));
  expect(save.mock.calls[0][0]).toMatchObject({
    convertedNetWeight: '2.5',
    skuCode: '001',
    skuExtJson: { color: 'blue' },
    barcodes: [{ barcode: '0001' }],
  });
});
