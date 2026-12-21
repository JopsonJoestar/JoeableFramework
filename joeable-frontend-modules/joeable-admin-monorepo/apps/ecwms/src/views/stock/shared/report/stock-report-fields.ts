import type { VbenFormSchema } from '@joeable/core/adapter/form';
import type { VxeTableGridOptions } from '@joeable/core/adapter/vxe-table';

import type { Report, ReportRow } from '#/api/stock/shared/report/model';

import { markRaw } from 'vue';

import { $t } from '@joeable/core/locales';

import {
  CustomerSelect,
  SkuSelect,
  WarehouseSelect,
} from '#/components/basedata';
import { label } from '#/components/stock/stock-label';

import {
  defaultLimits,
  expiryStates,
  movements,
  periodReport,
} from './stock-report-filters';

export const t = (key: string) => $t(`report.${key}`);
const stockFields = new Set(
  'warehouseName skuName qcStatus stockStage wareBinCode wareZoneName shipperName entrusterName stockQty stockNetWeight stockGrossWeight stockVolume defectiveQty stockOriginId stockEventId productionDate expiryDate receiveTime batchNo palletNo locinJobNo locinOrderNo locnerCountNo bizNo'.split(
    ' ',
  ),
);
export function title(field: string, report: Report) {
  if (field === 'stockQty' && report === 'Inbound') return t('actualIn');
  if (field === 'stockQty' && report === 'Outbound') return t('actualOut');
  if (field === 'stockPiece') return t('pieces');
  if (field === 'createName') return label('operator');
  return stockFields.has(field) ? label(field) : t(field);
}

export function schema(report: Report, allowed: (code: string) => boolean) {
  const fields: VbenFormSchema[] = [
    {
      fieldName: 'warehouseId',
      label: label('warehouseId'),
      component: markRaw(WarehouseSelect),
      modelPropName: 'value',
      rules: 'selectRequired',
      componentProps: { allowClear: true },
    },
  ];
  const input = (fieldName: string, caption = title(fieldName, report)) =>
    fields.push({
      fieldName,
      label: caption,
      component: 'Input',
      componentProps: { allowClear: true },
    });
  function partner(fieldName: string, name: string, type?: string) {
    const sku = fieldName === 'skuId';
    if (!allowed(`Ecwms:BaseData:${sku ? 'Sku' : 'Customer'}:Options`)) {
      input(name, label(name));
      return;
    }
    fields.push({
      fieldName,
      label: label(name),
      component: markRaw(sku ? SkuSelect : CustomerSelect),
      modelPropName: 'value',
      componentProps: { allowClear: true, customerType: type },
    });
  }
  function select(fieldName: string, options: string[], value?: string) {
    fields.push({
      fieldName,
      label: t(fieldName),
      component: 'Select',
      defaultValue: value,
      componentProps: {
        allowClear: !value,
        options: options.map((value) => ({ value, label: t(value) })),
      },
    });
  }
  partner('entrusterId', 'client', 'ENTRUSTER');
  if (periodReport(report)) {
    fields.push({
      fieldName: 'period',
      component: 'RangePicker',
      label: t(
        ({ Inbound: 'receipt', Outbound: 'loaded' } as Record<string, string>)[
          report
        ] ?? 'period',
      ),
      formItemClass: '@[500px]:col-span-2',
      componentProps: { allowClear: true, valueFormat: 'YYYY-MM-DD' },
    });
  } else if (report === 'Expiry') {
    select('expiryStatus', expiryStates);
    fields.push({
      fieldName: 'warningDays',
      component: 'InputNumber',
      label: t('warningDays'),
      componentProps: { min: 0, precision: 0, placeholder: t('warningHint') },
    });
  } else {
    fields.push({
      fieldName: 'endDate',
      label: t(report === 'Aging' ? 'asOf' : 'date'),
      component: 'DatePicker',
      componentProps: {
        allowClear: true,
        valueFormat: 'YYYY-MM-DD',
        placeholder: t(report === 'Aging' ? 'currentHint' : 'priorHint'),
      },
    });
  }
  if (report === 'Balance')
    select(
      'metric',
      ['QUANTITY', 'PIECE', 'NET', 'GROSS', 'VOLUME'],
      'QUANTITY',
    );
  partner('skuId', 'sku');
  partner('shipperId', 'owner', 'SHIPPER');
  input('batchNo');
  fields.push({
    fieldName: 'qcStatus',
    component: 'JoeDictSelect',
    label: label('qcStatus'),
    componentProps: { allowClear: true, dictCode: 'QC_STATUS' },
  });
  if (report !== 'Balance') {
    input('palletNo');
    input('wareBinCode');
  }
  if (report === 'Inbound' || report === 'Outbound') {
    input('jobNo');
    input('orderNo');
  }
  if (report === 'Inbound') {
    input('supplier');
    input('packName');
  }
  if (report === 'Outbound')
    for (const key of [
      'waveNo',
      'loadNo',
      'customerOrderNo',
      'platformCode',
      'expressNo',
      'carrier',
      'vehicleNo',
    ])
      input(key);
  if (report === 'Aging')
    defaultLimits.forEach((value, i) =>
      fields.push({
        fieldName: `limit${i}`,
        label: `${t('threshold')} ${i + 1}`,
        component: 'InputNumber',
        defaultValue: value,
        componentProps: { min: 1, max: 2_147_483_647, precision: 0 },
        rules: 'required',
      }),
    );
  return fields;
}

