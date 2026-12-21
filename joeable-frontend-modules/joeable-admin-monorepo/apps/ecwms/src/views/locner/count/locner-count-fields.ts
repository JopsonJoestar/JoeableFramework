import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type { CountScope } from '#/api/locner/count/model';

import { markRaw } from 'vue';

import { $t } from '@joeable/core/locales';

import {
  CustomerSelect,
  SkuSelect,
  WareBinSelect,
  WarehouseSelect,
  WareZoneSelect,
} from '#/components/basedata';

type Field = Extract<VbenFormSchema, { fieldName: string }>;
export const title = (key: string) => $t(`count.${key}`);
export const permission = (action: string) => `Ecwms:Locner:Count:${action}`;

export function dictionary(fieldName: string, dictCode: string): Field {
  return {
    fieldName,
    label: title(fieldName),
    component: 'JoeDictSelect',
    componentProps: { dictCode, allowClear: true },
  };
}
export function input(fieldName: string, maxlength = 50): Field {
  return {
    fieldName,
    label: title(fieldName),
    component: 'Input',
    componentProps: { maxlength, allowClear: true },
  };
}
export function date(fieldName: string, time = false): Field {
  return {
    fieldName,
    label: title(fieldName),
    component: 'DatePicker',
    componentProps: {
      valueFormat: time ? 'YYYY-MM-DD HH:mm:ss' : 'YYYY-MM-DD',
      showTime: time,
      allowClear: true,
      class: 'w-full',
    },
  };
}
function warehouse(disabled = false): Field {
  return {
    fieldName: 'warehouseId',
    component: markRaw(WarehouseSelect),
    modelPropName: 'value',
    label: title('warehouseId'),
    componentProps: { allowClear: true, disabled },
  };
}
export function filters(): VbenFormSchema[] {
  return [
    warehouse(),
    input('locnerCountNo', 80),
    dictionary('locnerCountStatus', 'LOCNER_COUNT_STATUS'),
    dictionary('locnerCountMethod', 'LOCNER_COUNT_METHOD'),
    dictionary('locnerCountType', 'LOCNER_COUNT_TYPE'),
  ];
}
export function scopeFields(
  model: Partial<CountScope>,
  editing: boolean,
): VbenFormSchema[] {
  const { warehouseId, entrusterId, wareZoneId } = model;
  const relation = (fieldName: string, customerType: string): Field => {
    const client = customerType === 'ENTRUSTER';
    return {
      fieldName,
      label: title(fieldName),
      component: markRaw(CustomerSelect),
      modelPropName: 'value',
      componentProps: {
        customerType,
        warehouseId,
        entrusterId: client ? undefined : entrusterId,
        disabled: !warehouseId || (!client && !entrusterId),
        allowClear: true,
      },
    };
  };
  const fields: Field[] = [
    { ...warehouse(editing), rules: 'selectRequired' },
    {
      ...dictionary('locnerCountType', 'LOCNER_COUNT_TYPE'),
      rules: 'selectRequired',
    },
    {
      ...dictionary('locnerCountMethod', 'LOCNER_COUNT_METHOD'),
      rules: 'selectRequired',
    },
    {
      fieldName: 'freezeScope',
      label: title('freezeScope'),
      component: 'Switch',
    },
    {
      fieldName: 'wareZoneId',
      label: title('wareZoneId'),
      component: markRaw(WareZoneSelect),
      modelPropName: 'value',
      componentProps: { warehouseId, disabled: !warehouseId, allowClear: true },
    },
    {
      fieldName: 'wareBinId',
      label: title('wareBinId'),
      component: markRaw(WareBinSelect),
      modelPropName: 'value',
      componentProps: {
        warehouseId,
        wareZoneId,
        disabled: !warehouseId,
        allowClear: true,
      },
    },
    relation('entrusterId', 'ENTRUSTER'),
    relation('shipperId', 'SHIPPER'),
    relation('supplierId', 'SUPPLIER'),
    {
      fieldName: 'skuId',
      label: title('skuId'),
      component: markRaw(SkuSelect),
      modelPropName: 'value',
      componentProps: {
        warehouseId,
        entrusterId,
        disabled: !warehouseId || !entrusterId,
        allowClear: true,
      },
    },
    input('batchNo'),
    input('palletNo'),
    dictionary('qcStatus', 'QC_STATUS'),
    date('putStartTime', true),
    date('putEndTime', true),
    ...(model.locnerCountType === 'MOVEMENT'
      ? [
          { ...date('eventStartTime', true), rules: 'required' },
          { ...date('eventEndTime', true), rules: 'required' },
        ]
      : []),
    input('remark', 500),
  ];
  return fields.map((field) => ({
    ...field,
    defaultValue: Reflect.get(model, field.fieldName) ?? undefined,
  }));
}
