import type { Amount } from '../../shared/amount';
import type { PickRow } from '../job-pick/model';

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
