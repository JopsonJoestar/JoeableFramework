import type {
  WareBinChanges,
  WareBinSave,
  WareBinSelection,
} from '#/api/basedata/ware-bin/model';

export const binLimit = 1000;
export const ranges = ['rows', 'columns', 'layers'] as const;
export interface BinRule {
  prefix: string;
  rows: [number, number];
  columns: [number, number];
  layers: [number, number];
  startPut: number;
  startPick: number;
  sameBarcode: boolean;
}

export function initialRule(): BinRule {
  return {
    prefix: '',
    rows: [1, 1],
    columns: [1, 1],
    layers: [1, 1],
    startPut: 1,
    startPick: 1,
    sameBarcode: true,
  };
}

export function rangeCount(rule: BinRule) {
  let count = 1;
  for (const key of ranges) {
    const [from, to] = rule[key];
    if (
      !Number.isInteger(from) ||
      !Number.isInteger(to) ||
      from < 1 ||
      from > to ||
      to > 99
    )
      return 0;
    count *= to - from + 1;
  }
  return count;
}

function validOrder(value: number | undefined) {
  return (
    value !== undefined &&
    value !== null &&
    Number.isInteger(value) &&
    value >= 0 &&
    value <= 2_147_483_647
  );
}

export function validateRule(rule: BinRule) {
  if (!/^[A-Za-z0-9]{0,42}$/.test(rule.prefix)) return 'prefixError';
  const total = rangeCount(rule);
  if (total === 0) return 'rangeError';
  if (total > binLimit) return 'limit';
  if (
    ![rule.startPut, rule.startPick].every(
      (value) => validOrder(value) && validOrder(value + total - 1),
    )
  )
    return 'orderError';
  return undefined;
}

export function generateBins(
  rule: BinRule,
  defaults: WareBinChanges & {
    warehouseId: string;
    wareZoneId: string;
    wareBinType: string;
  },
) {
  const reason = validateRule(rule);
  if (reason) throw new RangeError(reason);
  const result: WareBinSave[] = [];
  for (let row = rule.rows[0]; row <= rule.rows[1]; row++) {
    for (let column = rule.columns[0]; column <= rule.columns[1]; column++) {
      for (let layer = rule.layers[0]; layer <= rule.layers[1]; layer++) {
        const code =
          rule.prefix +
          [row, column, layer]
            .map((value) => String(value).padStart(2, '0'))
            .join('-');
        result.push({
          ...defaults,
          wareBinCode: code,
          wareBinName: code,
          wareBinBarcode: rule.sameBarcode ? code : undefined,
          wareBinRow: row,
          wareBinColumn: column,
          wareBinLayer: layer,
          putOrder: rule.startPut + result.length,
          pickOrder: rule.startPick + result.length,
        });
      }
    }
  }
  return result;
}

export function validatePreview(rows: WareBinSave[]) {
  const codes = new Set<string>();
  const barcodes = new Set<string>();
  if (rows.length === 0 || rows.length > binLimit)
    return { index: 0, reason: 'limit' };
  for (const [index, item] of rows.entries()) {
    const {
      wareBinCode: code,
      wareBinName: name,
      wareBinBarcode: barcode,
    } = item;
    if (
      !code.trim() ||
      code.length > 50 ||
      !name.trim() ||
      name.length > 100 ||
      (barcode && barcode.length > 100) ||
      !validOrder(item.pickOrder) ||
      !validOrder(item.putOrder)
    )
      return { index, reason: 'invalidPreview' };
    if (codes.has(code)) return { index, reason: 'duplicateCode' };
    if (barcode && barcodes.has(barcode))
      return { index, reason: 'duplicateBarcode' };
    codes.add(code);
    if (barcode) barcodes.add(barcode);
  }
  return undefined;
}

// 选中时固定版本，翻页及重查不刷新旧版本，以便服务端识别并发变更。
export function toggleSelection(
  selection: Map<string, WareBinSelection>,
  rows: WareBinSelection[],
  checked: boolean,
) {
  const pending = rows.filter((row) => !selection.has(row.wareBinId));
  if (checked && pending.length + selection.size > binLimit) return false;
  if (checked) {
    for (const { wareBinId, version } of pending)
      selection.set(wareBinId, { wareBinId, version });
  } else {
    for (const { wareBinId } of rows) selection.delete(wareBinId);
  }
  return true;
}

export function selectedChanges(values: WareBinChanges): WareBinChanges {
  return Object.fromEntries(
    Object.entries(values).filter(
      ([, value]) => value !== undefined && value !== null && value !== '',
    ),
  );
}

export function validateChanges(changes: WareBinChanges) {
  if (Object.keys(changes).length === 0) return 'noChanges';
  const count = [
    changes.wareBinLength,
    changes.wareBinWidth,
    changes.wareBinHeight,
    changes.sizeUnit,
  ].filter((value) => value !== undefined && value !== null).length;
  if (count !== 0 && count !== 4) return 'sizeError';
  return undefined;
}
