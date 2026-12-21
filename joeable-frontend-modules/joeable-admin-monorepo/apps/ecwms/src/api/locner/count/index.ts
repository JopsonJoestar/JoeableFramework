import type { PageQuery, PageResult } from '@vben/types';

import type {
  CountAllocation,
  CountOption,
  CountReading,
  CountRow,
} from './model';

import { requestClient } from '@joeable/core/api/request';

const path = '/locner/count';

export function countPage(params: PageQuery, signal: AbortSignal) {
  return requestClient.get<PageResult<CountRow>>(`${path}/page`, {
    params,
    signal,
  });
}
export function countDetail(
  locnerCountId: string,
  signal?: AbortSignal,
  barcode?: string,
) {
  return requestClient.get<CountRow>(`${path}/get-by-id`, {
    params: { locnerCountId, barcode },
    signal,
  });
}
export function saveCount(values: Record<string, unknown>, row?: CountRow) {
  const command = row ? 'update-by-id' : 'create';
  return requestClient.post<string>(`${path}/${command}`, {
    ...values,
    locnerCountId: row?.locnerCountId,
    version: row?.version,
  });
}
export function countAction(
  action: 'cancel' | 'claim' | 'plan',
  row: CountRow,
) {
  return requestClient.post<CountRow | null>(`${path}/${action}`, {
    locnerCountId: row.locnerCountId,
    version: row.version,
  });
}
export function countOptions(
  locnerCountId: string,
  barcode: string,
  signal: AbortSignal,
) {
  return requestClient.get<CountOption[]>(`${path}/options`, {
    params: { locnerCountId, barcode },
    signal,
  });
}
export function recordCount(
  row: CountRow,
  items: CountReading[],
  keyFor: (payload: object) => string,
) {
  const data = {
    locnerCountId: row.locnerCountId,
    version: row.version,
    items,
  };
  return requestClient.post<CountRow>(`${path}/record`, {
    ...data,
    requestKey: keyFor(data),
  });
}
export function recount(row: CountRow, countGroupIds: string[]) {
  return requestClient.post<CountRow>(`${path}/recount`, {
    locnerCountId: row.locnerCountId,
    version: row.version,
    countGroupIds,
  });
}
export function settle(
  row: CountRow,
  allocations: CountAllocation[],
  reason: string | undefined,
  keyFor: (payload: object) => string,
) {
  const data = {
    locnerCountId: row.locnerCountId,
    version: row.version,
    allocations,
    reason,
  };
  return requestClient.post<CountRow>(`${path}/settle`, {
    ...data,
    requestKey: keyFor(data),
  });
}
