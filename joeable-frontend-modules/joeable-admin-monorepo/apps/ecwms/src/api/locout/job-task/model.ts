import type { SkuPackSnapshot } from '#/api/basedata/sku/model';

export interface LocoutJobTaskItemRow {
  locoutJobTaskItemId: string;
  locoutJobId: string;
  locoutOrderItemId?: string;
  lineNo: number;
  locoutStatus: number;
  entrusterId: string;
  shipperId: string;
  supplierId?: string;
  skuId: string;
  skuCode: string;
  customerSkuCode?: string;
  skuName: string;
  skuSpec?: string;
  skuModel?: string;
  barcode?: string;
  hsCode?: string;
  customsRecordNo?: string;
  batchNo?: string;
  palletNo?: string;
  productionDate?: string;
  expiryDate?: string;
  countryCode?: string;
  qcStatus?: string;
  taskPiece?: string;
  taskQty: string;
  taskVolume?: string;
  taskNetWeight?: string;
  taskGrossWeight?: string;
  packId: string;
  pieceUnit?: string;
  qtyUnit: string;
  volumeUnit?: string;
  weightUnit?: string;
  packSnapshot?: SkuPackSnapshot;
  price?: string;
  currencyCode?: string;
  totalAmount?: string;
  itemExtJson?: Record<string, boolean | null | number | string>;
  remark?: string;
  version: number;
  shipperName?: string;
  packName: string;
  planPiece?: string;
  planQty: string;
  planVolume?: string;
  planNetWeight?: string;
  planGrossWeight?: string;
  pickPiece?: string;
  pickQty: string;
  pickVolume?: string;
  pickNetWeight?: string;
  pickGrossWeight?: string;
  reviewPiece?: string;
  reviewQty: string;
  reviewVolume?: string;
  reviewNetWeight?: string;
  reviewGrossWeight?: string;
  loadPiece?: string;
  loadQty: string;
  loadVolume?: string;
  loadNetWeight?: string;
  loadGrossWeight?: string;
  planId?: string;
  planTime?: string;
  locoutJobNo: string;
  warehouseId: string;
  locoutJobWaveId?: string;
}

export interface PlanSource {
  stockItemId: string;
  stockOriginId: string;
  wareBinCode: string;
  palletNo?: string;
  batchNo?: string;
  receiveTime: string;
  expiryDate?: string;
  availableQty: string;
  qty?: string;
  mode?: string;
}
export interface Allocation {
  stockItemId: string;
  qty: string;
}
export interface TaskSelection {
  locoutJobTaskItemId: string;
  version: number;
  stocks?: Allocation[];
  fingerprint?: string;
}
export interface TaskResult extends TaskSelection {
  locoutJobNo?: string;
  skuCode?: string;
  taskQty: string;
  qtyUnit: string;
  ruleName?: string;
  manual?: boolean;
  success: boolean;
  remaining?: string;
  message?: string;
  sources?: PlanSource[];
}
