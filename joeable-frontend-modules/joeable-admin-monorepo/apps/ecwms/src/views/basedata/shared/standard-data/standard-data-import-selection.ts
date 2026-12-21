import type { ImportStatusCode } from '@joeable/core';

import type {
  StandardImportResult,
  StandardImportRow,
} from '#/api/basedata/shared/standard-data/model';

import { ImportStatus } from '@joeable/core';

export const importStatuses = {
  created: ImportStatus.CREATE,
  updated: ImportStatus.UPDATE,
  skipped: ImportStatus.SKIP,
  restricted: ImportStatus.RESTRICTED,
} as const satisfies Record<keyof StandardImportResult, ImportStatusCode>;

export function selectWithBases(
  rows: StandardImportRow[],
  chosen: Set<string>,
) {
  const required = new Set<string>();
  const missing = new Set(
    rows
      .filter((row) => Object.keys(row.current).length === 0)
      .map((row) => row.code),
  );
  for (const row of rows) {
    const base = row.standard.baseUnitCode;
    if (base && chosen.has(row.code) && missing.has(base)) required.add(base);
  }
  return { required, codes: new Set([...chosen, ...required]) };
}

export function disposition(
  row: StandardImportRow,
  overwrite: boolean,
): keyof StandardImportResult {
  if (row.referenced || row.invalidBase) return 'restricted';
  if (Object.keys(row.current).length === 0) return 'created';
  if (overwrite && row.changes.length > 0) return 'updated';
  return 'skipped';
}
