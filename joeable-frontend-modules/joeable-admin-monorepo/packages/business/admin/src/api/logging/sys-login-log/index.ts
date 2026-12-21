import type { PageResult } from '@vben/types';

import type {
  SysLoginLogDetail,
  SysLoginLogQuery,
  SysLoginLogRow,
} from './model';

import { requestClient } from '@joeable/core/api/request';

const base = '/logging/sys-login-log';

export function getSysLoginLogPage(
  params: SysLoginLogQuery,
  signal?: AbortSignal,
) {
  return requestClient.get<PageResult<SysLoginLogRow>>(`${base}/page`, {
    params,
    signal,
  });
}

export function getSysLoginLogById(sysLoginLogId: string) {
  return requestClient.get<SysLoginLogDetail>(`${base}/get-by-id`, {
    params: { sysLoginLogId },
  });
}
