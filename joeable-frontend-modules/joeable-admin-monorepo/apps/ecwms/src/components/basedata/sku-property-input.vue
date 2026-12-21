<script setup lang="ts">
import type { ExtFieldConfigRow } from '#/api/basedata/ext-field-config/model';

import { computed } from 'vue';

import {
  DatePicker,
  Input,
  InputNumber,
  RadioGroup,
  Select,
  Switch,
  TextArea,
} from 'antdv-next';

import { propertyLabel } from './sku-properties';

const props = defineProps<{ field: ExtFieldConfigRow; readonly: boolean }>();
const value = defineModel<boolean | null | number | string>();
const options = computed(() =>
  props.field.options?.map((o) => ({ value: o.code, label: o.label })),
);
const text = computed(() =>
  typeof value.value === 'string' ? value.value : undefined,
);
function change(input: unknown) {
  value.value =
    typeof input === 'string' ||
    typeof input === 'boolean' ||
    typeof input === 'number'
      ? input
      : null;
}
</script>
<template>
  <div
    v-if="readonly"
    class="min-h-8 break-words rounded-md bg-muted px-3 py-1.5"
  >
    {{ propertyLabel(field, value) }}
  </div>
  <Select
    v-else-if="field.controlType === 'SELECT'"
    :value="text"
    allow-clear
    class="w-full"
    :options="options"
    @update:value="change"
  />
  <RadioGroup
    v-else-if="field.controlType === 'RADIO'"
    :value="text"
    :options="options"
    @update:value="change"
  />
  <Switch
    v-else-if="field.controlType === 'SWITCH'"
    :checked="value === true"
    @update:checked="change"
  />
  <InputNumber
    v-else-if="field.controlType === 'NUMBER'"
    :value="typeof value === 'number' ? value : undefined"
    class="w-full"
    :precision="field.dataType === 'INTEGER' ? 0 : undefined"
    @update:value="change"
  />
  <DatePicker
    v-else-if="field.controlType === 'DATE' || field.controlType === 'DATETIME'"
    class="w-full"
    :value="text"
    :value-format="
      field.controlType === 'DATE' ? 'YYYY-MM-DD' : 'YYYY-MM-DD HH:mm:ss'
    "
    :show-time="field.controlType === 'DATETIME'"
    @update:value="change"
  />
  <TextArea
    v-else-if="field.controlType === 'TEXTAREA'"
    :value="text"
    @update:value="change"
  />
  <Input v-else :value="text" allow-clear @update:value="change" />
</template>
