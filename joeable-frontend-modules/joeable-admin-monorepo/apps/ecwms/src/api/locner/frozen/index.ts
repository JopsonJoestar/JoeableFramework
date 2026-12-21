import type { PageQuery, PageResult } from '@vben/types';

import type { FrozenDetail, FrozenDraft } from './model';

import { requestClient } from '@joeable/core/api/request';

const base = '/locner/frozen';

export function frozenPage(params: PageQuery, signal: AbortSignal) {
  return requestClient.get<PageResult<FrozenDetail>>(`${base}/page`, {
    params,
    signal,
  });
}

export function getFrozen(
  warehouseId: string,
  locnerFrozenId: string,
  signal: AbortSignal,
) {
  return requestClient.get<FrozenDetail>(`${base}/get-by-id`, {
    params: { warehouseId, locnerFrozenId },
    signal,
  });
}

export function freeze(data: FrozenDraft) {
  return requestClient.post<string>(`${base}/freeze`, data);
}

export function unfreeze(data: {
  warehouseId: string;
  locnerFrozenId: string;
  version: number;
  reason: string;
  eventKey: string;
  items: { locnerFrozenItemId: string; unfrozenQty: string }[];
}) {
  return requestClient.post<string>(`${base}/unfreeze`, data);
}
