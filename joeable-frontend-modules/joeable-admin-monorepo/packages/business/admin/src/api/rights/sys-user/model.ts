import type { AuditResult, PageQuery } from '@vben/types';

export interface SysUserRow extends AuditResult {
  sysUserId: string;
  sysUserCode: string;
  sysUserName: string;
  enabled: boolean;
  sysUserMobile: null | string;
  sysUserEmail: null | string;
  avatarFileId: null | string;
  lastLoginTime: null | string;
}

export interface SysUserDetail extends SysUserRow {
  remark: null | string;
  lastLoginIp: null | string;
  loginLockedUntil: null | string;
}

export type SysUserSummary = Pick<
  SysUserRow,
  'sysUserCode' | 'sysUserId' | 'sysUserName'
>;

export interface SysUserQuery extends PageQuery {
  sysUserCode?: string;
  sysUserName?: string;
  enabled?: boolean;
}

export type SysUserSave = Pick<
  SysUserDetail,
  'remark' | 'sysUserEmail' | 'sysUserMobile' | 'sysUserName'
> &
  (
    | { sysUserId: string }
    | {
        sysUserId?: never;
        sysUserCode: string;
        sysUserPwd: string;
        enabled?: boolean;
      }
  );
