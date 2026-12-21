import type { RateRow, RateWrite } from '#/api/cost/rate/model';

export function rateDraft(row?: RateRow): RateWrite {
  return {
    rateNo: row?.rateNo ?? '',
    rateName: row?.rateName ?? '',
    warehouseId: row?.warehouseId ?? '',
    currencyCode: row?.currencyCode ?? '',
    ieTag: row?.ieTag ?? 1,
    effectiveStartTime: row?.effectiveStartTime ?? '',
    effectiveEndTime: row?.effectiveEndTime ?? undefined,
    enabled: row?.enabled ?? true,
    remark: row?.remark ?? undefined,
    costRateCode: row?.costRateCode ?? '',
    costMode: row?.costMode ?? undefined,
    costBasis: row?.costBasis ?? 'QUANTITY',
    costUnit: row?.costUnit ?? undefined,
    chargeScope: row?.chargeScope ?? 'EVENT',
    formulaCode: row?.formulaCode ?? 'STANDARD',
    minimumAmount: row?.minimumAmount ?? undefined,
    minimumCycle: row?.minimumCycle ?? undefined,
    price: row?.price ?? undefined,
    skuCostType: row?.skuCostType ?? undefined,
    bonded: row?.bonded ?? undefined,
    jobMode: row?.jobMode ?? undefined,
    ranges: row?.ranges?.map((range) => ({ ...range })) ?? [],
    businessNodes: [...(row?.businessNodes ?? [])],
  };
}
export function tiered(formula: string) {
  return formula === 'TIER' || formula === 'PROGRESSIVE';
}
export function unitRequired(basis: string) {
  return ['GROSS', 'NET', 'PIECE', 'QUANTITY', 'VOLUME'].includes(basis);
}
export function ratePayload(model: RateWrite): RateWrite {
  const tier = tiered(model.formulaCode);
  let minimumCycle: string | undefined;
  if (model.businessNodes.includes('STORAGE'))
    minimumCycle = model.chargeScope === 'PERIOD' ? 'PERIOD' : 'DAILY';
  return {
    ...model,
    minimumCycle,
    costUnit: unitRequired(model.costBasis) ? model.costUnit : undefined,
    price: tier ? undefined : model.price,
    ranges: tier ? model.ranges : [],
    skuCostType: model.skuCostType || undefined,
    effectiveEndTime: model.effectiveEndTime || undefined,
  };
}
