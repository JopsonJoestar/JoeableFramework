export const OrgType = { COMPANY: 'C', DEPARTMENT: 'D' } as const;
export type OrgTypeCode = (typeof OrgType)[keyof typeof OrgType];

export interface SysOrgRow {
  sysOrgId: string;
  sysOrgName: string;
  sysOrgCode: string;
  enabled: boolean;
  remark: null | string;
  parentId: null | string;
  sortNo: number;
  sysOrgType: OrgTypeCode;
}

export type SysOrgSave = Pick<SysOrgRow, 'remark' | 'sortNo' | 'sysOrgName'> & {
  sysOrgId?: string;
  parentId?: null | string;
  enabled?: boolean;
  sysOrgType?: OrgTypeCode;
};
