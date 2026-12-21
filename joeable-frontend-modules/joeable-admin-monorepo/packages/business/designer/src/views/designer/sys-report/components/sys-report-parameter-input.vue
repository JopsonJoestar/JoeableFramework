<script setup lang="ts">
import type { RuntimeParameter } from '../../../../api/designer/sys-report/model';

import { computed } from 'vue';

import { $t } from '@joeable/core/locales';
import { Input, InputNumber, Select, Switch } from 'antdv-next';
const props = defineProps<{
  parameter: RuntimeParameter;
  value: unknown;
  id?: string;
}>();
const emit = defineEmits<{ change: [value: unknown] }>();
const options = computed(() =>
  (Array.isArray(props.parameter.control.options)
    ? props.parameter.control.options
    : []
  ).map((value) => ({ value: String(value), label: String(value) })),
);
const array = computed(() => props.parameter.dataType.endsWith('_ARRAY'));
</script>
<template>
  <Select
    v-if="array"
    :id="id"
    :aria-label="parameter.paramName"
    :value="Array.isArray(value) ? value.map(String) : []"
    :mode="options.length ? 'multiple' : 'tags'"
    :options="options"
    allow-clear
    :token-separators="[',', '，', '\n']"
    :placeholder="
      options.length
        ? $t('designer.chooseOneOrMore')
        : $t('designer.pressEnterAfterEachValue')
    "
    @change="(v) => emit('change', v)"
  />
  <InputNumber
    v-else-if="parameter.controlType === 'InputNumber'"
    :id="id"
    :aria-label="parameter.paramName"
    :value="value == null ? null : String(value)"
    string-mode
    @change="(v) => emit('change', v)"
  />
  <Switch
    v-else-if="parameter.controlType === 'Switch'"
    :id="id"
    :aria-label="parameter.paramName"
    :checked="value === true"
    @change="(v) => emit('change', v)"
  />
  <Select
    v-else-if="parameter.controlType === 'Select'"
    :id="id"
    :aria-label="parameter.paramName"
    :value="value == null ? undefined : String(value)"
    :options="options"
    allow-clear
    @change="(v) => emit('change', v ?? null)"
  />
  <Input
    v-else
    :id="id"
    :aria-label="parameter.paramName"
    :type="
      parameter.dataType === 'DATETIME'
        ? 'datetime-local'
        : parameter.dataType === 'DATE'
          ? 'date'
          : 'text'
    "
    :value="value == null ? '' : String(value)"
    @change="(event) => emit('change', event.target.value || null)"
  />
</template>
