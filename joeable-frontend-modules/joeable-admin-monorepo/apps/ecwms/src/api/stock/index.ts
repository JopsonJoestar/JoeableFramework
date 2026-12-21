import type { AuditResult, PageQuery, PageResult } from '@vben/types';

import { requestClient } from '@joeable/core/api/request';

export const stockTabs = {
  summary: ['item/page', 'Item:Page'],
  details: ['item/details', 'Item:Details'],
  origins: ['origin/page', 'Origin:Page'],
  events: ['event/page', 'Event:Page'],
} as const;

export type StockTab = keyof typeof stockTabs;
export interface StockRow extends AuditResult {
  warehouseId?: string;
  warehouseName?: string;
  entrusterId?: string;
  entrusterName?: string;
  shipperId?: string;
  shipperName?: string;
  skuId?: string;
  skuCode?: string;
  skuName?: string;
  qcStatus?: string;
  qtyUnit?: string;
  pieceUnit?: string;
  qtyUnitName?: string;
  pieceUnitName?: string;
  stockQty?: number | string;
  stockPiece?: number | string;
  availableQty?: number | string;
  receivingQty?: number | string;
  defectiveQty?: number | string;
  usedQty?: number | string;
  frozenQty?: number | string;
  version?: number;
  packId?: string;
  wareBinId?: string;
  moveUsedQty?: number | string;
  freeQty?: number | string;
  locoutUsedQty?: number | string;
  locnerCountNo?: string;
  locnerCountId?: string;
  beforeUsedQty?: number | string;
  deltaUsedQty?: number | string;
  afterUsedQty?: number | string;
  beforeFrozenQty?: number | string;
  deltaFrozenQty?: number | string;
  afterFrozenQty?: number | string;
  stockItemId?: string;
  stockOriginId?: string;
  stockStage?: string;
  palletNo?: string;
  originalPalletNo?: string;
  wareZoneName?: string;
  wareBinCode?: string;
  batchNo?: string;
  productionDate?: string;
  expiryDate?: string;
  packName?: string;
  countryCode?: string;
  stockArea?: number | string;
  stockVolume?: number | string;
  stockGrossWeight?: number | string;
  stockNetWeight?: number | string;
  volumeUnit?: string;
  weightUnit?: string;
  areaUnit?: string;
  locinOrderId?: string;
  locinOrderNo?: string;
  locinJobId?: string;
  locinJobNo?: string;
  locinJobActItemId?: string;
  receiveTime?: string;
  actQty?: number | string;
  actPiece?: number | string;
  cancelled?: boolean;
  bonded?: boolean;
  recordCode?: string;
  customsEmsNo?: string;
  customsRecordNo?: string;
  hsCode?: string;
  stockEventId?: string;
  stockEventItemId?: string;
  eventTime?: string;
  bizNo?: string;
  reversedEventId?: string;
  changeType?: string;
  beforeQty?: number | string;
  deltaQty?: number | string;
  deltaPiece?: number | string;
  deltaGrossWeight?: number | string;
  deltaNetWeight?: number | string;
  deltaArea?: number | string;
  deltaVolume?: number | string;
  afterQty?: number | string;
}
export type StockFilter = Record<string, string | undefined>;
export function stockPage(
  tab: StockTab,
  params: PageQuery & {
    warehouseId?: string;
    stockItemId?: string;
    stockStage?: string;
  },
  signal: AbortSignal,
) {
  return requestClient.get<PageResult<StockRow>>(
    `/stock/${stockTabs[tab][0]}`,
    { params, signal },
  );
}
export function stockTotals(
  params: PageQuery & { warehouseId?: string },
  signal: AbortSignal,
) {
  return requestClient.get<StockRow[]>('/stock/item/totals', {
    params,
    signal,
  });
}

export interface StockRestriction {
  bizNo: string;
  kind: 'FROZEN' | 'LOCOUT' | 'MOVE';
  qty: number | string;
  reason?: string;
  time?: string;
}

export function stockRestrictions(row: StockRow, signal: AbortSignal) {
  const { warehouseId, stockItemId } = row;
  return requestClient.get<StockRestriction[]>('/stock/used/page', {
    params: { page: 1, pageSize: 1, warehouseId, stockItemId },
    signal,
  });
}
