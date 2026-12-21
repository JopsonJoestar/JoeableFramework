import type { AuditResult, PageQuery } from '@vben/types';

export interface WareBinQuery extends PageQuery {
  warehouseId: string;
  wareBinCode?: string;
  wareBinName?: string;
  wareZoneId?: string;
  wareBinBarcode?: string;
  wareBinType?: string;
  enabled?: boolean;
}

export interface WareBinChanges {
  wareBinType?: string;
  wareBinLength?: number;
  wareBinWidth?: number;
  wareBinHeight?: number;
  maxQty?: number;
  maxVolume?: number;
  maxArea?: number;
  maxWeight?: number;
  maxPalletQty?: number;
  qtyUnit?: string;
  volumeUnit?: string;
  areaUnit?: string;
  weightUnit?: string;
  sizeUnit?: string;
  enabled?: boolean;
}

export interface WareBinSave extends WareBinChanges {
  warehouseId: string;
  wareBinCode: string;
  wareBinName: string;
  wareZoneId: string;
  wareBinBarcode?: string;
  wareBinType: string;
  wareBinRow?: number;
  wareBinColumn?: number;
  wareBinLayer?: number;
  putOrder?: number;
  pickOrder?: number;
  remark?: string;
  wareBinId?: string;
  version?: number;
}

export interface WareBinCapacity {
  areaLabel?: string;
  volumeLabel?: string;
  area?: number;
  areaUnit?: string;
  volume?: number;
  volumeUnit?: string;
}

export interface WareBinCapacityQuery {
  wareBinLength?: number;
  wareBinWidth?: number;
  wareBinHeight?: number;
  sizeUnit?: string;
  areaUnit?: string;
  volumeUnit?: string;
}

export interface WareBinSelection {
  wareBinId: string;
  version: number;
}

export interface WareBinRow extends AuditResult, WareBinSave {
  wareBinId: string;
  version: number;
  enabled: boolean;
  wareZoneName?: string;
}
