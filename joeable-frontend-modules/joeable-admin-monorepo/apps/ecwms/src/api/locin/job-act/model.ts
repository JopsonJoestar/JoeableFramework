import type { Amount } from '../../shared/amount';
import type {
  JobVersion,
  ProductInfo,
  Quality,
  Source,
} from '../shared/operation/model';

export interface TaskScan extends ProductInfo {
  locinJobTaskItemId: string;
  skuId: string;
  shipperId: string;
  shipperName: string;
  productionDate?: string;
  expiryDate?: string;
  countryCode?: string;
  taskPiece?: Amount;
  taskQty: Amount;
  actQty?: Amount;
  actPiece?: Amount;
  quantity: Amount;
  pieceQuantity?: Amount;
  decimalPlaces: number;
  taskVolume?: Amount;
  taskGrossWeight?: Amount;
  taskNetWeight?: Amount;
  packId: string;
}

export interface Measures {
  volume?: Amount;
  grossWeight?: Amount;
  netWeight?: Amount;
  area?: Amount;
}

export interface ReceiptLine extends Measures {
  locinJobTaskItemId: string;
  qty: Amount;
  piece?: Amount;
  qcStatus: Quality;
  palletNo?: string;
  batchNo?: string;
  productionDate?: string;
  expiryDate?: string;
  countryCode?: string;
}

export interface ReceiptInput extends JobVersion {
  eventKey: string;
  wareBinId: string;
  items: ReceiptLine[];
}

export interface ReceiptRecord extends Measures, Source {
  stockEventId: string;
  receiveTime: string;
  cancelled: boolean;
}

export interface BinScan {
  wareBinId: string;
  wareBinCode: string;
  wareBinName: string;
}
