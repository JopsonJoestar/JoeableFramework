import type { PageResult } from '@vben/types';

import type { RentAction, RentPage, RentRow, RentScope } from './model';

import { requestClient } from '@joeable/core/api/request';

const path = '/cost/rent';

export function rentPage(params: RentPage, signal: AbortSignal) {
  return requestClient.get<PageResult<RentRow>>(`${path}/page`, {
    params,
    signal,
  });
}

export function rentDetail(costRentDayId: string, signal: AbortSignal) {
  return requestClient.get<RentRow>(`${path}/detail`, {
    params: { costRentDayId },
    signal,
  });
}

export function calculateRent(
  action: RentAction,
  scope: RentScope,
  signal: AbortSignal,
) {
  return requestClient.post<RentRow[]>(`${path}/${action}`, scope, { signal });
}
