import type { Amount } from '#/api/locin/operation/model';

export interface CountScope {
  warehouseId: string;
  locnerCountType: 'ANNUAL' | 'MONTHLY' | 'MOVEMENT' | 'RECOUNT';
  locnerCountMethod: 'BLIND' | 'OPEN';
  freezeScope: boolean;
  wareZoneId?: string;
  wareBinId?: string;
  entrusterId?: string;
  shipperId?: string;
  supplierId?: string;
  skuId?: string;
  palletNo?: string;
  batchNo?: string;
  qcStatus?: string;
  putStartTime?: string;
  putEndTime?: string;
  eventStartTime?: string;
  eventEndTime?: string;
  remark?: string;
}

export interface CountRow extends CountScope {
  locnerCountId: string;
  locnerCountNo: string;
  locnerCountStatus: number;
  warehouseName: string;
  version: number;
  occupied: boolean;
  claimed: boolean;
  counterName?: string;
  auditName?: string;
  plannedTime?: string;
  auditTime?: string;
  createName?: string;
  createTime?: string;
  updateName?: string;
  updateTime?: string;
  groups?: CountGroup[];
  history?: { locnerCountNo: string; groups: CountGroup[] }[];
}

export interface CountGroup {
  countGroupId: string;
  wareBinId: string;
  wareBinCode: string;
  skuId?: string;
  skuName?: string;
  skuCode?: string;
  shipperName?: string;
  entrusterName?: string;
  packName?: string;
  batchNo?: string;
  palletNo?: string;
  productionDate?: string;
  expiryDate?: string;
  qcStatus?: string;
  qtyUnit?: string;
  stockQty?: Amount | null;
  groupQty?: Amount | null;
  scanQty?: Amount;
  countTime?: string;
  countId?: string;
  roundNo: number;
  sources?: CountSource[];
  remark?: string;
}
export interface CountSource {
  locnerCountItemId: string;
  stockOriginId: string;
  stockItemId: string;
  receiveTime?: string;
  maxLossQty: Amount;
  stockQty: Amount;
  lossQty?: Amount;
}
export interface CountOption {
  skuId: string;
  skuCode: string;
  skuName: string;
  packId: string;
  packName: string;
  shipperId: string;
  shipperName: string;
  entrusterId: string;
  qtyUnit: string;
}
export interface CountReading {
  countGroupId?: string;
  wareBinId?: string;
  skuId?: string;
  packId?: string;
  shipperId?: string;
  qty: Amount;
  batchNo?: string;
  palletNo?: string;
  qcStatus?: string;
  productionDate?: string;
  expiryDate?: string;
}
export interface CountAllocation {
  locnerCountItemId: string;
  lossQty: Amount;
}
