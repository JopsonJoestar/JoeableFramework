import type { PageQuery } from '@vben/types';

export type LoginEventType = 'LOGIN_FAILURE' | 'LOGIN_SUCCESS' | 'LOGOUT';

export interface SysLoginLogQuery extends PageQuery {
  userKeyword?: string;
  eventType?: LoginEventType;
  loginIp?: string;
  sysOrgName?: string;
  sysRoleName?: string;
  traceId?: string;
  startTime?: string;
  endTime?: string;
}

export interface SysLoginLogRow {
  sysLoginLogId: string;
  sysUserCode: null | string;
  sysUserName: null | string;
  sysOrgName: null | string;
  sysRoleName: null | string;
  loginEventType: LoginEventType | null;
  loginIp: null | string;
  loginTime: null | string;
}

export interface SysLoginLogDetail extends SysLoginLogRow {
  sysUserId: null | string;
  sysRightsId: null | string;
  sysOrgId: null | string;
  sysOrgCode: null | string;
  sysRoleId: null | string;
  sysRoleCode: null | string;
  browser: null | string;
  operatingSystem: null | string;
  resultCode: null | number;
  reason: null | string;
  traceId: null | string;
}
