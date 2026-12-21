import type { AuditResult } from '@vben/types';

export interface FrozenDetail extends AuditResult {
  locnerFrozenId: string;
  locnerFrozenNo: string;
  locnerFrozenType: string;
  locnerFrozenStatus: number;
  warehouseId: string;
  warehouseName: string;
  version: number;
  remark?: string;
  auditTime?: string;
  locnerCountId?: string;
  items: FrozenItem[];
}

export interface FrozenItem {
  locnerFrozenItemId: string;
  stockItemId: string;
  stockVersion: number;
  stockOriginId: string;
  skuCode: string;
  skuName: string;
  shipperName?: string;
  batchNo?: string;
  qcStatus: string;
  qtyUnit: string;
  wareBinCode: string;
  palletNo?: string;
  frozenQty: string;
  unfrozenQty: string;
  unfrozenReason?: string;
}

export interface FrozenDraft {
  warehouseId: string;
  locnerFrozenType: string;
  remark?: string;
  eventKey: string;
  items: {
    stockItemId: string;
    version: number;
    frozenQty: string;
  }[];
}
