<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type { ExtFieldConfigRow } from '#/api/basedata/ext-field-config/model';
import type { Properties } from '#/api/basedata/sku/model';

import { markRaw } from 'vue';

import { useVbenForm } from '@joeable/core/adapter/form';

import PropertyInput from './sku-property-input.vue';

const props = defineProps<{ fields: ExtFieldConfigRow[]; readonly: boolean }>();
const model = defineModel<Properties>({ required: true });
const schema: VbenFormSchema[] = props.fields.map((field) => ({
  component: markRaw(PropertyInput),
  fieldName: `attribute_${field.extFieldConfigId}`,
  label: field.displayName,
  modelPropName: 'modelValue',
  componentProps: { field, readonly: props.readonly },
  defaultValue: model.value[field.fieldName] ?? undefined,
  required: field.required,
}));
const [Form] = useVbenForm({
  schema,
  handleValuesChange(values, changed) {
    for (const field of props.fields) {
      const key = `attribute_${field.extFieldConfigId}`;
      if (changed.includes(key))
        model.value[field.fieldName] = values[key] ?? null;
    }
  },
});
</script>
<template>
  <Form />
</template>
