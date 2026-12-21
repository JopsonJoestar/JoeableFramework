import type { Amount } from '#/api/locin/operation/model';
import type {
  CountAllocation,
  CountGroup,
  CountSource,
} from '#/api/locner/count/model';

import { decimal, scaled } from '#/views/locin/operations/measure';

const zero = scaled(0);

export interface LossSource extends CountSource {
  countGroupId: string;
  wareBinCode: string;
  skuName?: string;
  batchNo?: string;
  difference: string;
}
export function difference(group: CountGroup) {
  if (
    group.stockQty === null ||
    group.stockQty === undefined ||
    group.groupQty === null ||
    group.groupQty === undefined
  )
    return undefined;
  const amount = scaled(group.groupQty) - scaled(group.stockQty);
  if (amount < zero) return `-${decimal(-amount)}`;
  return amount > zero ? `+${decimal(amount)}` : '0';
}
export function losses(groups: CountGroup[]): LossSource[] {
  return groups.flatMap((group) => {
    const delta = difference(group);
    if (!delta?.startsWith('-')) return [];
    return (group.sources ?? []).map((source) => ({
      ...source,
      countGroupId: group.countGroupId,
      wareBinCode: group.wareBinCode,
      skuName: group.skuName,
      batchNo: group.batchNo,
      difference: delta,
    }));
  });
}
export function allocations(
  groups: CountGroup[],
  values: Record<string, Amount | null | undefined>,
): CountAllocation[] | undefined {
  const result: CountAllocation[] = [];
  for (const group of groups) {
    const delta = difference(group);
    if (!delta?.startsWith('-')) continue;
    let sum = zero;
    for (const source of group.sources ?? []) {
      const id = source.locnerCountItemId;
      const input = values[id];
      if (input && !/^\d+(?:\.\d{1,6})?$/u.test(String(input)))
        return undefined;
      const value = scaled(input);
      if (value > scaled(source.maxLossQty)) return undefined;
      if (value > zero)
        result.push({ locnerCountItemId: id, lossQty: decimal(value) });
      sum += value;
    }
    if (sum !== scaled(delta.slice(1))) return undefined;
  }
  return result;
}