export function columns(
  report: Report,
  details: boolean,
  adjustment: boolean,
  labels: string[],
  actionWidth: number,
): NonNullable<VxeTableGridOptions<ReportRow>['columns']> {
  const batch = report === 'Balance' && details && !adjustment;
  const fields = ['skuName'];
  if (report === 'Inbound' && !details)
    fields.push('normalQty', 'defectiveQty');
  else fields.push('qcStatus');
  if (batch || report === 'Expiry') fields.push('batchNo');
  if (report === 'Expiry')
    fields.push('expiryStatus', 'expiryDate', 'remainingDays', 'warningDays');
  if (details && (['Inbound', 'Outbound'].includes(report) || adjustment))
    fields.push('businessTime');
  if (report === 'Balance' && !adjustment) fields.push(...movements);
  else {
    fields.push('stockQty');
    if (report === 'Aging')
      fields.push(
        ...(details ? ['ageDays'] : labels.map((_, i) => `bucket${i}`)),
      );
    if (details)
      fields.push(
        'wareBinCode',
        'palletNo',
        'stockStage',
        'batchNo',
        'packName',
        'receiveTime',
      );
    if (report === 'Expiry' || details)
      fields.push('productionDate', 'expiryDate');
    fields.push(
      'stockPiece',
      'stockNetWeight',
      'stockGrossWeight',
      'stockVolume',
    );
  }
  fields.push('shipperName', 'entrusterName', 'warehouseName');
  if (details && !batch) {
    if (report === 'Outbound')
      fields.push(
        'locoutLoadNo',
        'locoutJobNo',
        'locoutOrderNo',
        'locoutJobWaveNo',
        'vehicleNo',
        'carrierName',
        'customerOrderNo',
        'expressNo',
        'platformCode',
        'locoutJobPickItemId',
        'locoutJobReviewItemId',
      );
    if (fields.includes('businessTime'))
      fields.push('createName', 'bizNo', 'stockEventId');
    fields.push(
      'stockOriginId',
      'locinJobNo',
      'locinOrderNo',
      'locnerCountNo',
      'supplierName',
      'wareZoneName',
    );
  }
  const amounts = new Set([
    'defectiveQty',
    'normalQty',
    'stockGrossWeight',
    'stockNetWeight',
    'stockPiece',
    'stockQty',
    'stockVolume',
    ...movements,
  ]);
  const result: NonNullable<VxeTableGridOptions<ReportRow>['columns']> = [
    ...new Set(fields),
  ].map((field) => {
    const bucket = field.startsWith('bucket');
    const amount = amounts.has(field) || bucket;
    let slot;
    if (amount) slot = 'amount';
    else if (['qcStatus', 'stockStage'].includes(field)) slot = 'dict';
    else if (['expiryStatus', 'skuName'].includes(field)) slot = field;
    else if (field.endsWith('Time')) slot = 'date';
    let minWidth = 140;
    if (field === 'skuName') minWidth = 195;
    else if (/(?:Time|No|Id)$/.test(field)) minWidth = 192;
    return {
      field,
      title: bucket ? labels[Number(field.slice(6))] : title(field, report),
      align: amount ? 'right' : 'left',
      minWidth,
      slots: slot ? { default: slot } : undefined,
    };
  });
  if (!batch)
    result.push({
      field: 'actions',
      title: $t('common.field.operation'),
      width: actionWidth,
      fixed: 'right',
      slots: { default: 'actions' },
    });
  return result;
}
