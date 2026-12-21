import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type {
  Fields,
  Kind,
  RuleField,
  Scope,
} from '#/api/rule/shared/configuration/model';

import { markRaw } from 'vue';

import { $t } from '@joeable/core/locales';

import {
  CountrySelect,
  CustomerSelect,
  PackSelect,
  SkuSelect,
  WareBinSelect,
  WarehouseSelect,
} from '#/components/basedata';

export const title = (field: string) => $t(`rule.${field}`);
const selection = {
  warehouseId: WarehouseSelect,
  entrusterId: CustomerSelect,
  carrierId: CustomerSelect,
  skuId: SkuSelect,
  wareBinId: WareBinSelect,
  countryCode: CountrySelect,
  packId: PackSelect,
};
type SelectKey = keyof typeof selection;
export function selector(
  fieldName: SelectKey,
  initial?: string,
  required = false,
  fixed = false,
  warehouseId?: string,
): VbenFormSchema {
  const schema: VbenFormSchema = {
    fieldName,
    label: title(fieldName),
    component: markRaw(selection[fieldName]),
    modelPropName: 'value',
    defaultValue: initial,
    rules: required ? 'required' : undefined,
    componentProps: {
      disabled: fixed,
      allowClear: !required,
      placeholder: required ? title(fieldName) : title('all'),
      warehouseId,
      customerType: fieldName === 'carrierId' ? 'CARRIER' : undefined,
    },
  };
  if (fieldName === 'skuId' || fieldName === 'entrusterId') {
    const sku = fieldName === 'skuId';
    schema.dependencies = {
      triggerFields: sku ? ['entrusterId', 'warehouseId'] : ['warehouseId'],
      resolve: ({ values }: { values: Record<string, string> }) => ({
        componentProps: {
          // 筛选条件改变时重建远程选择器，避免初次联动清掉档案已有值。
          key: JSON.stringify([
            warehouseId ?? values.warehouseId,
            sku ? values.entrusterId : undefined,
          ]),
          warehouseId: warehouseId ?? values.warehouseId,
          entrusterId: sku ? values.entrusterId : undefined,
          customerType: sku ? undefined : 'ENTRUSTER',
          disabled: fixed || (sku && !values.entrusterId),
          allowClear: !required,
          placeholder: required ? title(fieldName) : title('all'),
        },
      }),
    };
  }
  return schema;
}
export function scopeFields(
  kind: Kind,
  scope: Partial<Scope>,
  fixed = false,
  simulation = false,
) {
  return [
    selector('warehouseId', scope.warehouseId, true, fixed),
    selector(
      'entrusterId',
      scope.entrusterId,
      simulation && kind !== 'wave',
      simulation && fixed && !!scope.entrusterId,
    ),
    kind === 'wave'
      ? selector(
          'carrierId',
          scope.carrierId,
          false,
          simulation && fixed && !!scope.carrierId,
        )
      : selector(
          'skuId',
          scope.skuId,
          simulation,
          simulation && fixed && !!scope.skuId,
        ),
  ];
}

