import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type { Module, View } from '#/api/analysis/shared/query/model';
import type { Panel } from '#/hooks/use-analysis-statistics';

import { markRaw } from 'vue';

import {
  amounts,
  buckets,
  choices,
  flow,
  inventory,
  metrics,
  t,
} from '#/components/analysis/analysis-metrics';
import { CustomerSelect, WareZoneSelect } from '#/components/basedata';

export const tabs = {
  operation: ['WAREHOUSE', 'CLIENT', 'PRODUCT', 'DAY'],
  stock: ['overview', 'turnover', 'aging', 'expiry'],
  bin: ['ZONE', 'WAREHOUSE', 'USED', 'EMPTY', 'DISABLED'],
  cost: ['WAREHOUSE', 'CLIENT', 'CUSTOMER', 'RATE', 'STATUS'],
};
export type Section = Exclude<Module, 'workspace'>;
export function permission(module: Module, view: string) {
  return `Ecwms:Analysis:${module.charAt(0).toUpperCase()}${module.slice(
    1,
  )}:${view.charAt(0).toUpperCase()}${view.slice(1)}`;
}
export function endpoint(module: Section, tab: string): View {
  if (module === 'stock') return tab as View;
  if (module === 'bin' && ['DISABLED', 'EMPTY', 'USED'].includes(tab))
    return 'details';
  return 'page';
}
export function panels(
  module: Section,
  tab: string,
  group: string,
  interval: string,
  has: (code: string) => boolean,
) {
  const list: Panel[] = [];
  if (module === 'stock') {
    if (!tab) return list;
    list.push({ view: tab as View, params: { group } });
    if (tab === 'overview') list.push({ view: 'trend' });
  } else {
    list.push({ view: 'overview' });
    if (module !== 'bin')
      list.push({
        view: 'trend',
        params: { group: module === 'cost' ? 'MONTH' : interval },
      });
    const view = endpoint(module, tab);
    list.push({
      view,
      params: view === 'details' ? { occupancy: tab } : { group: tab },
    });
  }
  return list.filter((p) => has(permission(module, p.view)));
}

