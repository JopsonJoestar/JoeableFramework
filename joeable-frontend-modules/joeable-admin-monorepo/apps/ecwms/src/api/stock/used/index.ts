import type { StockRow } from '../item/model';
import type { StockRestriction } from './model';

import { requestClient } from '@joeable/core/api/request';

export function stockRestrictions(row: StockRow, signal: AbortSignal) {
  const { warehouseId, stockItemId } = row;
  return requestClient.get<StockRestriction[]>('/stock/used/page', {
    params: { page: 1, pageSize: 1, warehouseId, stockItemId },
    signal,
  });
}
