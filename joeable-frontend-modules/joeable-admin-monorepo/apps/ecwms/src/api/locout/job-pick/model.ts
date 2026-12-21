import type { Amount } from '../../shared/amount';
import type { ExecutionLineParam } from '../shared/execution/model';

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