export function schema(module: Section, tab: string, customer: boolean) {
  const fields: VbenFormSchema[] = [
    {
      fieldName: 'ids',
      label: t('warehouse'),
      component: 'Select',
      rules: 'selectRequired',
      componentProps: {
        mode: 'multiple',
        maxTagCount: 1,
        showSearch: true,
        optionFilterProp: 'label',
        allowClear: true,
      },
    },
  ];
  function select(fieldName: string, keys: string[], defaultValue?: string) {
    fields.push({
      fieldName,
      label: t(fieldName),
      component: 'Select',
      defaultValue,
      componentProps: { allowClear: !defaultValue, options: choices(keys) },
    });
  }
  function number(fieldName: string, defaultValue?: number) {
    fields.push({
      fieldName,
      label: t(fieldName),
      component: 'InputNumber',
      defaultValue,
      componentProps: { min: 0, precision: 0 },
    });
  }
  if (module === 'bin') {
    select('wareZoneType', ['STORAGE', 'PICKING']);
    fields.push({
      fieldName: 'wareZoneId',
      label: t('ZONE'),
      component: markRaw(WareZoneSelect),
      modelPropName: 'value',
      dependencies: {
        triggerFields: ['ids'],
        if: (v) => v.ids?.length === 1,
        componentProps: (v) => ({ warehouseId: v.ids?.[0], allowClear: true }),
      },
    });
    return fields;
  }
  const cost = module === 'cost';
  const risk = ['aging', 'expiry'].includes(tab);
  if (!risk && !cost)
    select(
      'period',
      [
        'TODAY',
        'YESTERDAY',
        'WEEK',
        'RECENT',
        'MONTH',
        'PREVIOUS',
        'CUSTOM',
        ...(tab === 'turnover' ? ['complete'] : []),
      ],
      tab === 'turnover' ? 'complete' : 'MONTH',
    );
  if (customer)
    fields.push({
      fieldName: 'entrusterId',
      label: t('CLIENT'),
      component: markRaw(CustomerSelect),
      modelPropName: 'value',
      componentProps: { allowClear: true, customerType: 'ENTRUSTER' },
    });
  if (!risk)
    fields.push({
      fieldName: 'dates',
      component: 'RangePicker',
      label: t(cost ? 'months' : 'dates'),
      formItemClass: '@[500px]:col-span-2',
      componentProps: {
        allowClear: true,
        valueFormat: 'YYYY-MM-DD',
        ...(cost ? { picker: 'month', format: 'YYYY-MM' } : {}),
      },
      ...(cost
        ? {}
        : {
            dependencies: {
              triggerFields: ['period'],
              if: (v: Record<string, unknown>) => v.period === 'CUSTOM',
              required: () => true,
            },
          }),
    });
  if (cost)
    fields.push({
      fieldName: 'currencyCode',
      label: t('currency'),
      component: 'Input',
      componentProps: { maxLength: 3, placeholder: 'CNY' },
    });
  if (module === 'operation') {
    select('metric', metrics, 'QUANTITY');
    select('interval', ['day', 'week', 'month'], 'day');
    select('sort', ['INBOUND', 'OUTBOUND', 'RECEIPTS', 'SHIPMENTS'], 'INBOUND');
  }
  if (module === 'stock') {
    fields.push({
      fieldName: 'sku',
      label: t('PRODUCT'),
      component: 'Input',
      componentProps: { allowClear: true },
    });
    if (customer)
      fields.push({
        fieldName: 'shipperId',
        label: t('shipperName'),
        component: markRaw(CustomerSelect),
        modelPropName: 'value',
        componentProps: { allowClear: true, customerType: 'SHIPPER' },
      });
    select('qcStatus', ['NORMAL', 'DEFECTIVE']);
    if (tab === 'turnover') {
      select('quick', ['unsold', 'over30', 'over90', 'over180']);
      number('minDays');
      number('maxDays');
    }
    if (risk)
      select(
        'group',
        tab === 'aging'
          ? ['WAREHOUSE', 'CLIENT', 'PRODUCT']
          : ['STATUS', 'EXPIRY', 'PRODUCT', 'CLIENT'],
        tab === 'aging' ? 'WAREHOUSE' : 'STATUS',
      );
    if (tab === 'aging') number('ageLimit', 90);
    if (tab === 'expiry') {
      number('warningDays');
      fields.push({
        fieldName: 'horizon',
        label: t('horizon'),
        component: 'Select',
        defaultValue: 7,
        componentProps: {
          options: [7, 30].map((value) => ({
            value,
            label: `${value} ${t('day')}`,
          })),
        },
      });
    }
  }
  return fields;
}
export function columns(
  module: Section,
  view: View,
  tab: string,
  group: string,
) {
  const unit = ['unit'];
  if (module === 'cost')
    return [
      'label',
      ...unit,
      ...amounts,
      ...(tab === 'RATE' && view === 'page' ? [] : ['confirmedIncome']),
      ...(view === 'page' ? ['share'] : []),
    ];
  if (module === 'bin')
    return [
      ...(tab === 'WAREHOUSE' && view === 'page'
        ? ['warehouseName']
        : ['label', 'zoneType']),
      ...(view === 'details' ? ['binCode'] : []),
      'bins',
      'occupied',
      'free',
      'share',
    ];
  if (module === 'operation')
    return view === 'overview'
      ? [
          'node',
          'unit',
          'jobs',
          'actions',
          'lines',
          'products',
          'amount',
          'loads',
          'compare',
        ]
      : [
          'label',
          ...(tab === 'PRODUCT' ? ['skuCode', 'entrusterName'] : []),
          ...unit,
          'receipts',
          'shipments',
          'inbound',
          'outbound',
          'moves',
          'reviews',
        ];
  if (tab === 'turnover')
    return [
      'skuCode',
      'skuName',
      'entrusterName',
      'shipperName',
      'quality',
      'unit',
      ...flow,
      'average',
      'turnover',
      'days',
    ];
  if (tab === 'overview') return [...unit, ...inventory];
  return [
    'label',
    ...(group === 'PRODUCT' ? ['skuCode', 'entrusterName'] : []),
    ...unit,
    'origins',
    'products',
    'stockQty',
    ...(tab === 'aging' ? [...buckets, 'averageAge', 'oldQty'] : []),
    'share',
  ];
}
