import type { AuditResult, PageQuery } from '@vben/types';

export interface PackTrial {
  packId: string;
  mainQty?: number;
  innerQty?: number;
  outerQty?: number;
  palletQty?: number;
}

export interface PackSave {
  packId?: string;
  version?: number;
  packName: string;
  mainUnit?: string;
  innerQty?: null | number | string;
  innerUnit?: string;
  outerQty?: null | number | string;
  outerUnit?: string;
  palletQty?: null | number | string;
  palletUnit?: string;
  remark?: string;
}

export interface PackRow extends AuditResult, PackSave {
  packId: string;
  version: number;
  enabled: boolean;
  mainUnit: string;
}

export interface PackQuery extends PageQuery {
  packName?: string;
  mainUnit?: string;
  enabled?: boolean;
}
