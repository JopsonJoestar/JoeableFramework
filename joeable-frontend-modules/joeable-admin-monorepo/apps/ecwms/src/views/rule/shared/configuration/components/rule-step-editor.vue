<script setup lang="ts">
import type {
  Definition,
  Fields,
  Kind,
  Step,
} from '#/api/rule/shared/configuration/model';

import { computed, onMounted, ref, shallowReactive } from 'vue';

import { useVbenDrawer } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { message } from 'antdv-next';

import { stepOf } from '../rule-config';
import { field, numberField, parameter, title, toggle } from '../rule-forms';
const props = defineProps<{
  kind: Kind;
  catalog: Definition[];
  steps: Step[];
  index: number;
  zones: { value: string; label: string }[];
}>();
const emit = defineEmits<{ closed: []; saved: [step: Step] }>();
const original = props.steps[props.index];
const code = ref(original?.ruleCode);
const current = computed(() =>
  props.catalog.find((d) => d.ruleCode === code.value),
);
const others = props.steps.filter((_, i) => i !== props.index);
const [SelectForm, selectForm] = useVbenForm({
  layout: 'horizontal',
  wrapperClass: 'grid-cols-1',
  schema: [
    {
      ...field('ruleCode', code.value, true),
      component: 'Select',
      componentProps: {
        options: props.catalog.map((d) => ({
          label: title(`code${d.ruleCode}`),
          value: d.ruleCode,
          disabled: others.some((s) => s.ruleCode === d.ruleCode),
        })),
      },
    },
  ],
  handleValuesChange(v) {
    code.value = v.ruleCode;
  },
});
const initial: Fields = {
  ...original?.ruleParams,
  measureDimension: original?.measureDimension,
  missingExpiryPolicy: original?.missingExpiryPolicy,
};
const schemas = computed(() =>
  (current.value?.fields ?? []).map((f) =>
    parameter(f, original?.ruleCode === code.value ? initial : {}, props.zones),
  ),
);
const [Params, params] = useVbenForm(
  shallowReactive({
    layout: 'horizontal' as const,
    wrapperClass: 'grid-cols-1',
    get schema() {
      return schemas.value;
    },
  }),
);
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  wrapperClass: 'grid-cols-1',
  schema: [
    numberField(
      'ruleOrder',
      original?.ruleOrder ?? (props.steps.at(-1)?.ruleOrder ?? 0) + 10,
      1,
      true,
    ),
    toggle('enabled', original?.enabled ?? true),
    field('remark', original?.remark),
  ],
});
const [Drawer, drawer] = useVbenDrawer({
  title: title(original ? 'editStep' : 'addStep'),
  class: 'w-full sm:w-[540px]',
  contentClass: '@container p-5',
  onClosed: () => emit('closed'),
  async onConfirm() {
    const validations = await Promise.all([
      selectForm.validate(),
      params.validate(),
      form.validate(),
    ]);
    if (!current.value || validations.some((v) => !v.valid)) return;
    const inputs = await params.getValues<Fields>();
    const valid = Object.fromEntries(
      current.value.fields.map((f) => [f.key, inputs[f.key] ?? f.initial]),
    );
    const step = stepOf({
      ...valid,
      ...(await form.getValues<Fields>()),
      ruleCode: code.value,
    });
    if (
      others.some(
        (s) => s.ruleOrder === step.ruleOrder || s.ruleCode === step.ruleCode,
      )
    ) {
      message.warning(title('duplicate'));
      return;
    }
    if (
      step.enabled &&
      others.some(
        (s) => s.enabled && current.value?.excludes.includes(s.ruleCode),
      )
    ) {
      message.warning(title('conflict'));
      return;
    }
    emit('saved', step);
    await drawer.close();
  },
});
onMounted(() => drawer.open());
</script>
<template>
  <Drawer>
    <SelectForm /><Params :key="code" /><Form />
    <p
      v-if="current"
      class="rounded-md bg-muted px-3 py-2 text-sm text-muted-foreground"
    >
      {{
        title(
          kind === 'pick' && code === 'PRODUCTION'
            ? 'pickProduction'
            : `help${code}`,
        )
      }}
    </p>
  </Drawer>
</template>
