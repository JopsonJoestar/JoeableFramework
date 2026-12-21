import type { PageQuery } from '@vben/types';

import type { AuditFields, CostDirection } from '#/api/cost/shared/terms/model';
import type { Amount } from '#/api/shared/amount';

export type BillStatus = -100 | 0 | 10 | 20 | 30 | 100;
export type BillType = 'ADJUSTMENT' | 'NORMAL';
export interface BillRow extends AuditFields {
  costId: string;
  costNo: string;
  costContractId: string;
  contractNo: string;
  contractName: string;
  revisionNo: number;
  warehouseId: string;
  entrusterName: string;
  costCustomerName: string;
  costCustomerId: string;
  costType: BillType;
  originalCostId?: string;
  originalCostNo?: string;
  ieTag: CostDirection;
  costStatus: BillStatus;
  currencyCode: string;
  decimalPlaces: number;
  costStartTime: string;
  costEndTime: string;
  incomeAmount: Amount;
  expenseAmount: Amount;
  adjustAmount: Amount;
  adjustReason?: string;
  contactName?: string;
  confirmTime?: string;
}
export interface BillQuery extends PageQuery {
  warehouseId?: string;
  costContractId?: string;
  keyword?: string;
  date?: string;
  costStatus?: number;
  costType?: BillType;
  ieTag?: CostDirection;
}
export interface BillItem {
  costItemId: string;
  costRateCode: string;
  businessNode: string;
  generationType: string;
  costBasis: string;
  costValue: Amount;
  amount: Amount;
  price?: Amount;
  currencyCode: string;
  costUnit?: string;
  chargeScope?: string;
  billingObject?: string;
  costTime?: string;
  locJobNo?: string;
  locoutLoadNo?: string;
  skuCode?: string;
  revisionNo?: number;
  originalItemId?: string;
  previousItemId?: string;
  adjustReason?: string;
  manualReason?: string;
  remark?: string;
  cancelTime?: string;
  cancelReason?: string;
}
export interface BillTrace {
  sourceJson?: string;
  calculationJson?: string;
  contractSnapshot?: string;
  costRateJson?: string;
  costRateRangeJson?: string;
  itemRateRangeJson?: string;
}
export interface BillRecord {
  status: BillStatus;
  operatorId: string;
  time: string;
  contactName?: string;
  confirmDate?: string;
  remark?: string;
}
export interface BillDetail {
  bill: BillRow;
  items: BillItem[];
  adjustments: BillRow[];
  records: BillRecord[];
}
export interface ManualOption {
  costContractRateId: string;
  rateName: string;
  costRateCode: string;
  costBasis: string;
  costUnit?: string;
  nodes: string[];
}
export interface ManualRequest {
  costId?: string;
  warehouseId: string;
  costContractId: string;
  eventKey: string;
  version?: number;
  date: string;
  costContractRateId?: string;
  costRateCode: string;
  businessNode: string;
  costBasis: string;
  costValue: Amount;
  amount?: Amount;
  locJobType?: string;
  locJobNo?: string;
  providerId?: string;
  remark: string;
  manualReason: string;
}
export type BillAction =
  | 'audit'
  | 'cancel'
  | 'confirm'
  | 'dispute'
  | 'reconcile';
type BillId = Pick<BillRow, 'costId' | 'version' | 'warehouseId'>;
export interface BillActionRequest extends BillId {
  remark?: string;
  contactName?: string;
  confirmDate?: string;
}
export interface AdjustRequest extends BillId {
  eventKey: string;
  costItemId: string;
  adjustAmount: Amount;
  adjustReason: string;
}
