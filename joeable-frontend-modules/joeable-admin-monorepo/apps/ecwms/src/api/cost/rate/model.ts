import type { Amount } from '../../shared/amount';
import type { AuditFields, RateFilter, Terms } from '../shared/terms/model';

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
export type RateId = Pick<RateRow, 'costRateId' | 'version'>;
export interface Simulation {
  amount: Amount;
  rawAmount: Amount;
  minimumAdded: Amount;
  steps: Record<string, Amount>[];
}
