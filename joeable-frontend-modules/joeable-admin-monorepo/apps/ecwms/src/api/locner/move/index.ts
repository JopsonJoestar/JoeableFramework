import type { PageQuery, PageResult } from '@vben/types';

import type { MoveDetail, MoveDraft } from './model';

import { requestClient } from '@joeable/core/api/request';

const base = '/locner/move';

export function movePage(params: PageQuery, signal: AbortSignal) {
  return requestClient.get<PageResult<MoveDetail>>(`${base}/page`, {
    params,
    signal,
  });
}

export function getMove(
  warehouseId: string,
  locnerMoveId: string,
  signal: AbortSignal,
) {
  return requestClient.get<MoveDetail>(`${base}/get-by-id`, {
    params: { warehouseId, locnerMoveId },
    signal,
  });
}

export function saveMove(data: MoveDraft) {
  return requestClient.post<string>(
    `${base}/${data.locnerMoveId ? 'update-by-id' : 'create'}`,
    data,
  );
}

export function processMove(
  data: (
    | { action: 'audit' }
    | { action: 'cancel'; reason: string }
    | {
        action: 'execute';
        items: {
          locnerMoveItemId: string;
          targetWareBinId: string;
          moveQty: string;
        }[];
      }
  ) & {
    warehouseId: string;
    locnerMoveId: string;
    version: number;
    eventKey: string;
  },
) {
  const { action, ...payload } = data;
  return requestClient.post<string>(`${base}/${action}`, payload);
}
