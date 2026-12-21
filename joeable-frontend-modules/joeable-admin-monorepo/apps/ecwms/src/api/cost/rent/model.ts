import type { PageQuery } from '@vben/types';

import type { Amount } from '#/api/cost/rate/model';

export interface RentScope {
  costContractId: string;
  date: string;
}

export interface RentPage extends PageQuery, RentScope {
  history: boolean;
}

export type RentAction = 'preview' | 'recalculate';
export type RentStatus = 'changed' | 'new' | 'same' | 'stored';

export interface RentSource {
  stockOriginId: string;
  shipperId: string;
  skuCode: string;
  skuCostType?: string;
  bonded: boolean;
  receiveTime: string;
  billableFrom: string;
  sourceUnit?: string;
  originalOpening: Amount;
  convertedOpening: Amount;
  originalClosing: Amount;
  convertedClosing: Amount;
  openingPallets: string[];
  closingPallets: string[];
}

export interface RentMovement {
  stockOriginId: string;
  stockEventItemId: string;
  palletNo?: string;
  changeType: string;
  originalValue: Amount;
  convertedValue: Amount;
}

export interface RentEvent {
  stockEventId: string;
  bizNo: string;
  eventTime: string;
  businessTime: string;
  physical: Amount;
  billable: Amount;
  movements: RentMovement[];
}

export interface RentStep {
  start: Amount;
  end?: Amount;
  value: Amount;
  price: Amount;
  amount: Amount;
}

export interface RentBasis {
  contractNo: string;
  contractRevision: number;
  rateNo: string;
  formulaCode: string;
  unitPrice?: Amount;
  minimumAmount?: Amount;
  pricingValue?: Amount;
  rawAmount?: Amount;
  minimumAdded?: Amount;
  steps?: RentStep[];
  freeDays: number;
  rentStart: string;
  sources: RentSource[];
  events: RentEvent[];
}

export interface RentRow {
  costRentDayId?: string;
  costContractRateId: string;
  warehouseId: string;
  timeZone: string;
  rentDate: string;
  revisionNo?: number;
  rentMethod: string;
  costBasis: string;
  costUnit?: string;
  openingValue: Amount;
  inboundValue: Amount;
  outboundValue: Amount;
  gainValue: Amount;
  lossValue: Amount;
  palletDeltaValue: Amount;
  closingValue: Amount;
  occupiedValue: Amount;
  peakValue: Amount;
  freeValue: Amount;
  maturedValue: Amount;
  billableOpening: Amount;
  billableClosing: Amount;
  billablePeak: Amount;
  costValue: Amount;
  cutoffTime: string;
  rateName: string;
  currencyCode: string;
  amount?: Amount;
  periodPricing: boolean;
  basis?: RentBasis;
  changed?: boolean;
  previousValue?: Amount;
  previousAmount?: Amount;
}
