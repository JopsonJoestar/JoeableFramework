import type {
  Allocation,
  PlanSource,
  TaskResult,
  TaskSelection,
} from '#/api/locout/job-task';
import type { LocoutJobTaskItemRow } from '#/api/locout/job/model';

import { scaled } from '#/views/locin/operations/measure';

export function eligible(row: LocoutJobTaskItemRow, cancel: boolean) {
  return (
    !row.locoutJobWaveId &&
    (cancel
      ? row.locoutStatus === 20 &&
        scaled(row.pickQty) === 0n &&
        scaled(row.planQty) === scaled(row.taskQty)
      : row.locoutStatus === 10 && scaled(row.planQty) === 0n)
  );
}
export function selectSources(rows: PlanSource[]): Allocation[] {
  return rows.flatMap((row) =>
    row.qty && scaled(row.qty) > 0n
      ? [{ stockItemId: row.stockItemId, qty: row.qty }]
      : [],
  );
}
export function confirmLines(rows: TaskResult[]): TaskSelection[] {
  return rows
    .filter((row) => row.success)
    .map((row) => ({
      locoutJobTaskItemId: row.locoutJobTaskItemId,
      version: row.version,
      fingerprint: row.fingerprint,
      stocks: row.manual ? selectSources(row.sources ?? []) : undefined,
    }));
}
