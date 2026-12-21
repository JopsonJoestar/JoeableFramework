import type { Amount } from '../../shared/amount';
import type { ExecutionLineParam } from '../shared/execution/model';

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
