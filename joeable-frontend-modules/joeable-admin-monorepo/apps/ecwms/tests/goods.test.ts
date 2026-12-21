import type { ExtFieldConfigRow } from '../src/api/basedata/ext-field-config/model';
import type { SkuSave } from '../src/api/basedata/sku/model';

import { effectScope } from 'vue';

import { describe, expect, it, vi } from 'vitest';

import {
  useCatalogEditor,
  useCatalogRecord,
} from '../src/components/basedata/use-catalog-editor';
import {
  controls,
  draft,
  validateConfig,
} from '../src/views/basedata/ext-field-config/fields';
import { checkPack } from '../src/views/basedata/pack/components/quantities';
import {
  productFilters,
  propertyLabel,
} from '../src/views/basedata/sku/components/properties';
import {
  payload,
  skuDraft,
  validateSku,
} from '../src/views/basedata/sku/components/sku-form';

vi.mock('#/api/basedata/ext-field-config', () => ({
  listExtFieldConfigs: vi.fn(),
}));
vi.mock('@joeable/core/locales', () => ({ $t: (key: string) => key }));
const { discard } = vi.hoisted(() => ({ discard: vi.fn() }));
vi.mock('vue-router', () => ({ onBeforeRouteLeave: vi.fn() }));
vi.mock('@vben/common-ui', () => ({ confirm: discard }));
vi.mock('antdv-next', () => ({ message: { success: vi.fn() } }));

it('后返回的旧详情不能覆盖新增页面', async () => {
  const scope = effectScope();
  const first = Promise.withResolvers<string>();
  const lookup = scope.run(() => useCatalogRecord(() => first.promise));
  if (!lookup) throw new Error('详情加载器未初始化');
  const pending = lookup.open('1', 'edit');
  await lookup.open();
  first.resolve('旧数据');
  await pending;
  expect(lookup.editor.value).toEqual({ mode: 'create' });
  scope.stop();
});

it('保存进行中阻止关闭和重复提交，失败后保留内容，可再次保存', async () => {
  const editor = useCatalogEditor('create', () => ({ packName: '' }));
  editor.model.value.packName = '包装';
  const pending = Promise.withResolvers<string>();
  const write = vi
    .fn()
    .mockReturnValueOnce(pending.promise)
    .mockResolvedValueOnce('ok');
  const done = vi.fn();
  const saving = editor.submit(write, done);
  await editor.submit(write, done);
  expect(write).toHaveBeenCalledTimes(1);
  expect(await editor.canClose()).toBe(false);
  pending.reject(new Error('duplicate'));
  await saving;
  expect(done).not.toHaveBeenCalled();
  discard.mockRejectedValueOnce(new Error('continue'));
  expect(await editor.canClose()).toBe(false);
  expect(editor.model.value.packName).toBe('包装');
  await editor.submit(write, done);
  await editor.submit(write, done);
  expect(write).toHaveBeenCalledTimes(2);
  expect(done).toHaveBeenCalledTimes(1);
  expect(await editor.canClose()).toBe(true);
});

