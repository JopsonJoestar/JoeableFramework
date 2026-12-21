import type { Allocation } from '../job-task/model';
import type { PickRequest, PickRow } from './model';

import { requestClient } from '@joeable/core/api/request';

import { page } from '../shared/execution/execution-page';

const pick = '/locout/job-pick';
export const pickPage = page<PickRow>(`${pick}/page`);
export function confirmPick(data: PickRequest) {
  return requestClient.post<null>(`${pick}/confirm`, data);
}

export function reportException(data: {
  warehouseId: string;
  locoutJobPickItemId: string;
  version: number;
  reason: string;
}) {
  return requestClient.post<null>(`${pick}/exception`, data);
}

export function rollbackPick(data: {
  warehouseId: string;
  locoutJobPickItemId: string;
  version: number;
  eventKey: string;
}) {
  return requestClient.post<null>(`${pick}/rollback`, data);
}

export function reallocate(data: {
  eventKey: string;
  locoutJobPickItemId: string;
  version: number;
  adjustReason: string;
  stocks: Allocation[];
}) {
  return requestClient.post<null>(`${pick}/reallocate`, data);
}
