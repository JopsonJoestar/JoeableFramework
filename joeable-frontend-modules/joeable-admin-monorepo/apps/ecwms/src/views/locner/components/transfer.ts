import type { FrozenDetail, FrozenItem } from '#/api/locner/frozen/model';
import type { MoveDetail, MoveItem } from '#/api/locner/move/model';
import type { StockRow } from '#/api/stock';

import { decimal, scaled } from '#/views/locin/operations/measure';

export type WorkType = 'frozen' | 'move';
export type WorkRecord = FrozenDetail | MoveDetail;
export type WorkAction =
  | 'cancel'
  | 'create'
  | 'detail'
  | 'edit'
  | 'execute'
  | 'reverse'
  | 'unfreeze';

export interface WorkEditor {
  action: WorkAction;
  record?: WorkRecord;
  warehouseId?: string;
  stockItemId?: string;
}

export interface WorkLine {
  stock: StockRow;
  itemId?: string;
  original?: string;
  completed?: string;
  cancelled?: string;
  remaining: string;
  quantity?: string;
  targetWareBinId?: string;
  targetWareBinCode?: string;
  targetPalletNo?: string;
  releaseReason?: string;
}

export function documentNo(record: WorkRecord) {
  return 'locnerMoveNo' in record ? record.locnerMoveNo : record.locnerFrozenNo;
}

export function available(row: StockRow) {
  if (row.freeQty !== undefined && row.freeQty !== null)
    return String(row.freeQty);
  const value =
    scaled(row.stockQty) - scaled(row.usedQty) - scaled(row.frozenQty);
  return decimal(value > 0n ? value : 0n);
}

export function selectStock(
  selected: StockRow[],
  current: WorkLine[],
  defaultBin?: string,
) {
  const previous = new Map(current.map((r) => [r.stock.stockItemId, r]));
  return selected.map((stock): WorkLine => {
    const existing = previous.get(stock.stockItemId);
    if (existing) return existing;
    const remaining = available(stock);
    return {
      stock,
      remaining,
      quantity: remaining,
      targetWareBinId: defaultBin,
      targetPalletNo: stock.palletNo,
    };
  });
}

export function lineFromRecord(
  row: FrozenItem | MoveItem,
  drafting = false,
): WorkLine {
  const move = 'sourceWareBinId' in row;
  const original = move ? row.planQty : row.frozenQty;
  const completed = move ? row.moveQty : row.unfrozenQty;
  const cancelled = move ? row.cancelQty : undefined;
  const remaining = decimal(
    scaled(original) - scaled(completed) - scaled(cancelled),
  );
  return {
    stock: {
      createId: null,
      createName: null,
      createTime: null,
      updateId: null,
      updateName: null,
      updateTime: null,
      stockItemId: row.stockItemId,
      stockOriginId: row.stockOriginId,
      skuCode: row.skuCode,
      skuName: row.skuName,
      batchNo: row.batchNo,
      shipperName: row.shipperName,
      qcStatus: row.qcStatus,
      qtyUnit: row.qtyUnit,
      version: row.stockVersion,
      freeQty: move ? row.freeQty : undefined,
      wareBinId: move ? row.sourceWareBinId : undefined,
      wareBinCode: move ? row.sourceWareBinCode : row.wareBinCode,
      palletNo: move ? row.sourcePalletNo : row.palletNo,
    },
    itemId: move ? row.locnerMoveItemId : row.locnerFrozenItemId,
    original,
    completed,
    cancelled,
    remaining: drafting && move ? row.freeQty : remaining,
    quantity: remaining,
    targetWareBinId: move ? row.targetWareBinId : undefined,
    targetWareBinCode: move ? row.targetWareBinCode : undefined,
    targetPalletNo: move ? row.targetPalletNo : undefined,
    releaseReason: move ? undefined : row.unfrozenReason,
  };
}

export function invalidQuantity(row: WorkLine, partial: boolean) {
  const value = row.quantity ?? '';
  if (!value) return !partial;
  if (!/^\d{1,12}(?:\.\d{1,6})?$/u.test(value)) return true;
  const qty = scaled(value);
  if (!partial && qty === 0n) return true;
  return qty > scaled(row.remaining);
}
