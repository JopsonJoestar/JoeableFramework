<script setup lang="ts">
import type { JoeDictCode, JoeDictSelectProps } from '../../dict/types';

import { computed } from 'vue';

import Select from 'antdv-next/dist/select/index';

import { useJoeDict } from '../../hooks/use-joe-dict';

const props = defineProps<JoeDictSelectProps>();
const model = defineModel<JoeDictCode | JoeDictCode[]>();
const { items, loading } = useJoeDict(() => props.dictCode);

const options = computed(() => {
  const selected = Array.isArray(model.value) ? model.value : [model.value];
  return items.value.flatMap(({ code, enabled, label }) => {
    const available =
      enabled && (!props.allowedCodes || props.allowedCodes.includes(code));
    // 停用或超出当前范围的旧值仅供回显。
    if (!available && !selected.includes(code)) return [];
    return [
      {
        value: code,
        label,
        disabled: !available || props.disabledCodes?.includes(code),
      },
    ];
  });
});

function update(value: unknown) {
  if (props.multiple) {
    model.value = Array.isArray(value) ? value : [];
  } else {
    model.value =
      typeof value === 'string' || typeof value === 'number'
        ? value
        : undefined;
  }
}
</script>

<template>
  <Select
    class="w-full"
    :value="model"
    :mode="multiple ? 'multiple' : undefined"
    :options="options"
    :allow-clear="allowClear"
    :disabled="disabled || loading"
    :loading="loading"
    :aria-busy="loading"
    :placeholder="placeholder"
    @update:value="update"
  />
</template>
