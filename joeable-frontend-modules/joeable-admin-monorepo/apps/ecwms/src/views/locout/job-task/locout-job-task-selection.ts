import type {
  LocoutJobTaskItemRow,
  TaskResult,
  TaskSelection,
} from '#/api/locout/job-task/model';

import { scaled } from '#/utils/decimal';

import { selectSources } from '../shared/allocation/locout-allocation-sources';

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
