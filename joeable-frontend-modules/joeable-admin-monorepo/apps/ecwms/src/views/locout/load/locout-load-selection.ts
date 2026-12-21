import type { ReviewRow } from '#/api/locout/job-review/model';
import type { LoadItemRow } from '#/api/locout/load/model';
import type { Amount } from '#/api/shared/amount';

import { decimal, left, scaled } from '#/utils/decimal';

export type LoadChoice = Pick<
  LoadItemRow,
  | 'availablePiece'
  | 'availableQty'
  | 'locoutJobId'
  | 'locoutJobNo'
  | 'locoutJobReviewItemId'
  | 'palletNo'
  | 'pieceUnit'
  | 'plannedPiece'
  | 'plannedQty'
  | 'qtyUnit'
  | 'skuCode'
  | 'skuName'
  | 'sourceVersion'
>;

export function selection(rows: ReviewRow[], byJob: boolean): LoadChoice[] {
  return rows.map((row) => ({
    locoutJobId: row.locoutJobId,
    locoutJobNo: row.locoutJobNo,
    locoutJobReviewItemId: row.locoutJobReviewItemId,
    skuCode: row.skuCode,
    skuName: row.skuName,
    palletNo: row.palletNo,
    qtyUnit: row.qtyUnit,
    pieceUnit: row.pieceUnit,
    availablePiece: left(row.reviewPiece, row.loadPiece),
    availableQty: left(row.reviewQty, row.loadQty),
    plannedPiece: left(row.reviewPiece, row.loadPiece),
    plannedQty: left(row.reviewQty, row.loadQty),
    sourceVersion: byJob ? row.jobVersion : row.version,
  }));
}

export function loadLines(rows: LoadChoice[], byJob: boolean) {
  if (byJob) {
    const jobs = new Map(
      rows.map((row) => [row.locoutJobId, row.sourceVersion]),
    );
    return [...jobs].map(([id, version]) => ({ id, version }));
  }
  return rows.map((row) => ({
    id: row.locoutJobReviewItemId,
    version: row.sourceVersion,
    piece: row.plannedPiece,
  }));
}

export function qtyForPiece(row: LoadChoice, piece?: Amount | null) {
  const full = scaled(row.availablePiece);
  const part = scaled(piece);
  if (!full || part > full || part <= 0n) return '0';
  return decimal((scaled(row.availableQty) * part + full / 2n) / full);
}
