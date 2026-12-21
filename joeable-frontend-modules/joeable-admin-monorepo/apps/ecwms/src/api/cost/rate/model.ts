import type { PageQuery } from '@vben/types';

export type Amount = number | string;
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
export interface PriceRange {
  rangeStart: Amount;
  rangeEnd?: Amount;
  price: Amount;
  remark?: string;
}
export interface RateWrite extends RateFilter, Terms {
  rateNo: string;
  rateName: string;
  costRateCode: string;
  costMode?: string;
  costBasis: string;
  costUnit?: string;
  chargeScope: string;
  formulaCode: string;
  minimumAmount?: Amount;
  minimumCycle?: string;
  price?: Amount;
  ranges: PriceRange[];
  businessNodes: string[];
}
export interface RateRow extends AuditFields, RateWrite {
  costRateId: string;
}
export type RateOption = Pick<
  RateRow,
  | 'costBasis'
  | 'costRateCode'
  | 'costRateId'
  | 'effectiveEndTime'
  | 'effectiveStartTime'
  | 'rateName'
  | 'rateNo'
>;
export type TermAction = 'audit' | 'delete-by-id' | 'enabled';
export type RateId = Pick<RateRow, 'costRateId' | 'version'>;
export interface Simulation {
  amount: Amount;
  rawAmount: Amount;
  minimumAdded: Amount;
  steps: Record<string, Amount>[];
}
