import type { BillAction, BillItem, BillRow } from '#/api/cost/bill/model';
import type { Amount } from '#/api/cost/rate/model';

// 金额已经由服务端按币别舍入，客户端仅处理展示位数，避免经过浮点数。
export function money(amount: Amount, decimalPlaces: number) {
  const [whole, fraction = ''] = String(amount).split('.');
  return decimalPlaces === 0
    ? whole
    : `${whole}.${fraction.padEnd(decimalPlaces, '0').slice(0, decimalPlaces)}`;
}

export function billActions(status: BillRow['costStatus']): BillAction[] {
  switch (status) {
    case 0: {
      return ['audit', 'cancel'];
    }
    case 10:
    case 30: {
      return ['reconcile'];
    }
    case 20: {
      return ['confirm', 'dispute'];
    }
    default: {
      return [];
    }
  }
}

export function canAdjust(row: BillRow) {
  return row.costType === 'NORMAL' && row.costStatus > 0;
}

export function lineGroup(row: BillItem) {
  if (row.cancelTime) return 'history';
  if (row.generationType === 'MANUAL') return 'manualLines';
  if (row.businessNode === 'STORAGE') return 'rent';
  return 'jobs';
}

export function visibleLines(
  items: BillItem[],
  tab: string,
  filters: { keyword?: string; costRateCode?: string; businessNode?: string },
) {
  const keyword = filters.keyword?.toLowerCase();
  return items.filter((i) => {
    if (lineGroup(i) !== tab) return false;
    if (filters.costRateCode && filters.costRateCode !== i.costRateCode)
      return false;
    if (filters.businessNode && filters.businessNode !== i.businessNode)
      return false;
    return (
      !keyword ||
      [i.skuCode, i.locJobNo, i.locoutLoadNo, i.billingObject, i.remark].some(
        (s) => s?.toLowerCase().includes(keyword),
      )
    );
  });
}
