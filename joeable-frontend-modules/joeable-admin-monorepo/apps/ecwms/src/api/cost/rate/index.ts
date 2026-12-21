import type { PageResult } from '@vben/types';

import type { Amount } from '../../shared/amount';
import type { TermAction, TermsPage } from '../shared/terms/model';
import type {
  RateId,
  RateOption,
  RateRow,
  RateWrite,
  Simulation,
} from './model';

import { requestClient } from '@joeable/core/api/request';

const path = '/cost/rate';

export function ratePage(params: TermsPage, signal: AbortSignal) {
  return requestClient.get<PageResult<RateRow>>(`${path}/page`, {
    params,
    signal,
  });
}
export function rateOptions(params: TermsPage, signal?: AbortSignal) {
  return requestClient.get<PageResult<RateOption>>(`${path}/options`, {
    params,
    signal,
  });
}
export function getRate(costRateId: string, signal?: AbortSignal) {
  return requestClient.get<RateRow>(`${path}/get-by-id`, {
    params: { costRateId },
    signal,
  });
}
export function saveRate(data: RateWrite, id?: RateId) {
  return requestClient.post<string>(
    `${path}/${id ? 'update-by-id' : 'create'}`,
    { ...data, ...id },
  );
}
export function changeRate(
  action: TermAction,
  data: RateId & { enabled?: boolean; audit?: boolean },
) {
  return requestClient.post<null>(`${path}/${action}`, data);
}
export function simulateRate(row: RateId, value: Amount) {
  return requestClient.post<Simulation>(`${path}/simulate`, {
    costRateId: row.costRateId,
    version: row.version,
    value,
  });
}
