import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type { ContractOption } from '#/api/cost/contract/model';

import { markRaw } from 'vue';

import { $t } from '@joeable/core/locales';

import { WarehouseSelect } from '#/components/basedata';

export const label = (key: string) => $t(`costBills.${key}`);
export const billAuth = (action: string) => `Ecwms:Cost:Bill:${action}`;
export const calculateAuth = (action: string) =>
  `Ecwms:Cost:Calculate:${action}`;

export function column(field: string, minWidth = 140, slot?: string) {
  return {
    field,
    title: label(field),
    minWidth,
    slots: slot ? { default: slot } : undefined,
  };
}
export function warehouse(
  required: boolean,
  value?: string,
  disabled = false,
): VbenFormSchema {
  return {
    fieldName: 'warehouseId',
    label: label('warehouseId'),
    component: markRaw(WarehouseSelect),
    modelPropName: 'value',
    defaultValue: value,
    componentProps: { class: 'w-full', disabled },
    rules: required ? 'required' : undefined,
  };
}
export function dateField(
  fieldName = 'date',
  required = true,
  value?: string,
): VbenFormSchema {
  return {
    fieldName,
    label: label(fieldName),
    component: 'DatePicker',
    defaultValue: value,
    componentProps: { class: 'w-full', valueFormat: 'YYYY-MM-DD' },
    rules: required ? 'required' : undefined,
  };
}
export function dict(
  fieldName: string,
  dictCode: string,
  required = false,
): VbenFormSchema {
  return {
    fieldName,
    label: label(fieldName),
    component: 'JoeDictSelect',
    componentProps: { class: 'w-full', dictCode, allowClear: !required },
    rules: required ? 'required' : undefined,
  };
}
export function textField(
  fieldName: string,
  required = false,
  maxlength = 100,
  textarea = false,
): VbenFormSchema {
  return {
    fieldName,
    label: label(fieldName),
    component: textarea ? 'Textarea' : 'Input',
    componentProps: { class: 'w-full', maxlength, allowClear: true },
    rules: required ? 'required' : undefined,
  };
}
export function numberField(fieldName: string, precision = 6): VbenFormSchema {
  return {
    fieldName,
    label: label(fieldName),
    component: 'InputNumber',
    componentProps: {
      precision,
      stringMode: true,
      class: 'w-full',
      min: fieldName === 'adjustAmount' ? undefined : 0,
    },
    rules: 'required',
  };
}
export function contractChoices(options: ContractOption[]) {
  return options.map((o) => ({
    value: o.costContractId,
    label: `${o.contractNo} · ${o.contractName} V${o.revisionNo} · ${o.currencyCode}`,
  }));
}
