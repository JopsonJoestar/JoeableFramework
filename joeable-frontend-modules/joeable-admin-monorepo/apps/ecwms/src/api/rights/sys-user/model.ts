import type { PageQuery } from '@vben/types';

export interface SysUserRow {
  sysUserId: string;
  sysUserName: string;
  sysUserCode: string;
  enabled: boolean;
  remark: null | string;
  sysUserMobile: null | string;
  sysUserEmail: null | string;
  lastLoginTime: null | string;
  lastLoginIp?: null | string;
  createTime: string;
}
export interface SysUserQuery extends PageQuery {
  sysUserCode?: string;
  sysUserName?: string;
  enabled?: boolean;
  sysOrgId?: string;
  unassigned?: boolean;
}
export type SysUserSave = Pick<
  SysUserRow,
  'remark' | 'sysUserEmail' | 'sysUserMobile' | 'sysUserName'
> & {
  sysUserId?: string;
  sysUserCode?: string;
  enabled?: boolean;
  sysUserPwd?: string;
};
