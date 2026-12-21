import type { Amount } from '../../shared/amount';
import type {
  JobVersion,
  ProductInfo,
  Quality,
} from '../shared/operation/model';

export interface PlanLine {
  wareBinId: string;
  qty: Amount;
}

export interface PlanInput extends JobVersion {
  stockItemId: string;
  items: PlanLine[];
}

export interface PlanRecord extends ProductInfo {
  locinJobPlanItemId: string;
  stockItemId: string;
  planWareBinCode: string;
  planQty: Amount;
  planPiece?: Amount;
  putQty: Amount;
  ruleName?: string;
  qcStatus: Quality;
  locinStatus: number;
  createTime: string;
}

export interface PlanAdvice {
  ruleName?: string;
  qty: Amount;
  remaining: Amount;
  allocations: { key: string; bin: string; qty: Amount }[];
}
