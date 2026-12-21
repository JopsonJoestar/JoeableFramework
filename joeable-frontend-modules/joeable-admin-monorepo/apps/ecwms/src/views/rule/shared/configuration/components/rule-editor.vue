<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type {
  Definition,
  Kind,
  RuleConfig,
  RuleRow,
} from '#/api/rule/shared/configuration/model';

import { nextTick, onMounted, ref, shallowRef } from 'vue';
import { onBeforeRouteLeave } from 'vue-router';

import { confirm } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { $t } from '@joeable/core/locales';
import { Button, message, Tag } from 'antdv-next';

import { ruleApis } from '#/views/rule/shared/configuration/rule-apis';

import { configOf, dailyTime, schedule } from '../rule-config';
import { field, numberField, scopeFields, title } from '../rule-forms';
import StepGrid from './rule-step-grid.vue';
import TrialDrawer from './rule-trial-drawer.vue';
const props = defineProps<{
  kind: Kind;
  data: Partial<RuleConfig>;
  original?: RuleRow;
  catalog: Definition[];
  simulate: boolean;
}>();
const emit = defineEmits<{ closed: []; saved: [id: string] }>();
const { data, kind, original } = props;
const api = ruleApis[kind];
const steps = shallowRef(data.items ?? []);
const warehouse = ref(data.warehouseId);
const trial = shallowRef<RuleConfig>();
const triggers = ref<string[]>([]);
const saving = ref(false);
const schema: VbenFormSchema[] = [
  field('ruleName', data.ruleName, true),
  ...scopeFields(kind, data, !!original),
  numberField('rulePriority', data.rulePriority, 0, true),
];
if (kind === 'wave') {
  const daily = dailyTime(data.cronExpression);
  schema.push(
    numberField('maxOrderCount', data.maxOrderCount, 1),
    {
      ...field('hours', daily.hours),
      component: 'Select',
      componentProps: {
        mode: 'multiple',
        class: 'w-full',
        allowClear: true,
        options: Array.from({ length: 24 }, (_, value) => ({
          value,
          label: String(value).padStart(2, '0'),
        })),
      },
    },
    {
      ...field('minute', daily.minute),
      component: 'InputNumber',
      componentProps: { min: 0, max: 59, precision: 0, class: 'w-full' },
    },
    {
      ...field('cronExpression', data.cronExpression),
      componentProps: {
        placeholder: title('manual'),
        allowClear: true,
        maxlength: 100,
      },
    },
  );
}
schema.push(field('remark', data.remark));
let initial = '';
let client = data.entrusterId;
let ready = false;
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  schema,
  handleValuesChange(v, fields) {
    if (!ready) return;
    if (fields.includes('warehouseId') && warehouse.value !== v.warehouseId) {
      warehouse.value = v.warehouseId;
      void form.setFieldValue('entrusterId', undefined);
      if (steps.value.some((s) => s.ruleCode === 'ZONE')) {
        steps.value = steps.value.map((s) =>
          s.ruleCode === 'ZONE'
            ? { ...s, ruleParams: { ...s.ruleParams, wareZoneIds: [] } }
            : s,
        );
        message.warning(title('scopeChange'));
      }
    }
    if (
      fields.includes('entrusterId') &&
      kind !== 'wave' &&
      client !== v.entrusterId
    ) {
      client = v.entrusterId;
      void form.setFieldValue('skuId', undefined);
    }
    if (fields.includes('hours') || fields.includes('minute'))
      void form.setFieldValue(
        'cronExpression',
        schedule(v.hours ?? [], v.minute ?? 0),
      );
    triggers.value = [];
  },
});
async function config() {
  return configOf(await form.getValues<RuleConfig>(), steps.value, kind);
}
onMounted(async () => {
  await nextTick();
  if (data.entrusterId)
    await form.setFieldValue('entrusterId', data.entrusterId, false);
  if (data.skuId) await form.setFieldValue('skuId', data.skuId, false);
  initial = JSON.stringify(await config());
  ready = true;
});
async function canLeave() {
  if (saving.value) return false;
  if (!ready || initial === JSON.stringify(await config())) return true;
  try {
    await confirm({
      title: $t('common.message.discardTitle'),
      content: $t('common.message.discardContent'),
      confirmText: $t('common.action.discardChanges'),
      cancelText: $t('common.action.continueEditing'),
      icon: 'warning',
    });
    return true;
  } catch {
    return false;
  }
}
onBeforeRouteLeave(canLeave);
async function cancel() {
  if (await canLeave()) emit('closed');
}
async function submit(mode: 'preview' | 'save' | 'trial') {
  if (saving.value) return;
  const validation = await form.validate();
  if (!validation.valid) return;
  const request = await config();
  if (mode !== 'save' && !request.items.some((i) => i.enabled)) {
    message.warning(title('beforePreview'));
    return;
  }
  if (mode === 'trial') {
    trial.value = request;
    return;
  }
  saving.value = true;
  try {
    if (mode === 'preview') {
      const preview = await api.simulate({
        warehouseId: request.warehouseId,
        draft: request,
        orders: [],
      });
      triggers.value = preview.triggers;
      if (triggers.value.length === 0) message.info(title('manual'));
      return;
    }
    const id = original
      ? await api.update(original, request)
      : await api.create(request);
    message.success($t('common.message.saved'));
    emit('saved', id);
  } finally {
    saving.value = false;
  }
}
</script>
<template>
  <section
    class="@container min-h-0 min-w-0 flex-1 overflow-auto rounded-lg border bg-card px-4 pb-4"
  >
    <div
      class="sticky top-0 z-10 mb-4 flex flex-wrap items-center gap-2 border-b bg-card py-3"
    >
      <h2 class="me-auto text-base font-semibold">
        {{ title(original ? 'edit' : 'add') }} · {{ title(kind) }}
      </h2>
      <Button :disabled="saving" @click="cancel">
        {{ $t('goods.cancel') }}
      </Button>
      <Button v-if="simulate" :disabled="saving" @click="submit('trial')">
        {{ title('trial') }}
      </Button>
      <Button type="primary" :loading="saving" @click="submit('save')">
        {{ $t('common.action.save') }}
      </Button>
    </div>
    <p class="mb-4 text-sm text-muted-foreground">
      {{ title(original ? 'priorityHint' : 'draft') }}
    </p>
    <Form />
    <div
      v-if="kind === 'wave'"
      class="mb-4 flex flex-wrap items-center gap-2 text-xs text-muted-foreground"
    >
      {{ title('timeHint') }}
      <Button v-if="simulate" type="link" @click="submit('preview')">
        {{ title('preview') }}
      </Button>
      <Tag v-for="time in triggers" :key="time">{{ time }}</Tag>
    </div>
    <h3 class="mb-1 font-semibold">
      {{ title('steps') }} ({{ steps.length }})
    </h3>
    <StepGrid
      :kind="kind"
      :steps="steps"
      :warehouse-id="warehouse"
      :catalog="catalog"
      editable
      @change="steps = $event"
    />
    <TrialDrawer
      v-if="trial"
      :kind="kind"
      :draft="trial"
      @closed="trial = undefined"
    />
  </section>
</template>
