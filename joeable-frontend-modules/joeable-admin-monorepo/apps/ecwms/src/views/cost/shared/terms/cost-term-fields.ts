import type { VbenFormSchema } from '@joeable/core/adapter/form';

import { markRaw } from 'vue';

import { getEnabledFilterSchema } from '@joeable/core/adapter/form';
import { $t } from '@joeable/core/locales';

import {
  CurrencySelect,
  CustomerSelect,
  WarehouseSelect,
} from '#/components/basedata';

type Field = Extract<VbenFormSchema, { fieldName: string }>;
export function label(key: string) {
  return $t(`costTerms.${key}`);
}
export function text(
  fieldName: string,
  maxlength = 30,
  required = false,
  disabled = false,
): Field {
  return {
    component: 'Input',
    fieldName,
    label: label(fieldName),
    componentProps: { maxlength, disabled, allowClear: true },
    rules: required ? 'required' : undefined,
  };
}
export function dict(
  fieldName: string,
  dictCode: string,
  required = false,
): Field {
  return {
    component: 'JoeDictSelect',
    fieldName,
    label: label(fieldName),
    componentProps: { class: 'w-full', dictCode, allowClear: !required },
    rules: required ? 'selectRequired' : undefined,
  };
}
export function numberField(
  fieldName: string,
  integer = false,
  required = true,
  min = 0,
  max?: number,
): Field {
  return {
    component: 'InputNumber',
    fieldName,
    label: label(fieldName),
    rules: required ? 'required' : undefined,
    componentProps: {
      min,
      max,
      precision: integer ? 0 : 6,
      stringMode: !integer,
      class: 'w-full',
    },
  };
}
export function warehouse(disabled = false): Field {
  return {
    component: markRaw(WarehouseSelect),
    modelPropName: 'value',
    fieldName: 'warehouseId',
    label: label('warehouseId'),
    componentProps: { disabled, allowClear: true },
  };
}
export function currency(): Field {
  return {
    component: markRaw(CurrencySelect),
    modelPropName: 'value',
    fieldName: 'currencyCode',
    label: label('currencyCode'),
    componentProps: { allowClear: true },
  };
}
export function conditions(): Field[] {
  return [
    {
      component: 'Select',
      fieldName: 'bonded',
      label: label('bonded'),
      componentProps: {
        allowClear: true,
        class: 'w-full',
        options: [
          { label: label('ordinary'), value: 0 },
          { label: label('bondedOption'), value: 1 },
        ],
      },
    },
    text('skuCostType'),
    dict('jobMode', 'JOB_MODE'),
  ];
}
export function validity(): Field[] {
  return ['effectiveStartTime', 'effectiveEndTime'].map((fieldName, index) => ({
    component: 'DatePicker',
    fieldName,
    label: label(fieldName),
    rules: index === 0 ? 'required' : undefined,
    componentProps: {
      class: 'w-full',
      valueFormat: 'YYYY-MM-DD',
      allowClear: index !== 0,
    },
  }));
}
export function filters(contract: boolean): VbenFormSchema[] {
  return [
    warehouse(),
    text('keyword', 150),
    dict('ieTag', 'COST_DIRECTION'),
    ...(contract
      ? ['entrusterId', 'costCustomerId'].map((fieldName): Field => ({
          fieldName,
          component: markRaw(CustomerSelect),
          modelPropName: 'value',
          label: label(fieldName),
          componentProps: {
            allowClear: true,
            customerType: fieldName === 'entrusterId' ? 'ENTRUSTER' : undefined,
          },
        }))
      : [dict('costRateCode', 'COST_RATE_CODE')]),
    currency(),
    getEnabledFilterSchema(),
    {
      component: 'Select',
      fieldName: 'audited',
      label: label('audited'),
      componentProps: {
        allowClear: true,
        class: 'w-full',
        options: [
          { label: label('approved'), value: 1 },
          { label: label('draft'), value: 0 },
        ],
      },
    },
  ];
}
export function populate(
  schema: Field[],
  values: object,
  readonly = false,
): VbenFormSchema[] {
  return schema.map((field) => {
    const value = Reflect.get(values, field.fieldName);
    return {
      ...field,
      defaultValue: value === '' ? undefined : (value ?? undefined),
      componentProps: {
        ...(typeof field.componentProps === 'function'
          ? {}
          : field.componentProps),
        ...(readonly ? { disabled: true } : {}),
      },
    };
  });
}
