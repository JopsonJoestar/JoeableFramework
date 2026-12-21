import type { AuditResult, PageQuery } from '@vben/types';

import type { PackSave } from '#/api/basedata/pack/model';
export type Properties = Record<string, boolean | null | number | string>;
export type PackLevel = 'INNER' | 'MAIN' | 'OUTER' | 'PALLET';
export interface SkuPack {
  skuPackId?: string;
  packId?: string;
  pack?: PackSave & { enabled: boolean };
  enabled: boolean;
  palletDesc?: string;
  remark?: string;
}
export interface SkuBarcode {
  skuBarcodeId?: string;
  barcode: string;
  packId?: string;
  packLevel: PackLevel;
  enabled: boolean;
  remark?: string;
}
export interface SkuScanResult {
  skuId: string;
  skuCode: string;
  skuName: string;
  entrusterId: string;
  barcode: string;
  packId: string;
  packName: string;
  skuPackId: string;
  packLevel: PackLevel;
  quantity: number | string;
  unit: string;
  qtyUnit: string;
}

export interface SkuPackSnapshot {
  packId: string;
  packName: string;
  mainUnit: string;
  innerQty?: string;
  innerUnit?: string;
  outerQty?: string;
  outerUnit?: string;
  palletQty?: string;
  palletUnit?: string;
}

export interface SkuCatalogDetail {
  skuId: string;
  skuCode: string;
  skuName: string;
  skuSpec?: string;
  skuModel?: string;
  customerSkuCode?: string;
  hsCode?: string;
  customsRecordNo?: string;
  countryCode?: string;
  qtyUnit: string;
  volumeUnit?: string;
  weightUnit?: string;
  packId: string;
  convertedArea?: string;
  convertedVolume?: string;
  convertedGrossWeight?: string;
  convertedNetWeight?: string;
  packs: SkuPackSnapshot[];
}

export interface SkuSave {
  skuId?: string;
  version?: number;
  entrusterId?: string;
  skuCode: string;
  customerSkuCode?: string;
  helpCode?: string;
  skuName: string;
  skuNameEn?: string;
  skuSpec?: string;
  skuModel?: string;
  gift: boolean;
  countryCode?: string;
  hsCode?: string;
  brandName?: string;
  customsRecordNo?: string;
  packId?: string;
  skuCostType?: string;
  qtyUnit?: string;
  areaUnit?: string;
  volumeUnit?: string;
  sizeUnit?: string;
  weightUnit?: string;
  skuLength?: null | number | string;
  skuWidth?: null | number | string;
  skuHeight?: null | number | string;
  convertedArea?: null | number | string;
  convertedVolume?: null | number | string;
  convertedNetWeight?: null | number | string;
  convertedGrossWeight?: null | number | string;
  maxStock?: null | number | string;
  minStock?: null | number | string;
  expiryType?: string;
  expiryDays?: null | number;
  expiryWarningDays?: null | number;
  remark?: string;
  skuExtJson: Properties;
  packs: SkuPack[];
  barcodes: SkuBarcode[];
}

export interface SkuRow
  extends AuditResult, Omit<SkuSave, 'barcodes' | 'packs'> {
  skuId: string;
  version: number;
  enabled: boolean;
  entrusterId: string;
  entrusterName?: string;
  packName?: string;
  qtyUnit: string;
  packId: string;
}

export interface SkuQuery extends PageQuery {
  entrusterId?: string;
  skuCode?: string;
  customerSkuCode?: string;
  skuName?: string;
  enabled?: boolean;
  countryCode?: string;
  brandName?: string;
  hsCode?: string;
  skuCostType?: string;
  expiryType?: string;
  barcode?: string;
  skuExtJson?: string;
  createTimeStart?: string;
  createTimeEnd?: string;
}
export interface SkuDetail extends SkuRow {
  packs: SkuPack[];
  barcodes: SkuBarcode[];
}
