import type {
  LoginEventType,
  SysLoginLogQuery,
} from '../../../api/logging/sys-login-log/model';

import { logTimeRange } from '../shared/detail/log-time';

export type LoginLogFilters = Omit<
  SysLoginLogQuery,
  'endTime' | 'page' | 'pageSize' | 'startTime'
> & {
  loginDates?: string[];
};

export const eventColors = {
  LOGIN_SUCCESS: 'success',
  LOGIN_FAILURE: 'error',
  LOGOUT: 'blue',
} satisfies Record<LoginEventType, string>;

export function buildLoginLogQuery(
  page: { currentPage: number; pageSize: number },
  { loginDates, ...filters }: LoginLogFilters,
  zone: string,
): SysLoginLogQuery {
  return {
    ...filters,
    page: page.currentPage,
    pageSize: page.pageSize,
    ...logTimeRange(loginDates, zone),
  };
}
