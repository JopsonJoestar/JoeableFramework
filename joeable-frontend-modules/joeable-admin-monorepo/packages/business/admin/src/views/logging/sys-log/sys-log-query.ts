import type { SysLogQuery } from '../../../api/logging/sys-log/model';

import { logTimeRange } from '../shared/detail/log-time';

export type LogFilters = Omit<
  SysLogQuery,
  'endTime' | 'page' | 'pageSize' | 'startTime' | 'success'
> & {
  operationDates?: string[];
  success?: number;
};

export function buildLogQuery(
  page: { currentPage: number; pageSize: number },
  { operationDates, success, ...filters }: LogFilters,
  zone: string,
): SysLogQuery {
  return {
    ...filters,
    page: page.currentPage,
    pageSize: page.pageSize,
    success: typeof success === 'number' ? success === 1 : undefined,
    ...logTimeRange(operationDates, zone),
  };
}

export function formatDuration(ms: null | number | undefined) {
  if (typeof ms !== 'number') return '';
  return ms < 1000 ? `${ms} ms` : `${ms / 1000} s`;
}

export function logResult(success: boolean) {
  return success
    ? { color: 'success', label: 'admin.sysLog.ok' }
    : { color: 'error', label: 'admin.sysLog.fail' };
}
