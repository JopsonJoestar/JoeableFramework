import type { PageResult } from '@vben/types';

import type {
  AdjustRequest,
  BillAction,
  BillActionRequest,
  BillDetail,
  BillQuery,
  BillRow,
  BillTrace,
  ManualOption,
  ManualRequest,
} from './model';

import { requestClient } from '@joeable/core/api/request';

const path = '/cost/bill';
export function billPage(params: BillQuery, signal: AbortSignal) {
  return requestClient.get<PageResult<BillRow>>(`${path}/page`, {
    params,
    signal,
  });
}
export function billDetail(costId: string, signal: AbortSignal) {
  return requestClient.get<BillDetail>(`${path}/get-by-id`, {
    params: { costId },
    signal,
  });
}
export function billTrace(costItemId: string, signal: AbortSignal) {
  return requestClient.get<BillTrace>(`${path}/trace`, {
    params: { costItemId },
    signal,
  });
}
export function manualOptions(
  costContractId: string,
  date: string,
  signal: AbortSignal,
) {
  return requestClient.get<ManualOption[]>(`${path}/manual-options`, {
    params: { costContractId, date },
    signal,
  });
}
export function addManual(data: ManualRequest) {
  return requestClient.post<string>(`${path}/manual`, data);
}
export function adjustBill(data: AdjustRequest) {
  return requestClient.post<string>(`${path}/adjust`, data);
}
export function updateStatus(action: BillAction, data: BillActionRequest) {
  return requestClient.post(`${path}/${action}`, data);
}
