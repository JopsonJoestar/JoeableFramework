import type { PageQuery, PageResult } from '@vben/types';

import type {
  LocoutJobTaskItemRow,
  PlanSource,
  TaskResult,
  TaskSelection,
} from './model';

import { requestClient } from '@joeable/core/api/request';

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
