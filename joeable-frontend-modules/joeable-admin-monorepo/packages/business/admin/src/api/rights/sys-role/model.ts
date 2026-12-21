export interface SysRoleRow {
  sysRoleId: string;
  sysRoleName: string;
  sysRoleCode: string;
  enabled: boolean;
  remark: null | string;
  parentId: null | string;
  sortNo: number;
}

export type SysRoleSave = Pick<
  SysRoleRow,
  'remark' | 'sortNo' | 'sysRoleName'
> &
  (
    | { sysRoleId: string }
    | { sysRoleId?: never; parentId: string; enabled: boolean }
  );
