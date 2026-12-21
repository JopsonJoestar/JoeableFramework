import type { PageResult } from '@vben/types';

import type { StockQuery, StockRow } from '../item/model';

import { requestClient } from '@joeable/core/api/request';

export function stockEvents(params: StockQuery, signal: AbortSignal) {
  return requestClient.get<PageResult<StockRow>>('/stock/event/page', {
    params,
    signal,
  });
}
