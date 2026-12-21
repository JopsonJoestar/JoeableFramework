import type { PageResult } from '@vben/types';

import type { SysLogDetail, SysLogQuery, SysLogRow } from './model';

import { requestClient } from '@joeable/core/api/request';

const base = '/logging/sys-log';

export function getSysLogPage(params: SysLogQuery, signal?: AbortSignal) {
  return requestClient.get<PageResult<SysLogRow>>(`${base}/page`, {
    params,
    signal,
  });
}

export function getSysLogById(sysLogId: string) {
  return requestClient.get<SysLogDetail>(`${base}/get-by-id`, {
    params: { sysLogId },
  });
}
