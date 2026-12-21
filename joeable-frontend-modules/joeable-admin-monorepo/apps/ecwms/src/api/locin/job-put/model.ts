import type { Amount } from '../../shared/amount';
import type { PlanLine } from '../job-plan/model';
import type { JobVersion, Source } from '../shared/operation/model';

export interface PendingPutaway extends Source {
  stockItemId: string;
  skuId: string;
  shipperId: string;
  receiveTime: string;
  originalPalletNo?: string;
  decimalPlaces: number;
  planWareBinCode?: string;
  planQty: Amount;
}

export interface PutLine extends PlanLine {
  stockItemId: string;
  palletNo?: string;
}

export interface PutInput extends JobVersion {
  eventKey: string;
  items: PutLine[];
}

export interface PutRecord extends Source {
  stockEventId: string;
  locinJobPutItemId: string;
  planWareBinCode?: string;
  putTime: string;
  cancelled: boolean;
  warning?: string;
}
