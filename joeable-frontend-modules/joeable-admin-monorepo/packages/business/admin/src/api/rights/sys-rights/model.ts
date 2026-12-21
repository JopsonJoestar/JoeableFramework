import type { SysOrgRow } from '../sys-org/model';
import type { SysRoleRow } from '../sys-role/model';

export const DataScope = {
  SELF: '1',
  DEPARTMENT: '2',
  SUBTREE: '3',
  ALL: '9',
} as const;
export type DataScopeCode = (typeof DataScope)[keyof typeof DataScope];

export interface SysRightsRow {
  manageable: boolean;
  readOnlyReason: 'outsideScope' | 'protectedAccount' | 'sameRole' | null;
  sysRightsId: string;
  sysUserId: null | string;
  sysRoleId: null | string;
  sysRoleName: null | string;
  sysOrgId: null | string;
  sysOrgName: null | string;
  enabled: boolean;
  dataScope: DataScopeCode | null;
  extraOrgIds: string[];
}
export interface SysRightsOptions {
  canCreate: boolean;
  items: SysRightsRow[];
  orgs: SysOrgRow[];
  roles: SysRoleRow[];
  dataScope: DataScopeCode;
  extraOrgCodes: string[];
}
export type SysRightsSave = {
  dataScope: DataScopeCode;
  extraOrgIds: string[];
} & (
  | { enabled: boolean; sysOrgId: string; sysRoleId: string; sysUserId: string }
  | { sysRightsId: string }
);
