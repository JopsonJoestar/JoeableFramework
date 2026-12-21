import type { PageResult } from '@vben/types';

import type { StockRow } from '#/api/stock/item/model';

export type Report =
  | 'Aging'
  | 'Balance'
  | 'Expiry'
  | 'Inbound'
  | 'Outbound'
  | 'Snapshot';
export type View = 'details' | 'distribution' | 'page' | 'totals';
export type Filters = Record<string, boolean | number | string | undefined>;
export interface ReportRow extends StockRow {
  normalQty?: number | string;
  opening?: number | string;
  inbound?: number | string;
  outbound?: number | string;
  gain?: number | string;
  loss?: number | string;
  closing?: number | string;
  expiryStatus?: string;
  supplierName?: string;
  warningDays?: number;
  remainingDays?: number;
  ageDays?: number;
  weightUnitName?: string;
  volumeUnitName?: string;
  locoutJobId?: string;
  locoutOrderId?: string;
  locoutJobNo?: string;
  locoutOrderNo?: string;
  locoutJobReviewItemId?: string;
  locoutJobPickItemId?: string;
  locoutJobWaveNo?: string;
  locoutLoadNo?: string;
  carrierName?: string;
  platformCode?: string;
  vehicleNo?: string;
  customerOrderNo?: string;
  expressNo?: string;
  businessTime?: string;
  missingMeasure?: boolean;
  inconsistent?: boolean;
  [bucket: `bucket${number}`]: number | string | undefined;
}
export interface ReportResult extends PageResult<ReportRow> {
  cutoff: number | string;
  timeZone: string;
  startDate: string;
  endDate: string;
  today: string;
}
export interface Drill {
  report: Report;
  filters: Filters;
  title: string;
}
