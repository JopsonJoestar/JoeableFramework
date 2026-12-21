import type { ReviewDetail } from '#/api/locout/execution/model';

import { decimal, scaled } from '#/views/locin/operations/measure';

export function matchScan(job: ReviewDetail, barcode: string) {
  const matches = new Map(
    job.codes
      .filter((code) => code.barcode === barcode)
      .map((code) => [code.locoutJobPickItemId, code.qty]),
  );
  return job.items.flatMap((row) => {
    const factor =
      matches.get(row.locoutJobPickItemId) ??
      (barcode === row.skuCode ? 1 : undefined);
    if (
      !factor ||
      ![30, 45].includes(row.locoutStatus) ||
      scaled(row.pickQty) <= scaled(row.reviewQty)
    )
      return [];
    return [{ row, qty: factor }];
  });
}

// 按主单位分别累计，避免在同一张作业中混加件、千克等不同单位。
export function progressByUnit(job: ReviewDetail) {
  const totals = new Map<string, { picked: bigint; reviewed: bigint }>();
  for (const row of job.items) {
    const total = totals.get(row.qtyUnit) ?? { picked: 0n, reviewed: 0n };
    total.picked += scaled(row.pickQty);
    total.reviewed += scaled(row.reviewQty);
    totals.set(row.qtyUnit, total);
  }
  return [...totals].map(([unit, { picked, reviewed }]) => ({
    unit,
    picked: decimal(picked),
    reviewed: decimal(reviewed),
    remaining: decimal(picked - reviewed),
  }));
}
