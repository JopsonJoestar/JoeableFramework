import type { ReviewRow } from '../job-review/model';
import type { LoadRequest, LoadRow } from './model';

import { requestClient } from '@joeable/core/api/request';

import { page } from '../shared/execution/execution-page';

const load = '/locout/load';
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
