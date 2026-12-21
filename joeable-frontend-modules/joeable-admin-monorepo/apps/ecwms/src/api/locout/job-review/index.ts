import type { Amount } from '../../shared/amount';
import type { ExecutionLineParam } from '../shared/execution/model';
import type { ReviewDetail, ReviewRow } from './model';

import { requestClient } from '@joeable/core/api/request';

import { page } from '../shared/execution/execution-page';

const review = '/locout/job-review';
export const reviewPage = page<ReviewRow>(`${review}/page`);
export function scanJob(
  warehouseId: string,
  locoutJobNo: string,
  signal: AbortSignal,
) {
  return requestClient.get<ReviewDetail>(`${review}/scan-job`, {
    params: { warehouseId, locoutJobNo },
    signal,
  });
}

export function autoReview(data: {
  warehouseId: string;
  locoutJobId: string;
  version: number;
  eventKey: string;
  sorted?: boolean;
}) {
  return requestClient.post<null>(`${review}/auto`, data);
}

export function confirmReview(data: {
  warehouseId: string;
  locoutJobId: string;
  locoutJobPickItemId: string;
  barcode: string;
  qty: Amount;
  version: number;
  eventKey: string;
}) {
  return requestClient.post<null>(`${review}/confirm`, data);
}

export function cancelReview(warehouseId: string, items: ExecutionLineParam[]) {
  return requestClient.post<null>(`${review}/cancel`, { warehouseId, items });
}
