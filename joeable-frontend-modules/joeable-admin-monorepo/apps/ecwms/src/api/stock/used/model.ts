export interface StockRestriction {
  bizNo: string;
  kind: 'FROZEN' | 'LOCOUT' | 'MOVE';
  qty: number | string;
  reason?: string;
  time?: string;
}
