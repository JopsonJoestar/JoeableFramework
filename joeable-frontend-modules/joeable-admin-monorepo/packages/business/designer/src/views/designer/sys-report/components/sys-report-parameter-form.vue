<script setup lang="ts">
import type { RuntimeParameter } from '../../../../api/designer/sys-report/model';

import { computed, nextTick, onMounted, useId, watch } from 'vue';

import { useVbenForm, z } from '@joeable/core/adapter/form';
import { $t } from '@joeable/core/locales';

import { validateParameters } from '../engine/parameters';
import ParameterInput from './sys-report-parameter-input.vue';
const props = defineProps<{
  definitions: RuntimeParameter[];
  values: Record<string, unknown>;
}>();
const emit = defineEmits<{ change: [code: string, value: unknown] }>();
const id = useId();
const visible = computed(() => props.definitions.filter((p) => p.queryVisible));
const schema = computed(() =>
  visible.value.map((parameter, index) => ({
    fieldName: `parameter${index}`,
    defaultValue: props.values[parameter.paramCode],
    label: parameter.paramName,
    component: 'Input' as const,
    rules: z.unknown().superRefine((value, context) => {
      try {
        validateParameters([parameter], { [parameter.paramCode]: value });
      } catch (error) {
        context.addIssue({
          code: 'custom',
          message:
            error instanceof Error
              ? error.message
              : $t('designer.invalidQueryParameters'),
        });
      }
    }),
  })),
);
const [Form, formApi] = useVbenForm({
  showDefaultActions: false,
  submitOnEnter: false,
  wrapperClass: 'report-parameter-fields',
  commonConfig: { componentProps: { class: 'w-full' }, labelWidth: 110 },
  schema: schema.value,
});
watch(schema, (value) => formApi.setState({ schema: value }));
function syncValues() {
  return formApi.setValues(
    Object.fromEntries(
      visible.value.map((parameter, index) => [
        `parameter${index}`,
        props.values[parameter.paramCode],
      ]),
    ),
  );
}
watch(
  () => [props.definitions, props.values],
  async () => {
    await nextTick();
    await syncValues();
  },
  { deep: true },
);
onMounted(syncValues);
defineExpose({
  async focusParameter(index: number) {
    await nextTick();
    if (index >= 0)
      document
        .querySelector<HTMLElement>(`#${CSS.escape(`${id}-${index}`)}`)
        ?.focus();
  },
  async validate() {
    await nextTick();
    await syncValues();
    return formApi.validate();
  },
});
</script>
<template>
  <Form
    :key="visible.map((param) => param.paramCode).join(',')"
    class="parameter-form"
  >
    <template
      v-for="(param, index) in visible"
      :key="param.paramCode"
      #[`parameter${index}`]="{ componentField }"
    >
      <ParameterInput
        :id="`${id}-${index}`"
        :parameter="param"
        :value="values[param.paramCode]"
        :class="param.controlType === 'Switch' ? 'w-fit' : 'w-full'"
        @change="
          (value) => {
            componentField.onChange(value);
            emit('change', param.paramCode, value);
          }
        "
      />
      <slot name="actions" :parameter="param"></slot>
    </template>
  </Form>
</template>
<style scoped>
.parameter-form :deep(.report-parameter-fields) {
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 360px), 1fr));
  gap: 8px 16px;
}
.parameter-form :deep([data-slot='form-label']) {
  white-space: normal;
  overflow-wrap: anywhere;
}
.parameter-form :deep(.ant-switch) {
  width: fit-content;
  flex-shrink: 0;
}
</style>
