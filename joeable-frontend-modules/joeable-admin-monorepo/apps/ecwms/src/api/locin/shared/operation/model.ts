import type { Amount } from '../../../shared/amount';

export type Quality = 'DEFECTIVE' | 'NORMAL';

export interface JobVersion {
  locinJobId: string;
  version: number;
}

export interface ProductInfo {
  skuCode: string;
  skuName: string;
  batchNo?: string;
  palletNo?: string;
  qtyUnit: string;
  pieceUnit?: string;
}

export interface Source extends ProductInfo {
  locinJobTaskItemId: string;
  locinJobActItemId: string;
  stockOriginId: string;
  qcStatus: Quality;
  shipperName: string;
  qty: Amount;
  piece?: Amount;
  wareBinCode: string;
}
