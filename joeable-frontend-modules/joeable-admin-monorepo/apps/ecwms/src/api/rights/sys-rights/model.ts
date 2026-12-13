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
  sysRightsId: string;
  sysUserId: string;
  sysRoleId: string;
  sysRoleName: string;
  sysOrgId: string;
  sysOrgName: string;
  enabled: boolean;
  dataScope: DataScopeCode;
  extraOrgIds: string[];
}
export interface SysRightsOptions {
  items: SysRightsRow[];
  orgs: SysOrgRow[];
  roles: SysRoleRow[];
  dataScope: DataScopeCode;
  extraOrgCodes: string[];
}
export type SysRightsSave = Pick<SysRightsRow, 'dataScope' | 'extraOrgIds'> &
  (
    | Pick<SysRightsRow, 'enabled' | 'sysOrgId' | 'sysRoleId' | 'sysUserId'>
    | { sysRightsId: string }
  );
