import type {
  ContractRate,
  ContractRow,
  ContractWrite,
} from '#/api/cost/contract/model';
export function contractDraft(row?: ContractRow): ContractWrite {
  return {
    contractNo: row?.contractNo ?? '',
    contractName: row?.contractName ?? '',
    warehouseId: row?.warehouseId ?? '',
    currencyCode: row?.currencyCode ?? '',
    ieTag: row?.ieTag ?? 1,
    enabled: row?.enabled ?? true,
    effectiveStartTime: row?.effectiveStartTime ?? '',
    effectiveEndTime: row?.effectiveEndTime ?? undefined,
    entrusterId: row?.entrusterId ?? '',
    shipperId: row?.shipperId ?? undefined,
    costCustomerId: row?.costCustomerId ?? '',
    serviceRole: row?.serviceRole ?? undefined,
    rentStart: row?.rentStart ?? 'RECEIPT',
    rentMethod: row?.rentMethod ?? 'CLOSING',
    settlementDay: row?.settlementDay ?? 1,
    freeDays: row?.freeDays ?? 0,
    remark: row?.remark ?? undefined,
    rates: row?.rates?.map((rate) => ({ ...rate })) ?? [],
  };
}
export function contractPayload(model: ContractWrite): ContractWrite {
  return {
    ...model,
    serviceRole: model.ieTag === -1 ? model.serviceRole : undefined,
    shipperId: model.shipperId || undefined,
    effectiveEndTime: model.effectiveEndTime || undefined,
    rates: model.rates.map(
      ({
        costRateId,
        ratePriority,
        jobMode,
        bonded,
        skuCostType,
        enabled,
        remark,
      }): ContractRate => ({
        costRateId,
        ratePriority,
        jobMode,
        bonded,
        skuCostType: skuCostType || undefined,
        enabled,
        remark,
      }),
    ),
  };
}
