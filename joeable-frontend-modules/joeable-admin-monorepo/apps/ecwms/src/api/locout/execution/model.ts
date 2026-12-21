export type Amount = number | string;
export interface ExecutionLineParam {
  id: string;
  version: number;
}

export interface LoadItemRow {
  availableQty: Amount;
  availablePiece: Amount;
  locoutLoadItemId: string;
  locoutJobReviewItemId: string;
  locoutJobId: string;
  locoutJobNo: string;
  skuName: string;
  skuCode: string;
  palletNo?: string;
  qtyUnit: string;
  pieceUnit: string;
  plannedPiece: Amount;
  plannedQty: Amount;
  loadQty: Amount;
  loadPiece: Amount;
  loadVolume: Amount;
  loadGrossWeight: Amount;
  loadNetWeight: Amount;
  loadArea: Amount;
  sourceVersion: number;
}

export interface LoadRow {
  vehicleId?: string;
  warehouseId: string;
  locoutLoadId: string;
  locoutLoadNo: string;
  vehicleNo?: string;
  loadTime?: string;
  selectionMode: string;
  locoutStatus: number;
  version: number;
  driverName: string;
  totalQty: Amount;
  totalPiece: Amount;
  pieceUnit: string;
  qtyUnit: string;
  remark?: string;
  items: LoadItemRow[];
}

export interface PickRow {
  warehouseId: string;
  locoutJobId: string;
  locoutJobNo: string;
  locoutOrderNo?: string;
  entrusterId: string;
  entrusterName: string;
  locoutJobWaveId?: string;
  stockItemId: string;
  locoutJobTaskItemId: string;
  wareBinCode: string;
  palletNo?: string;
  skuCode: string;
  skuName: string;
  shipperName: string;
  batchNo?: string;
  qtyUnit: string;
  pieceUnit: string;
  locoutJobPickItemId: string;
  version: number;
  locoutStatus: number;
  locoutJobWaveNo?: string;
  targetWareBinCode: string;
  targetPalletNo?: string;
  exceptionReason?: string;
  adjustReason: string;
  ruleSnapshot?: string;
  receiveTime: string;
  pickTime: string;
  pickOrder: number;
  groupId: string;
  members?: ExecutionLineParam[];
  planQty: Amount;
  planPiece: Amount;
  planVolume: Amount;
  planGrossWeight: Amount;
  planNetWeight: Amount;
  planArea: Amount;
  pickQty: Amount;
  pickPiece: Amount;
  pickVolume: Amount;
  pickGrossWeight: Amount;
  pickNetWeight: Amount;
  pickArea: Amount;
  reviewQty: Amount;
  reviewPiece: Amount;
  reviewVolume: Amount;
  reviewGrossWeight: Amount;
  reviewNetWeight: Amount;
  reviewArea: Amount;
}

export interface ReviewDetail {
  codes: { barcode: string; qty: Amount; locoutJobPickItemId: string }[];
  warehouseId: string;
  locoutJobId: string;
  locoutJobNo: string;
  locoutOrderNo?: string;
  entrusterId: string;
  entrusterName: string;
  locoutJobWaveId?: string;
  expressCode: string;
  expressNo?: string;
  items: PickRow[];
  locoutStatus: number;
  version: number;
}

export interface ReviewRow {
  warehouseId: string;
  locoutJobId: string;
  locoutJobNo: string;
  locoutOrderNo?: string;
  entrusterId: string;
  entrusterName: string;
  locoutJobWaveId?: string;
  stockItemId: string;
  locoutJobTaskItemId: string;
  wareBinCode: string;
  palletNo?: string;
  skuCode: string;
  skuName: string;
  shipperName: string;
  batchNo?: string;
  qtyUnit: string;
  pieceUnit: string;
  locoutJobPickItemId: string;
  locoutJobReviewItemId: string;
  reviewMode: string;
  barcode: string;
  reviewTime: string;
  reviewQty: Amount;
  reviewPiece: Amount;
  reviewVolume: Amount;
  reviewGrossWeight: Amount;
  reviewNetWeight: Amount;
  reviewArea: Amount;
  loadQty: Amount;
  loadPiece: Amount;
  loadVolume: Amount;
  loadGrossWeight: Amount;
  loadNetWeight: Amount;
  loadArea: Amount;
  locoutStatus: number;
  version: number;
  jobVersion: number;
}

export interface WaveJobRow {
  warehouseId: string;
  locoutJobId: string;
  locoutJobNo: string;
  locoutOrderNo?: string;
  entrusterId: string;
  entrusterName: string;
  locoutJobWaveId?: string;
  carrierId: string;
  carrierName?: string;
  bonded: boolean;
  platformCode: string;
  sendingTime: string;
  version: number;
}

export interface WavePreview {
  ruleName: string;
  jobs: string[];
  orderCount: number;
}

export interface WaveRow {
  warehouseId: string;
  locoutJobWaveId: string;
  locoutJobWaveNo: string;
  entrusterName: string;
  carrierName: string;
  bonded: boolean;
  waveStatus: number;
  startTime: string;
  finishTime: string;
  cancelReason: string;
  jobCount: number;
  createTime: string;
  version: number;
}

export interface WaveGroup {
  warehouseId: string;
  automatic: boolean;
  remark?: string;
  items: ExecutionLineParam[];
}

export interface LoadRequest {
  warehouseId: string;
  locoutLoadId?: string;
  version?: number;
  selectionMode: 'JOB' | 'REVIEW';
  eventKey: string;
  loadTime?: string;
  vehicleNo?: string;
  remark?: string;
  items: (ExecutionLineParam & { piece?: Amount })[];
}

export interface PickRequest {
  warehouseId: string;
  eventKey: string;
  locoutJobId?: string;
  locoutJobWaveId?: string;
  sourceBin: string;
  targetBin: string;
  targetPalletNo?: string;
  barcode: string;
  qty: Amount;
  items: ExecutionLineParam[];
}
