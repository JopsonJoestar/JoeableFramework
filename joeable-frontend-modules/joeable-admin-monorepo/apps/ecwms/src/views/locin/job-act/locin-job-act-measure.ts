import type {
  Measures,
  ReceiptLine,
  TaskScan,
} from '#/api/locin/job-act/model';
import type { Quality } from '#/api/locin/shared/operation/model';
import type { Amount } from '#/api/shared/amount';

import { decimal, scale, scaled } from '#/utils/decimal';

export interface ReceiptDraft extends TaskScan {
  normal: string;
  defective: string;
  normalPiece?: string;
  defectivePiece?: string;
  measured: Measures;
  quality: Quality;
}

function divide(value: bigint, by: bigint) {
  return (value + by / 2n) / by;
}

function ratio(scan: TaskScan) {
  const count = scaled(scan.taskPiece);
  const qty = scaled(scan.taskQty);
  if (count > 0n && qty > 0n) return { count, qty };
  const perPiece = scaled(scan.pieceQuantity);
  if (perPiece > 0n) return { count: scale, qty: perPiece };
  return undefined;
}

export function pieceFor(
  scan: TaskScan,
  qty: Amount,
  before = scaled(scan.actQty),
) {
  const rate = ratio(scan);
  if (rate)
    return decimal(
      divide((before + scaled(qty)) * rate.count, rate.qty) -
        divide(before * rate.count, rate.qty),
    );
  return undefined;
}

export function qtyFor(scan: TaskScan, piece: Amount) {
  const rate = ratio(scan);
  if (rate) {
    const precision = 10n ** BigInt(6 - scan.decimalPlaces);
    return decimal(
      divide(scaled(piece) * rate.qty, rate.count * precision) * precision,
    );
  }
  return undefined;
}

export function fromScan(task: TaskScan): ReceiptDraft {
  return {
    ...task,
    quantity: String(task.quantity),
    quality: 'NORMAL',
    normal: String(task.quantity),
    defective: '0',
    measured: {},
  };
}

/** 只有相同的货主、任务、原托盘、批次及品质才能连续累计。 */
export function addScans(previous: ReceiptDraft[], rows: TaskScan[]) {
  const result = [...previous];
  for (const row of rows) {
    const found = result.findIndex(
      (s) =>
        s.locinJobTaskItemId === row.locinJobTaskItemId &&
        s.batchNo === row.batchNo &&
        s.palletNo === row.palletNo &&
        s.productionDate === row.productionDate &&
        s.expiryDate === row.expiryDate &&
        s.countryCode === row.countryCode &&
        Object.keys(s.measured).length === 0,
    );
    const old = result[found];
    if (!old) {
      result.push(fromScan(row));
      continue;
    }
    const next = {
      ...old,
      quantity: decimal(scaled(old.quantity) + scaled(row.quantity)),
    };
    const key = old.quality === 'NORMAL' ? 'normal' : 'defective';
    next[key] = decimal(scaled(old[key]) + scaled(row.quantity));
    result[found] = next;
  }
  return result;
}

export function total(row: ReceiptDraft) {
  return scaled(row.normal) + scaled(row.defective);
}

const measures = ['grossWeight', 'netWeight', 'volume', 'area'] as const;

export function receiptLines(rows: ReceiptDraft[]) {
  const result: ReceiptLine[] = [];
  const byTask = new Map<string, bigint>();
  for (const row of rows) {
    const {
      locinJobTaskItemId,
      productionDate,
      expiryDate,
      batchNo,
      palletNo,
      countryCode,
    } = row;
    const combined = total(row);
    let before = byTask.get(locinJobTaskItemId) ?? scaled(row.actQty);
    for (const qcStatus of ['NORMAL', 'DEFECTIVE'] as const) {
      const normal = qcStatus === 'NORMAL';
      const qty = normal ? row.normal : row.defective;
      if (scaled(qty) === 0n) continue;
      const piece =
        pieceFor(row, qty, before) ??
        (normal ? row.normalPiece : row.defectivePiece);
      const line: ReceiptLine = {
        locinJobTaskItemId,
        qty,
        piece,
        qcStatus,
        palletNo: palletNo || undefined,
        batchNo: batchNo || undefined,
        productionDate: productionDate || undefined,
        expiryDate: expiryDate || undefined,
        countryCode: countryCode || undefined,
      };
      for (const key of measures) {
        if (
          row.measured[key] === undefined ||
          row.measured[key] === null ||
          row.measured[key] === ''
        )
          continue;
        const measured = scaled(row.measured[key]);
        const good = divide(measured * scaled(row.normal), combined);
        line[key] = decimal(normal ? good : measured - good);
      }
      before += scaled(qty);
      result.push(line);
    }
    byTask.set(locinJobTaskItemId, before);
  }
  return result;
}

export function estimate(task: TaskScan, qty: bigint, measure?: Amount) {
  if (measure === undefined || measure === null || !scaled(task.taskQty))
    return undefined;
  return decimal(divide(qty * scaled(measure), scaled(task.taskQty)));
}
