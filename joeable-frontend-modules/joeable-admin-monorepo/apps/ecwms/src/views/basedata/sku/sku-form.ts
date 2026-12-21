import type { ExtFieldConfigRow } from '#/api/basedata/ext-field-config/model';
import type {
  PackLevel,
  Properties,
  SkuDetail,
  SkuPack,
  SkuSave,
} from '#/api/basedata/sku/model';
export function skuDraft(row?: SkuDetail, initialClient?: string): SkuSave {
  return {
    skuId: row?.skuId,
    version: row?.version,
    skuName: row?.skuName ?? '',
    skuCode: row?.skuCode ?? '',
    gift: row?.gift ?? false,
    entrusterId: row?.entrusterId ?? initialClient,
    customerSkuCode: row?.customerSkuCode,
    helpCode: row?.helpCode,
    skuNameEn: row?.skuNameEn,
    skuSpec: row?.skuSpec,
    skuModel: row?.skuModel,
    countryCode: row?.countryCode,
    hsCode: row?.hsCode,
    brandName: row?.brandName,
    customsRecordNo: row?.customsRecordNo,
    packId: row?.packId,
    skuCostType: row?.skuCostType,
    qtyUnit: row?.qtyUnit,
    areaUnit: row?.areaUnit,
    volumeUnit: row?.volumeUnit,
    sizeUnit: row?.sizeUnit,
    weightUnit: row?.weightUnit,
    skuLength: row?.skuLength,
    skuWidth: row?.skuWidth,
    skuHeight: row?.skuHeight,
    convertedArea: row?.convertedArea,
    convertedVolume: row?.convertedVolume,
    convertedNetWeight: row?.convertedNetWeight,
    convertedGrossWeight: row?.convertedGrossWeight,
    maxStock: row?.maxStock,
    minStock: row?.minStock,
    expiryType: row?.expiryType,
    expiryDays: row?.expiryDays,
    expiryWarningDays: row?.expiryWarningDays,
    remark: row?.remark,
    skuExtJson: { ...row?.skuExtJson },
    packs: row?.packs.map((item) => ({ ...item })) ?? [],
    barcodes: row?.barcodes.map((item) => ({ ...item })) ?? [],
  };
}
export function payload(model: SkuSave, configs: ExtFieldConfigRow[]) {
  const attributes: Properties = {};
  for (const field of configs) {
    if (field.formVisible && Object.hasOwn(model.skuExtJson, field.fieldName)) {
      attributes[field.fieldName] = model.skuExtJson[field.fieldName] ?? null;
    }
  }
  return {
    ...model,
    skuExtJson: attributes,
    packs: model.packs.map((item) => ({
      skuPackId: item.skuPackId,
      packId: item.packId,
      enabled: item.enabled,
      palletDesc: item.palletDesc,
      remark: item.remark,
    })),
  };
}
export function packLevels(item?: SkuPack) {
  const levels: PackLevel[] = [];
  const pack = item?.pack;
  if (!pack) return levels;
  levels.push('MAIN');
  if (pack.innerUnit) levels.push('INNER');
  if (pack.outerUnit) levels.push('OUTER');
  if (pack.palletUnit) levels.push('PALLET');
  return levels;
}
function specified(value: unknown) {
  return value !== null && value !== undefined;
}
export function validateSku(model: SkuSave, configs: ExtFieldConfigRow[]) {
  if (!model.skuCode.trim() || !model.skuName.trim() || !model.entrusterId)
    return { tab: 'basic', error: 'required' };
  if (
    !model.qtyUnit ||
    ((specified(model.skuLength) ||
      specified(model.skuWidth) ||
      specified(model.skuHeight)) &&
      !model.sizeUnit) ||
    (specified(model.convertedArea) && !model.areaUnit) ||
    (specified(model.convertedVolume) && !model.volumeUnit) ||
    ((specified(model.convertedGrossWeight) ||
      specified(model.convertedNetWeight)) &&
      !model.weightUnit)
  )
    return { tab: 'measure', error: 'unitHelp' };
  if (
    specified(model.convertedGrossWeight) &&
    specified(model.convertedNetWeight) &&
    Number(model.convertedGrossWeight) < Number(model.convertedNetWeight)
  )
    return { tab: 'measure', error: 'weightHelp' };
  if (
    specified(model.minStock) &&
    specified(model.maxStock) &&
    Number(model.minStock) > Number(model.maxStock)
  )
    return { tab: 'stock', error: 'stockHelp' };
  if (
    model.expiryType &&
    (!model.expiryDays ||
      model.expiryDays < 1 ||
      (model.expiryWarningDays ?? 0) > model.expiryDays)
  )
    return { tab: 'stock', error: 'expiryHelp' };
  const seen = new Set<string>();
  for (const [index, item] of model.packs.entries()) {
    if (
      !item.packId ||
      seen.has(item.packId) ||
      !item.pack ||
      item.pack.mainUnit !== model.qtyUnit ||
      (item.enabled && !item.pack.enabled)
    )
      return { tab: 'packs', error: 'packInvalid', index };
    seen.add(item.packId);
  }
  if (
    !model.packId ||
    !model.packs.some((item) => item.enabled && item.packId === model.packId)
  )
    return { tab: 'packs', error: 'defaultHelp' };
  const codes = new Set<string>();
  for (const [index, item] of model.barcodes.entries()) {
    const pack = model.packs.find((p) => p.packId === item.packId);
    if (
      !item.barcode.trim() ||
      codes.has(item.barcode) ||
      !pack ||
      !packLevels(pack).includes(item.packLevel) ||
      (item.enabled && !pack.enabled)
    )
      return { tab: 'barcodes', error: 'barcodeInvalid', index };
    codes.add(item.barcode);
  }
  for (const field of configs) {
    const value = model.skuExtJson[field.fieldName];
    if (
      field.required &&
      field.formVisible &&
      (!specified(value) || (typeof value === 'string' && !value.trim()))
    )
      return { tab: 'attributes', error: 'required', name: field.displayName };
  }
  return undefined;
}