export function field(
  fieldName: string,
  defaultValue?: unknown,
  required = false,
) {
  return {
    fieldName,
    label:
      fieldName === 'remark' ? $t('common.field.remark') : title(fieldName),
    component: 'Input',
    componentProps: {
      maxlength: fieldName === 'remark' ? 500 : 100,
      allowClear: true,
    },
    defaultValue,
    rules: required ? 'required' : undefined,
  } satisfies VbenFormSchema;
}
export function numberField(
  name: string,
  value?: unknown,
  min = 0,
  required = false,
  precision = 0,
): VbenFormSchema {
  return {
    ...field(name, value, required),
    component: 'InputNumber',
    componentProps: {
      class: 'w-full',
      min,
      precision,
      max: precision ? 999_999_999_999.9999 : 2_147_483_647,
    },
  };
}
export function toggle(name: string, value = true): VbenFormSchema {
  return {
    fieldName: name,
    label: title(name),
    component: 'Switch',
    defaultValue: value,
  };
}
export const dictionaries: Record<string, string> = {
  functions: 'WARE_ZONE_TYPE',
  modes: 'WARE_ZONE_MODE',
  bins: 'WARE_BIN_TYPE',
  values: 'LOCOUT_TYPE',
  measureDimension: 'MEASURE_DIMENSION',
  missingExpiryPolicy: 'MISSING_EXPIRY_POLICY',
};
export function parameter(
  f: RuleField,
  values: Fields,
  zones: { value: string; label: string }[],
): VbenFormSchema {
  const name = f.key;
  const value = values[name] ?? f.initial;
  const base = field(name, value, f.required);
  if (f.control === 'CLOCK')
    return {
      ...base,
      component: 'TimePicker',
      componentProps: { format: 'HH:mm', valueFormat: 'HH:mm' },
    };
  if (f.control === 'SWITCH') return toggle(name, Boolean(value));
  if (f.control === 'TAGS')
    return {
      ...base,
      component: 'Select',
      componentProps: {
        mode: 'tags',
        placeholder: title('tagsHint'),
        allowClear: true,
      },
    };
  if (f.control === 'ZONES')
    return {
      ...base,
      component: 'Select',
      componentProps: {
        mode: 'multiple',
        options: zones,
        showSearch: { optionFilterProp: 'label' },
        allowClear: true,
      },
    };
  const multiple = f.control === 'MULTIPLE';
  const dictCode = dictionaries[name];
  if (dictCode)
    return {
      ...base,
      component: 'JoeDictSelect',
      componentProps: {
        dictCode,
        allowedCodes: f.options,
        multiple,
        allowClear: !f.required || multiple,
      },
    };
  return {
    ...base,
    component: 'Select',
    componentProps: {
      mode: multiple ? 'multiple' : undefined,
      options: f.options.map((v) => ({ value: v, label: title(v) })),
    },
  };
}

const dict: Record<string, string> = {
  qcStatus: 'QC_STATUS',
  stockStage: 'STOCK_STAGE',
  expiryType: 'EXPIRY_TYPE',
  locoutType: 'LOCOUT_TYPE',
};
const dates = new Set([
  'created',
  'delivery',
  'expiryDate',
  'productionDate',
  'receiveTime',
  'sending',
]);
const amounts = new Set([
  'area',
  'cartonQty',
  'frozenQty',
  'gross',
  'net',
  'palletQty',
  'piece',
  'qty',
  'usedQty',
  'volume',
]);
const integers = new Set(['cartons', 'expiryDays', 'pallets']);
export function sampleField(
  name: string,
  data: Fields,
  required: boolean,
  warehouseId?: string,
): VbenFormSchema {
  const value = data[name];
  if (name in selection)
    return selector(
      name as SelectKey,
      value as string | undefined,
      required,
      false,
      ['entrusterId', 'skuId', 'wareBinId'].includes(name)
        ? warehouseId
        : undefined,
    );
  if (['audited', 'bonded', 'grouped', 'planned'].includes(name))
    return toggle(name, Boolean(value));
  if (integers.has(name))
    return numberField(name, value, name === 'expiryDays' ? 1 : 0);
  if (amounts.has(name)) return numberField(name, value, 0, required, 6);
  const base = field(name, value, required);
  if (dict[name])
    return {
      ...base,
      component: 'JoeDictSelect',
      componentProps: { dictCode: dict[name], allowClear: !required },
    };
  if (dates.has(name)) {
    const showTime = !name.endsWith('Date');
    return {
      ...base,
      component: 'DatePicker',
      componentProps: {
        valueFormat: showTime ? 'YYYY-MM-DD HH:mm:ss' : 'YYYY-MM-DD',
        showTime,
        allowClear: !required,
      },
    };
  }
  return base;
}
