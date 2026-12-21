import type { PageResult } from '@vben/types';

import type { StockQuery, StockRow } from '../item/model';

import { requestClient } from '@joeable/core/api/request';

export function stockOrigins(params: StockQuery, signal: AbortSignal) {
  return requestClient.get<PageResult<StockRow>>('/stock/origin/page', {
    params,
    signal,
  });
}
