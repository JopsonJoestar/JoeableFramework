import type {
  AnalysisResult,
  AnalysisRow,
  Filters,
} from '#/api/analysis/shared/query/model';

import { preferences } from '@vben/preferences';

import { $t } from '@joeable/core/locales';
import dayjs from 'dayjs';

export function t(key: string) {
  return $t(`analysis.${key}`);
}
export const metrics = ['QUANTITY', 'PIECE', 'NET', 'GROSS', 'VOLUME'];
export const buckets = [
  'bucket0',
  'bucket1',
  'bucket2',
  'bucket3',
  'bucket4',
  'bucket5',
];
export const flow = [
  'opening',
  'inbound',
  'outbound',
  'gain',
  'loss',
  'closing',
];
export const amounts = [
  'income',
  'expense',
  'difference',
  'confirmed',
  'pending',
  'disputed',
  'adjustment',
];
export const inventory = [
  'products',
  'clients',
  'batches',
  'pallets',
  'stockQty',
  'availableQty',
  'frozenQty',
  'usedQty',
  'receivingQty',
  'reviewQty',
  'defectiveQty',
];
export function choices(keys: string[]) {
  return keys.map((value) => ({ value, label: t(value) }));
}
export function unitLabel(row: AnalysisRow) {
  const english = preferences.app.locale.startsWith('en');
  return String((english && row.unitNameEn) || row.unitName || row.unit || '');
}
export function format(row: AnalysisRow, key: string) {
  const value = row[key];
  if (key === 'zoneType' && row.zoneName) return String(row.zoneName);
  if (key === 'unit') return unitLabel(row);
  if (row.missingMeasure && ['amount', 'inbound', 'outbound'].includes(key))
    return t('missing');
  if (['average', 'days', 'turnover'].includes(key) && row.inconsistent)
    return t('negative');
  if (key === 'days' && Number(row.average) > 0 && Number(row.outbound) === 0)
    return t('unsold');
  if (['days', 'turnover'].includes(key) && Number(row.average) === 0)
    return t('noAverage');
  if (value === undefined || value === null || value === '') return '—';
  if (key === 'share') return `${Number(value).toFixed(2)}%`;
  if (['node', 'quality', 'zoneType'].includes(key)) return t(String(value));
  if (typeof value === 'boolean') return String(value);
  if (
    [
      'binCode',
      'compare',
      'entrusterName',
      'label',
      'shipperName',
      'skuCode',
      'skuName',
      'unit',
      'warehouseName',
    ].includes(key)
  )
    return String(value);
  let digits;
  if (key === 'turnover') digits = 4;
  if (key === 'days' || key === 'averageAge') digits = 2;
  return Number(value).toLocaleString(undefined, {
    maximumFractionDigits: digits ?? 6,
    minimumFractionDigits: digits ?? 0,
  });
}
export function comparison(current: number, previous: number) {
  if (!previous) return t(current ? 'added' : 'noChange');
  const change = ((current - previous) * 100) / previous;
  return `${(change > 0 ? '+' : '') + change.toFixed(2)}%`;
}
export function trendRows(
  data: AnalysisResult,
  unit: string,
  inventoryTrend = false,
) {
  const rows = data.items.filter((row) => row.unit === unit);
  const byDate = new Map(rows.map((row) => [row.label, row]));
  let day = dayjs(data.startDate);
  let balance = Number(
    byDate.get(day.subtract(1, 'day').format('YYYY-MM-DD'))?.amount ?? 0,
  );
  const result: AnalysisRow[] = [];
  while (!day.isAfter(data.endDate, 'day')) {
    const label = day.format('YYYY-MM-DD');
    const row = byDate.get(label);
    const opening = balance;
    balance = Number((balance + Number(row?.amount ?? 0)).toFixed(6));
    result.push({
      label,
      unit,
      inbound: 0,
      outbound: 0,
      gain: 0,
      loss: 0,
      ...row,
      ...(inventoryTrend ? { opening, closing: balance } : {}),
    });
    day = day.add(1, 'day');
  }
  return result;
}
export function reportQuery(
  data: AnalysisResult,
  filters: Filters,
  row?: AnalysisRow,
) {
  const query: Record<string, string> = {
    warehouseId: data.warehouseId,
    cutoff: String(data.cutoff),
    startDate: data.startDate,
    endDate: data.endDate,
  };
  for (const field of [
    'skuId',
    'entrusterId',
    'shipperId',
    'warningDays',
    'qcStatus',
    'sku',
  ]) {
    const value = row?.[field] ?? filters[field];
    if (value !== undefined && value !== null) query[field] = String(value);
  }
  if (row?.unit) query.qtyUnit = row.unit;
  if (row?.quality) query.qcStatus = String(row.quality);
  return query;
}
export function normalize(values: Record<string, unknown>) {
  const { dates, ...other } = values;
  const result: Filters = {};
  for (const [key, value] of Object.entries(other)) {
    if (
      (typeof value === 'string' && value !== '') ||
      typeof value === 'number' ||
      typeof value === 'boolean'
    )
      result[key] = value;
  }
  if (Array.isArray(dates) && dates.length === 2) {
    result.startDate = dates[0];
    result.endDate = dates[1];
    result.period = 'CUSTOM';
  }
  return result;
}
