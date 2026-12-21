import type { AuditResult } from '@vben/types';

export interface MoveDetail extends AuditResult {
  locnerMoveId: string;
  locnerMoveNo: string;
  locnerMoveType: string;
  locnerMoveStatus: number;
  warehouseId: string;
  warehouseName: string;
  version: number;
  remark?: string;
  auditTime?: string;
  instant: boolean;
  cancelReason?: string;
  reverseItems?: MoveItem[];
  items: MoveItem[];
}

export interface MoveItem {
  locnerMoveItemId: string;
  stockItemId: string;
  stockVersion: number;
  freeQty: string;
  stockOriginId: string;
  skuCode: string;
  skuName: string;
  shipperName?: string;
  batchNo?: string;
  qcStatus: string;
  qtyUnit: string;
  sourceWareBinId: string;
  sourceWareBinCode: string;
  targetWareBinId: string;
  targetWareBinCode: string;
  sourcePalletNo?: string;
  targetPalletNo?: string;
  planQty: string;
  moveQty: string;
  cancelQty: string;
}

export interface MoveDraft {
  warehouseId: string;
  locnerMoveType: string;
  remark?: string;
  locnerMoveId?: string;
  version?: number;
  items: {
    stockItemId: string;
    version: number;
    targetWareBinId: string;
    targetPalletNo?: string;
    planQty: string;
  }[];
}
