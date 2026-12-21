import type { PackSave } from '#/api/basedata/pack/model';

export const levels = ['inner', 'outer', 'pallet'] as const;
export function checkPack(pack: PackSave) {
  if (!pack.packName.trim() || !pack.mainUnit) return 'required';
  const units = new Map([[pack.mainUnit, 1]]);
  for (const level of levels) {
    const unit = pack[`${level}Unit`];
    const qty = pack[`${level}Qty`];
    if (!unit && (qty === null || qty === undefined)) continue;
    if (!unit || !(Number(qty) > 0)) return 'pair';
    if (units.has(unit) && units.get(unit) !== Number(qty)) return 'ratio';
    units.set(unit, Number(qty));
  }
  return undefined;
}
