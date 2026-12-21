import type {
  Filters,
  Report,
  ReportResult,
  ReportRow,
} from '#/api/stock/shared/report/model';

import dayjs from 'dayjs';

export const defaultLimits = [30, 60, 90, 180, 365];
export const movements = [
  'opening',
  'inbound',
  'outbound',
  'gain',
  'loss',
  'closing',
];
export const expiryStates = [
  'EXPIRED',
  'TODAY',
  'WARNING',
  'NORMAL',
  'UNKNOWN',
];
export function bands(limits: number[]) {
  return [
    ...limits.map((n, i) => `${i === 0 ? 0 : (limits[i - 1] ?? 0) + 1}–${n}`),
    `>${limits[4]}`,
  ];
}

export function periodReport(report: Report) {
  return ['Balance', 'Inbound', 'Outbound'].includes(report);
}

export function submitted(input: Record<string, unknown>, report: Report) {
  const filters: Filters = {};
  for (const [k, v] of Object.entries(input)) {
    if (k === 'period' && Array.isArray(v)) {
      [filters.startDate, filters.endDate] = v;
    } else if (
      !k.startsWith('limit') &&
      v !== '' &&
      (typeof v === 'string' || typeof v === 'number')
    )
      filters[k] = v;
  }
  if (report === 'Aging') {
    const limits = defaultLimits.map((fallback, i) =>
      Number(input[`limit${i}`] ?? fallback),
    );
    if (
      limits.some(
        (n, i) =>
          !Number.isSafeInteger(n) ||
          n < 1 ||
          n > 2_147_483_647 ||
          (i > 0 && n <= (limits[i - 1] ?? 0)),
      )
    )
      return undefined;
    filters.limits = limits.join(',');
  }
  return filters;
}

export function drillTarget(report: Report, field: string): Report {
  if (report === 'Balance') {
    if (field === 'opening' || field === 'closing') return 'Snapshot';
    if (field === 'inbound') return 'Inbound';
    if (field === 'outbound') return 'Outbound';
  }
  return report;
}

export function drillFilters(
  report: Report,
  row: ReportRow,
  params: Filters,
  result: ReportResult,
  field: string,
  batch: boolean,
) {
  const {
    warehouseId,
    entrusterId,
    shipperId,
    skuId,
    qcStatus,
    qtyUnit,
    pieceUnit,
    volumeUnit,
    weightUnit,
  } = row;
  const filters: Filters = {
    ...params,
    warehouseId,
    entrusterId,
    shipperId,
    skuId,
    qcStatus: qcStatus ?? params.qcStatus,
    qtyUnit: qtyUnit ?? '',
    pieceUnit: pieceUnit ?? '',
    volumeUnit: volumeUnit ?? '',
    weightUnit: weightUnit ?? '',
    cutoff: result.cutoff,
    endDate: result.endDate,
  };
  if (periodReport(report)) filters.startDate = result.startDate;
  if (batch || report === 'Expiry') {
    filters.batchNo = row.batchNo;
    filters.exactBatch = true;
  }
  if (report === 'Expiry') {
    filters.expiryStatus = row.expiryStatus;
    filters.exactExpiry = row.expiryDate;
    filters.exactProduction = row.productionDate;
    filters.matchProduction = true;
  }
  if (field.startsWith('bucket')) filters.bucket = Number(field.slice(6));
  const target = drillTarget(report, field);
  if (report === 'Balance') {
    if (target === 'Snapshot') {
      filters.startDate = undefined;
      if (field === 'opening')
        filters.endDate = dayjs(result.startDate)
          .subtract(1, 'day')
          .format('YYYY-MM-DD');
    } else if (['gain', 'loss'].includes(field))
      filters.adjustment = field.toUpperCase();
  }
  return { target, filters };
}

export function unit(row: ReportRow, field: string, metric = 'QUANTITY') {
  if (movements.includes(field)) field = metric;
  if (field.endsWith('Weight') || ['GROSS', 'NET'].includes(field))
    return row.weightUnitName || row.weightUnit;
  if (field.endsWith('Volume') || field === 'VOLUME')
    return row.volumeUnitName || row.volumeUnit;
  if (field.endsWith('Piece') || field === 'PIECE')
    return row.pieceUnitName || row.pieceUnit;
  return row.qtyUnitName || row.qtyUnit;
}
