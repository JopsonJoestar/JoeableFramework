import type {
  AuditFields,
  RateFilter,
  Terms,
} from '#/api/cost/shared/terms/model';

export interface ContractRate extends RateFilter {
  costRateId: string;
  ratePriority: number;
  enabled: boolean;
  remark?: string;
  rateNo?: string;
  rateName?: string;
  costRateCode?: string;
}

export interface ContractWrite extends Terms {
  contractNo: string;
  contractName: string;
  entrusterId: string;
  shipperId?: string;
  costCustomerId: string;
  serviceRole?: string;
  rentMethod: string;
  freeDays: number;
  settlementDay: number;
  rentStart: string;
  rates: ContractRate[];
}
export interface ContractRow extends AuditFields, ContractWrite {
  revisionNo: number;
  costContractId: string;
  revisions: ContractOption[];
  entrusterName: string;
  shipperName?: string;
  costCustomerName: string;
}
export type ContractOption = Pick<
  ContractRow,
  | 'contractName'
  | 'contractNo'
  | 'costContractId'
  | 'costCustomerId'
  | 'currencyCode'
  | 'effectiveEndTime'
  | 'effectiveStartTime'
  | 'entrusterId'
  | 'ieTag'
  | 'revisionNo'
  | 'warehouseId'
>;
export interface ContractPeriod {
  start: string;
  end: string;
  closed: boolean;
}
export type ContractId = Pick<ContractRow, 'costContractId' | 'version'>;
