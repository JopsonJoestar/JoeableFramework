<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type {
  WareBinCapacity,
  WareBinChanges,
} from '#/api/basedata/ware-bin/model';

import { markRaw, shallowRef, watch } from 'vue';

import { useVbenForm } from '@joeable/core/adapter/form';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { Button } from 'antdv-next';

import { getWareBinCapacity } from '#/api/basedata/ware-bin';
import { UnitSelect } from '#/components/basedata';

const props = defineProps<{ disabled?: boolean }>();
const draft = defineModel<WareBinChanges>({ required: true });
const dimensions = ['wareBinLength', 'wareBinWidth', 'wareBinHeight'] as const;
const measures = [
  ['maxQty', 'qtyUnit', 'Q'],
  ['maxWeight', 'weightUnit', 'W'],
  ['maxArea', 'areaUnit', 'A'],
  ['maxVolume', 'volumeUnit', 'V'],
] as const;
const { hasPermission } = useSysRights();
const theory = shallowRef<WareBinCapacity>();
function numericField(key: keyof WareBinChanges): VbenFormSchema {
  return {
    fieldName: key,
    component: 'InputNumber',
    label: $t(`warehouse.${key}`),
    defaultValue: draft.value[key] ?? undefined,
    componentProps: {
      class: 'w-full',
      min: 0,
      precision: 6,
      disabled: props.disabled,
    },
  };
}
function unitField(
  key: keyof WareBinChanges,
  unitType: string,
): VbenFormSchema {
  return {
    fieldName: key,
    component: markRaw(UnitSelect),
    modelPropName: 'value',
    label: $t(`warehouse.${key}`),
    defaultValue: draft.value[key] ?? undefined,
    componentProps: { unitType, allowClear: true, disabled: props.disabled },
  };
}
const schema: VbenFormSchema[] = [
  ...dimensions.map((key) => numericField(key)),
  unitField('sizeUnit', 'L'),
];
if (!props.disabled) {
  schema.push({
    fieldName: 'theory',
    label: $t('warehouse.theory'),
    component: 'Input',
    formItemClass: 'col-span-full',
  });
}
for (const [value, unit, type] of measures) {
  schema.push(numericField(value), unitField(unit, type));
}
schema.push(numericField('maxPalletQty'));
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  wrapperClass: 'grid-cols-1 @[610px]:grid-cols-2',
  commonConfig: { labelWidth: 112 },
  schema,
  handleValuesChange(values, fields) {
    for (const key of fields) Reflect.set(draft.value, key, values[key]);
  },
});

watch(
  () => ({
    wareBinLength: draft.value.wareBinLength,
    wareBinWidth: draft.value.wareBinWidth,
    wareBinHeight: draft.value.wareBinHeight,
    sizeUnit: draft.value.sizeUnit,
    areaUnit: draft.value.areaUnit,
    volumeUnit: draft.value.volumeUnit,
  }),
  (params, _previous, onCleanup) => {
    theory.value = undefined;
    if (
      props.disabled ||
      !hasPermission('Ecwms:BaseData:WareBin:Capacity') ||
      !params.sizeUnit ||
      params.wareBinWidth === undefined ||
      params.wareBinWidth === null ||
      params.wareBinLength === undefined ||
      params.wareBinLength === null
    )
      return;
    const abort = new AbortController();
    const timer = window.setTimeout(async () => {
      try {
        const result = await getWareBinCapacity(params, abort.signal);
        if (!abort.signal.aborted) theory.value = result;
      } catch {
        if (!abort.signal.aborted) theory.value = {};
      }
    }, 250);
    onCleanup(() => {
      window.clearTimeout(timer);
      abort.abort();
    });
  },
  { immediate: true },
);
// 带入后只同步当前草稿，避免延迟写入覆盖用户刚修改的实际容量。
watch(
  () => ({
    maxArea: draft.value.maxArea,
    areaUnit: draft.value.areaUnit,
    maxVolume: draft.value.maxVolume,
    volumeUnit: draft.value.volumeUnit,
  }),
  (values) => {
    if (
      form.isMounted &&
      Object.entries(values).some(
        ([key, value]) => form.form.values[key] !== value,
      )
    ) {
      void form.setValues(values);
    }
  },
);
function apply(target: 'area' | 'volume') {
  const current = theory.value;
  if (
    target === 'area' &&
    current?.area !== undefined &&
    current?.area !== null
  ) {
    draft.value.maxArea = Number(current.area);
    draft.value.areaUnit = current.areaUnit;
  } else if (
    target === 'volume' &&
    current?.volume !== undefined &&
    current?.volume !== null
  ) {
    draft.value.maxVolume = Number(current.volume);
    draft.value.volumeUnit = current.volumeUnit;
  }
}
</script>
<template>
  <section class="border-t pt-4">
    <h3 class="mb-4 font-semibold">{{ $t('warehouse.dimensions') }}</h3>
    <Form>
      <template #theory>
        <div
          v-if="theory"
          class="flex min-w-0 flex-wrap items-center gap-x-4 gap-y-2 text-sm"
        >
          <span
            v-if="theory.area !== undefined && theory.area !== null"
            class="tabular-nums"
          >
            {{ Number(theory.area) }} {{ theory.areaLabel || theory.areaUnit }}
            <Button size="small" type="link" @click="apply('area')">
              {{ $t('warehouse.applyArea') }}
            </Button>
          </span>
          <span
            v-if="theory.volume !== undefined && theory.volume !== null"
            class="tabular-nums"
          >
            {{ Number(theory.volume) }}
            {{ theory.volumeLabel || theory.volumeUnit }}
            <Button size="small" type="link" @click="apply('volume')">
              {{ $t('warehouse.applyVolume') }}
            </Button>
          </span>
          <span
            v-if="
              theory.area === undefined ||
              theory.area === null ||
              (draft.wareBinHeight !== undefined &&
                draft.wareBinHeight !== null &&
                (theory.volume === undefined || theory.volume === null))
            "
            class="text-muted-foreground"
          >
            {{ $t('warehouse.missingUnits') }}
          </span>
        </div>
        <span v-else class="text-muted-foreground">—</span>
      </template>
    </Form>
  </section>
</template>
