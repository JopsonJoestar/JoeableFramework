import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type { BaseOption } from '#/api/basedata/shared/options/model';

import { markRaw } from 'vue';

import { $t } from '@joeable/core/locales';

import { getPartners } from '#/api/locin/order';
import { CustomerSelect, WarehouseSelect } from '#/components/basedata';

type Field = Extract<VbenFormSchema, { fieldName: string }>;

export function label(key: string) {
  return $t(`locin.${key}`);
}
export function text(fieldName: string, maxlength = 100): Field {
  return {
    fieldName,
    label: label(fieldName),
    component: 'Input',
    componentProps: { maxlength, allowClear: true },
  };
}
export function decimal(fieldName: string): Field {
  return {
    fieldName,
    label: label(fieldName),
    component: 'InputNumber',
    componentProps: { precision: 6, min: 0, stringMode: true, class: 'w-full' },
  };
}
export function dictionary(
  fieldName: string,
  dictCode: string,
  disabled = false,
): Field {
  return {
    fieldName,
    label: label(fieldName),
    component: 'JoeDictSelect',
    componentProps: { dictCode, allowClear: true, disabled },
  };
}
export function date(fieldName: string, time = false): Field {
  return {
    fieldName,
    label: label(fieldName),
    component: 'DatePicker',
    componentProps: {
      showTime: time,
      valueFormat: time ? 'YYYY-MM-DD HH:mm:ss' : 'YYYY-MM-DD',
      allowClear: true,
      class: 'w-full',
    },
  };
}
export function warehouse(disabled = false): Field {
  return {
    fieldName: 'warehouseId',
    label: label('warehouseId'),
    component: markRaw(WarehouseSelect),
    modelPropName: 'value',
    componentProps: { disabled, allowClear: true },
  };
}
export function partner(
  fieldName: string,
  customerType: string,
  warehouseId?: string,
  entrusterId?: string,
  disabled = false,
  onSelect?: (option: BaseOption) => void,
): Field {
  return {
    fieldName,
    label: label(fieldName),
    component: markRaw(CustomerSelect),
    modelPropName: 'value',
    componentProps: {
      customerType,
      onSelect,
      warehouseId,
      entrusterId,
      disabled,
      allowClear: true,
      ...(entrusterId && warehouseId
        ? { optionAuth: 'Ecwms:Locin:Order:Partners', loadOptions: getPartners }
        : {}),
    },
  };
}
export const ranges = [
  'arrivingTime',
  'createTime',
  'auditTime',
  'arrivedTime',
];
export function filters(job: boolean): VbenFormSchema[] {
  const no = text('locinOrderNo', 80);
  return [
    warehouse(),
    partner('entrusterId', 'ENTRUSTER'),
    job ? text('locinJobNo', 80) : no,
    text('customerOrderNo'),
    dictionary('locinType', 'LOCIN_TYPE'),
    dictionary('locinStatus', 'LOCIN_STATUS'),
    ...(job ? [no] : []),
    partner('supplierId', 'SUPPLIER'),
    partner('shipperId', 'SHIPPER'),
    text('skuKeyword'),
    text('palletNo'),
    text('batchNo'),
    text('billNo'),
    text('containerNo'),
    text('vehicleNo'),
    {
      component: 'Select',
      fieldName: 'bonded',
      label: label('bonded'),
      componentProps: {
        allowClear: true,
        options: [
          { value: 0, label: label('general') },
          { value: 1, label: label('bonded') },
        ],
      },
    },
    ...ranges.slice(0, job ? 4 : 3).map((name): VbenFormSchema => ({
      fieldName: name,
      component: 'RangePicker',
      formItemClass: '@[500px]:col-span-2',
      label: label(name),
      componentProps: { allowClear: true, valueFormat: 'YYYY-MM-DD' },
    })),
  ];
}
export function queryFilters(input: Record<string, unknown>) {
  const values = { ...input };
  if (typeof values.bonded === 'number') values.bonded = values.bonded === 1;
  for (const key of ranges) {
    const dates = values[key];
    if (Array.isArray(dates) && dates.length === 2) {
      values[`${key}Start`] = `${dates[0]} 00:00:00`;
      values[`${key}End`] = `${dates[1]} 23:59:59`;
    }
    Reflect.deleteProperty(values, key);
  }
  return values;
}
