export type Amount = number | string;
export type Quality = 'DEFECTIVE' | 'NORMAL';

interface JobVersion {
  locinJobId: string;
  version: number;
}

interface ProductInfo {
  skuCode: string;
  skuName: string;
  batchNo?: string;
  palletNo?: string;
  qtyUnit: string;
  pieceUnit?: string;
}

export interface TaskScan extends ProductInfo {
  locinJobTaskItemId: string;
  skuId: string;
  shipperId: string;
  shipperName: string;
  productionDate?: string;
  expiryDate?: string;
  countryCode?: string;
  taskPiece?: Amount;
  taskQty: Amount;
  actQty?: Amount;
  actPiece?: Amount;
  quantity: Amount;
  pieceQuantity?: Amount;
  decimalPlaces: number;
  taskVolume?: Amount;
  taskGrossWeight?: Amount;
  taskNetWeight?: Amount;
  packId: string;
}

export interface Measures {
  volume?: Amount;
  grossWeight?: Amount;
  netWeight?: Amount;
  area?: Amount;
}

export interface ReceiptLine extends Measures {
  locinJobTaskItemId: string;
  qty: Amount;
  piece?: Amount;
  qcStatus: Quality;
  palletNo?: string;
  batchNo?: string;
  productionDate?: string;
  expiryDate?: string;
  countryCode?: string;
}

export interface ReceiptInput extends JobVersion {
  eventKey: string;
  wareBinId: string;
  items: ReceiptLine[];
}

interface Source extends ProductInfo {
  locinJobTaskItemId: string;
  locinJobActItemId: string;
  stockOriginId: string;
  qcStatus: Quality;
  shipperName: string;
  qty: Amount;
  piece?: Amount;
  wareBinCode: string;
}

export interface ReceiptRecord extends Measures, Source {
  stockEventId: string;
  receiveTime: string;
  cancelled: boolean;
}

export interface PendingPutaway extends Source {
  stockItemId: string;
  skuId: string;
  shipperId: string;
  receiveTime: string;
  originalPalletNo?: string;
  decimalPlaces: number;
  planWareBinCode?: string;
  planQty: Amount;
}

export interface PlanLine {
  wareBinId: string;
  qty: Amount;
}

export interface PlanInput extends JobVersion {
  stockItemId: string;
  items: PlanLine[];
}

export interface PutLine extends PlanLine {
  stockItemId: string;
  palletNo?: string;
}

export interface PutInput extends JobVersion {
  eventKey: string;
  items: PutLine[];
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

export interface PutRecord extends Source {
  stockEventId: string;
  locinJobPutItemId: string;
  planWareBinCode?: string;
  putTime: string;
  cancelled: boolean;
  warning?: string;
}

export interface PlanAdvice {
  ruleName?: string;
  qty: Amount;
  remaining: Amount;
  allocations: { key: string; bin: string; qty: Amount }[];
}

export interface BinScan {
  wareBinId: string;
  wareBinCode: string;
  wareBinName: string;
}
