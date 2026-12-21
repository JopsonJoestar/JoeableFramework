import type {
  Fields,
  Kind,
  RuleConfig,
  Step,
} from '#/api/rule/shared/configuration/model';
export const resource = { pick: 'PickRule', put: 'PutRule', wave: 'WaveRule' };
export const samples = {
  pick: 'stocks',
  put: 'occupancies',
  wave: 'orders',
} as const;

export function reorder(items: Step[], from: number, to: number) {
  if (
    to < 0 ||
    from < 0 ||
    from >= items.length ||
    to >= items.length ||
    from === to
  )
    return items;
  const result = [...items];
  const [moved] = result.splice(from, 1);
  if (!moved) return items;
  result.splice(to, 0, moved);
  return result.map((s, i) => ({
    ...s,
    ruleOrder: items[i]?.ruleOrder ?? s.ruleOrder,
  }));
}

export function dailyTime(expression?: string) {
  const match =
    /^0 ([0-9]|[1-5][0-9]) ((?:[0-9]|1[0-9]|2[0-3])(?:,(?:[0-9]|1[0-9]|2[0-3]))*) \* \* \*$/.exec(
      expression ?? '',
    );
  return {
    hours: match?.[2]?.split(',').map(Number) ?? [],
    minute: Number(match?.[1] ?? 0),
  };
}

export function schedule(hours: number[], minute: number) {
  return hours.length > 0
    ? `0 ${minute} ${hours.toSorted((a, b) => a - b).join(',')} * * *`
    : undefined;
}

export function configOf(
  values: RuleConfig,
  items: Step[],
  kind: Kind,
): RuleConfig {
  return {
    warehouseId: values.warehouseId,
    ruleName: values.ruleName,
    rulePriority: values.rulePriority,
    entrusterId: values.entrusterId || undefined,
    remark: values.remark || undefined,
    items,
    ...(kind === 'wave'
      ? {
          carrierId: values.carrierId || undefined,
          maxOrderCount: values.maxOrderCount ?? undefined,
          cronExpression: values.cronExpression || undefined,
        }
      : { skuId: values.skuId || undefined }),
  };
}
export function stepOf(values: Fields): Step {
  const {
    ruleCode,
    enabled,
    remark,
    measureDimension,
    missingExpiryPolicy,
    ruleOrder,
    ...ruleParams
  } = values;
  return {
    ruleCode: String(ruleCode),
    enabled: Boolean(enabled),
    ruleOrder: Number(ruleOrder),
    ruleParams,
    remark: remark ? String(remark) : undefined,
    measureDimension: measureDimension ? String(measureDimension) : undefined,
    missingExpiryPolicy: missingExpiryPolicy
      ? String(missingExpiryPolicy)
      : undefined,
  };
}
