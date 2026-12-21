import type { Allocation, PlanSource } from '#/api/locout/job-task/model';

import { scaled } from '#/utils/decimal';
export function selectSources(rows: PlanSource[]): Allocation[] {
  return rows.flatMap((row) =>
    row.qty && scaled(row.qty) > 0n
      ? [{ stockItemId: row.stockItemId, qty: row.qty }]
      : [],
  );
}
