import type { PlanLine } from '#/api/locin/job-plan/model';
import type { PendingPutaway } from '#/api/locin/job-put/model';
import type { Amount } from '#/api/shared/amount';

import { scaled } from '#/utils/decimal';

export interface PlanDraft extends PlanLine {
  label?: string;
}

export interface PutDraft {
  source: PendingPutaway;
  selected: boolean;
  qty: Amount;
  palletNo?: string;
}

export function byPallet(rows: PutDraft[], code: string) {
  return rows.filter(
    ({ source }) =>
      source.palletNo === code || source.originalPalletNo === code,
  );
}

export function needsRebinding(rows: PutDraft[]) {
  const retaining = new Set(
    rows.filter((r) => r.selected && r.palletNo).map((r) => r.palletNo),
  );
  return rows.some(
    (r) =>
      !!r.source.palletNo &&
      retaining.has(r.source.palletNo) &&
      (!r.selected || scaled(r.qty) < scaled(r.source.qty)),
  );
}
