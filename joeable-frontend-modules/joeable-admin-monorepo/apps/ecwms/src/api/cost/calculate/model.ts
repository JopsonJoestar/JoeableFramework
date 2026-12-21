import type {
  BillItem,
  BillStatus,
  BillTrace,
  BillType,
} from '#/api/cost/bill/model';
import type { CostDirection } from '#/api/cost/shared/terms/model';
import type { Amount } from '#/api/shared/amount';

export interface PreviewRequest {
  warehouseId: string;
  date: string;
  costContractIds: string[];
}
export interface PreviewLine {
  item: Omit<BillItem, 'costItemId'>;
  trace: BillTrace;
}
export interface CalculateSource {
  businessNode: string;
  locJobNo: string;
  locoutLoadNo?: string;
  eventId: string;
  businessTime: string;
  skuCode?: string;
  qty?: Amount;
  qtyUnit?: string;
  matched: string[];
  pending?: boolean;
  error?: string;
}
export interface ContractPreview {
  costContractId: string;
  contractNo?: string;
  contractName?: string;
  revisionNo?: number;
  start?: string;
  end?: string;
  closed?: boolean;
  fingerprint?: string;
  currencyCode?: string;
  ieTag?: CostDirection;
  total?: Amount;
  costNo?: string;
  costStatus?: BillStatus;
  rentDays?: number;
  errors: string[];
  lines: PreviewLine[];
  sources: CalculateSource[];
}
export interface ContractRequest {
  costContractId: string;
  date: string;
  fingerprint: string;
  eventKey: string;
}
export interface CalculationResult {
  costContractId: string;
  costId?: string;
  costNo?: string;
  costType?: BillType;
  existing?: boolean;
  error?: string;
}