function product(): SkuSave {
  const item = skuDraft(undefined, 'client');
  item.skuCode = 'a001';
  item.skuName = '示例';
  item.qtyUnit = '001';
  item.packId = 'pack';
  item.packs = [
    {
      enabled: true,
      packId: 'pack',
      pack: {
        enabled: true,
        mainUnit: '001',
        packName: '示例',
        outerUnit: '002',
        outerQty: 24,
      },
    },
  ];
  return item;
}
function field(): ExtFieldConfigRow {
  return {
    ...draft(),
    extFieldConfigId: 'a',
    fieldName: 'color',
    displayName: '颜色',
    entrusterId: 'client',
    enabled: true,
    locked: true,
    version: 1,
    queryVisible: true,
    options: [{ code: '001', label: '蓝色' }],
    dataType: 'STRING',
    controlType: 'RADIO',
    createId: null,
    createName: null,
    createTime: null,
    updateId: null,
    updateName: null,
    updateTime: null,
  };
}
describe('包装与条码', () => {
  it('允许仅主单位，相同单位必须有相同倍率，空层不能填数量', () => {
    const pack = { mainUnit: '001', packName: '示例' };
    expect(checkPack(pack)).toBeUndefined();
    expect(
      checkPack({ ...pack, innerUnit: '001', innerQty: '1.000000' }),
    ).toBeUndefined();
    expect(checkPack({ ...pack, outerUnit: '001', outerQty: 6 })).toBe('ratio');
    expect(checkPack({ ...pack, palletQty: 0 })).toBe('pair');
  });
  it('定位重复条码、未配置层级和无效默认包装', () => {
    const sku = product();
    sku.barcodes.push({
      enabled: true,
      barcode: '001',
      packLevel: 'OUTER',
      packId: 'pack',
    });
    expect(validateSku(sku, [])).toBeUndefined();
    sku.barcodes.push({
      enabled: true,
      barcode: '001',
      packLevel: 'MAIN',
      packId: 'pack',
    });
    expect(validateSku(sku, [])).toMatchObject({ tab: 'barcodes', index: 1 });
    sku.barcodes.splice(0, 2, {
      enabled: true,
      barcode: '001',
      packLevel: 'INNER',
      packId: 'pack',
    });
    expect(validateSku(sku, [])).toMatchObject({ tab: 'barcodes', index: 0 });
    sku.packId = 'another';
    expect(validateSku(sku, [])).toMatchObject({
      tab: 'packs',
      error: 'defaultHelp',
    });
  });
  it('零值参与库存、重量和效期校验', () => {
    const sku = product();
    expect(validateSku({ ...sku, maxStock: 0, minStock: 2 }, [])).toMatchObject(
      { error: 'stockHelp' },
    );
    expect(
      validateSku(
        {
          ...sku,
          weightUnit: '005',
          convertedGrossWeight: 0,
          convertedNetWeight: 1,
        },
        [],
      ),
    ).toMatchObject({ error: 'weightHelp' });
    expect(
      validateSku(
        { ...sku, expiryType: 'RECEIPT', expiryDays: 2, expiryWarningDays: 3 },
        [],
      ),
    ).toMatchObject({ error: 'expiryHelp' });
  });
});
describe('委托人扩展属性', () => {
  it('检查标量控件、选项和必填可见性', () => {
    expect(Object.keys(controls)).toHaveLength(6);
    expect(validateConfig(field())).toBeUndefined();
    expect(
      validateConfig({ ...field(), required: true, formVisible: false }),
    ).toBe('visibleHelp');
    expect(validateConfig({ ...field(), controlType: 'DATE' })).toBe(
      'typeHelp',
    );
    expect(
      validateConfig({
        ...field(),
        options: [...field().options, ...field().options],
      }),
    ).toBe('optionsHelp');
    expect(propertyLabel(field(), '001')).toBe('蓝色');
  });
  it('保留布尔 false、数字 0，跨委托人筛选排除旧字段', () => {
    const filters = {
      page: 1,
      pageSize: 20,
      entrusterId: 'client',
      attribute_a: 0,
      attribute_b: 0,
      attribute_old: 'old',
    };
    const fields: ExtFieldConfigRow[] = [
      { ...field(), fieldName: 'gift', dataType: 'BOOLEAN' },
      {
        ...field(),
        extFieldConfigId: 'b',
        fieldName: 'count',
        dataType: 'INTEGER',
      },
    ];
    expect(productFilters(filters, fields)).toEqual({
      page: 1,
      pageSize: 20,
      entrusterId: 'client',
      skuExtJson: '{"gift":false,"count":0}',
    });
    expect(productFilters({ ...filters, entrusterId: 'new' }, fields)).toEqual({
      page: 1,
      pageSize: 20,
      entrusterId: 'new',
    });
  });
  it('只提交表单显示且已填写的属性，明确清空使用 null', () => {
    const sku = product();
    sku.skuExtJson = { color: '001', old: '历史' };
    expect(payload(sku, [field()]).skuExtJson).toEqual({ color: '001' });
    expect(
      payload(sku, [{ ...field(), formVisible: false }]).skuExtJson,
    ).toEqual({});
    sku.skuExtJson.color = null;
    expect(payload(sku, [field()]).skuExtJson).toEqual({ color: null });
  });
});
