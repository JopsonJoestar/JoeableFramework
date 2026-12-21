import type { PageQuery } from '@vben/types';

export type CostDirection = -1 | 1;
export interface TermsPage extends PageQuery {
  keyword?: string;
  warehouseId?: string;
  ieTag?: CostDirection;
  currencyCode?: string;
  enabled?: boolean;
  audited?: boolean;
  costRateCode?: string;
  entrusterId?: string;
  costCustomerId?: string;
}

export interface AuditFields {
  version: number;
  warehouseName: string;
  auditTime?: string;
  createTime: string;
  createName: string;
  updateTime: string;
  updateName: string;
}

export interface Terms {
  warehouseId: string;
  currencyCode: string;
  effectiveStartTime: string;
  effectiveEndTime?: string;
  ieTag: CostDirection;
  enabled: boolean;
  remark?: string;
}
export interface RateFilter {
  skuCostType?: string;
  bonded?: boolean;
  jobMode?: string;
}
export type TermAction = 'audit' | 'delete-by-id' | 'enabled';
