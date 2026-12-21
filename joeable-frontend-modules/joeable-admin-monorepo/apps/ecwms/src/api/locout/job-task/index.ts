import type { PageQuery, PageResult } from '@vben/types';

import type { LocoutJobTaskItemRow } from '../job/model';

import { requestClient } from '@joeable/core/api/request';

export interface PlanSource {
  stockItemId: string;
  stockOriginId: string;
  wareBinCode: string;
  palletNo?: string;
  batchNo?: string;
  receiveTime: string;
  expiryDate?: string;
  availableQty: string;
  qty?: string;
  mode?: string;
}
export interface Allocation {
  stockItemId: string;
  qty: string;
}
export interface TaskSelection {
  locoutJobTaskItemId: string;
  version: number;
  stocks?: Allocation[];
  fingerprint?: string;
}
export interface TaskResult extends TaskSelection {
  locoutJobNo?: string;
  skuCode?: string;
  taskQty: string;
  qtyUnit: string;
  ruleName?: string;
  manual?: boolean;
  success: boolean;
  remaining?: string;
  message?: string;
  sources?: PlanSource[];
}
const path = '/locout/job-task';
export function taskPage(params: PageQuery, signal: AbortSignal) {
  return requestClient.get<PageResult<LocoutJobTaskItemRow>>(`${path}/page`, {
    params,
    signal,
  });
}
export function previewPlan(items: TaskSelection[], signal: AbortSignal) {
  return requestClient.post<TaskResult[]>(
    `${path}/plan-preview`,
    { items },
    { signal },
  );
}
export function applyPlan(
  items: TaskSelection[],
  eventKey: string,
  cancel: boolean,
) {
  return requestClient.post<TaskResult[]>(
    path + (cancel ? '/cancel-plan' : '/plan'),
    { items, eventKey },
  );
}
export function sources(locoutJobTaskItemId: string, signal: AbortSignal) {
  return requestClient.get<PlanSource[]>(`${path}/sources`, {
    params: { locoutJobTaskItemId },
    signal,
  });
}
export function reallocate(data: {
  eventKey: string;
  locoutJobPickItemId: string;
  version: number;
  adjustReason: string;
  stocks: Allocation[];
}) {
  return requestClient.post<null>('/locout/job-pick/reallocate', data);
}
