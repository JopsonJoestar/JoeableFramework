import type { PageQuery, PageResult } from '@vben/types';

import type {
  Amount,
  ExecutionLineParam,
  LoadRequest,
  LoadRow,
  PickRequest,
  PickRow,
  ReviewDetail,
  ReviewRow,
  WaveGroup,
  WaveJobRow,
  WavePreview,
  WaveRow,
} from './model';

import { requestClient } from '@joeable/core/api/request';
export type { PickRow } from './model';

const pick = '/locout/job-pick';
const wave = '/locout/job-wave';
const review = '/locout/job-review';
const load = '/locout/load';

function page<T>(url: string) {
  return (params: PageQuery, signal: AbortSignal) =>
    requestClient.get<PageResult<T>>(url, { params, signal });
}
export const pickPage = page<PickRow>(`${pick}/page`);
export const wavePage = page<WaveRow>(`${wave}/page`);
export const waveCandidates = page<WaveJobRow>(`${wave}/candidates`);
export const reviewPage = page<ReviewRow>(`${review}/page`);
export const loadPage = page<LoadRow>(`${load}/page`);
export const loadCandidates = page<ReviewRow>(`${load}/candidates`);

/** 按作业挑选的确认清单必须包含整单待装量，不能只展示当前页或筛选命中的复核行。 */
export async function pendingJobs(
  warehouseId: string,
  ids: string[],
  signal: AbortSignal,
) {
  const rows: ReviewRow[] = [];
  for (let start = 0; start < ids.length; start += 50) {
    const locoutJobIds = ids.slice(start, start + 50).join(',');
    for (let current = 1; ; current++) {
      const params = {
        warehouseId,
        locoutJobIds,
        page: current,
        pageSize: 100,
      };
      const result = await loadCandidates(params, signal);
      signal.throwIfAborted();
      if (!result.items?.length) break;
      rows.push(...result.items);
      if (current * params.pageSize >= result.total) break;
    }
  }
  return rows;
}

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

export function wavePickItems(
  warehouseId: string,
  locoutJobWaveId: string,
  signal: AbortSignal,
) {
  return requestClient.get<PickRow[]>(`${wave}/pick-items`, {
    params: { warehouseId, locoutJobWaveId },
    signal,
  });
}

export function previewWave(data: WaveGroup) {
  return requestClient.post<WavePreview[]>(`${wave}/preview`, data);
}

export function createWave(data: WaveGroup) {
  return requestClient.post<string[]>(`${wave}/create`, data);
}

export function auditWave({
  warehouseId,
  locoutJobWaveId,
  version,
  waveStatus,
}: WaveRow) {
  return requestClient.post<null>(`${wave}/audit`, {
    warehouseId,
    locoutJobWaveId,
    version,
    audit: waveStatus === 0,
  });
}

export function cancelWave(
  { warehouseId, locoutJobWaveId, version }: WaveRow,
  reason: string,
) {
  return requestClient.post<null>(`${wave}/cancel`, {
    warehouseId,
    locoutJobWaveId,
    version,
    reason,
  });
}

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

export function getLoad(
  warehouseId: string,
  locoutLoadId: string,
  signal: AbortSignal,
) {
  return requestClient.get<LoadRow>(`${load}/get-by-id`, {
    params: { warehouseId, locoutLoadId },
    signal,
  });
}

export function saveLoad(data: LoadRequest, confirm: boolean) {
  const draft = data.locoutLoadId ? 'update-by-id' : 'create';
  return requestClient.post<string>(
    `${load}/${confirm ? 'confirm' : draft}`,
    data,
  );
}

export function cancelLoad({ warehouseId, locoutLoadId, version }: LoadRow) {
  return requestClient.post<null>(`${load}/cancel`, {
    warehouseId,
    locoutLoadId,
    version,
  });
}
