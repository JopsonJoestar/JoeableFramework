<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type { ExtFieldConfigRow } from '#/api/basedata/ext-field-config/model';
import type { EditorMode } from '#/components/basedata/use-catalog-editor';
import type {
  DocumentRow,
  DocumentType,
} from '#/views/locout/shared/document/locout-document';

import { computed, markRaw, ref, watch } from 'vue';

import { VbenDescriptions, VbenDescriptionsItem } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { JoeDictTag } from '@joeable/ui';
import { Button, Empty, message, Tabs } from 'antdv-next';

import { locoutJobApi } from '#/api/locout/job';
import { getFields, locoutOrderApi } from '#/api/locout/order';
import { CountrySelect } from '#/components/basedata';
import PropertyForm from '#/components/basedata/sku-property-form.vue';
import { useCatalogEditor } from '#/components/basedata/use-catalog-editor';

import TaskGrid from '../../../job-task/components/locout-job-task-grid.vue';
import Attachments from '../../../job/components/locout-job-attachment-grid.vue';
import { byUnit, draft, payload } from '../locout-document-draft';
import {
  date,
  decimal,
  dictionary,
  label,
  partner,
  text,
  warehouse,
} from '../locout-document-fields';
import Items from './locout-document-item-grid.vue';

const props = defineProps<{
  mode: EditorMode;
  row?: DocumentRow;
  type: DocumentType;
  copy?: boolean;
}>();
const emit = defineEmits<{ closed: [saved: boolean]; refresh: [] }>();
const { hasPermission } = useSysRights();
const { model, readonly, canClose, submit, saving } = useCatalogEditor(
  props.mode,
  () => draft(props.type, props.row, props.copy),
);
const job = props.type === 'job';
const api = job ? locoutJobApi : locoutOrderApi;
const jobDetail = computed(() =>
  props.row && 'locoutJobId' in props.row ? props.row : undefined,
);
const assigned = job && !!model.value.locoutOrderId;
const fixed = props.mode !== 'create' || assigned;
const tab = ref('tasks');

const metrics = job
  ? (['taskQty', 'planQty', 'pickQty', 'reviewQty', 'loadQty'] as const)
  : (['orderQty', 'taskQty', 'availableQty', 'pickQty', 'loadQty'] as const);
const fields = ref<ExtFieldConfigRow[]>([]);
const busy = ref(false);
const failed = ref(false);
const attempt = ref(0);
const data = computed(
  () =>
    [model.value.warehouseId, model.value.entrusterId, attempt.value] as const,
);
watch(
  data,
  async ([warehouseId, entrusterId], _, cleanup) => {
    fields.value = [];
    failed.value = false;
    busy.value = false;
    if (
      !warehouseId ||
      !entrusterId ||
      !hasPermission('Ecwms:Locout:Order:Fields')
    )
      return;
    const request = new AbortController();
    cleanup(() => request.abort());
    busy.value = true;
    try {
      const result = await getFields(warehouseId, entrusterId, request.signal);
      if (!request.signal.aborted)
        fields.value = result.filter((c) =>
          readonly ? c.detailVisible : c.formVisible,
        );
    } catch {
      if (!request.signal.aborted) failed.value = true;
    } finally {
      if (!request.signal.aborted) busy.value = false;
    }
  },
  { immediate: true },
);
const headerFields = computed(() =>
  fields.value.filter((c) => c.extScope === 'OUTBOUND'),
);
const itemFields = computed(() =>
  fields.value.filter((c) => c.extScope === 'ITEM'),
);
const tabs = computed(() => {
  const keys = ['tasks'];
  if (job && readonly && hasPermission('Ecwms:Locout:JobTask:Page'))
    keys.push('items');

  keys.push('destination', 'transport', 'commerce', 'customs');
  if (headerFields.value.length > 0) keys.push('attributes');
  if (
    job &&
    readonly &&
    (hasPermission('Ecwms:Locout:Job:Attachment') ||
      hasPermission('Ecwms:Locout:Job:Attachments'))
  )
    keys.push('attachments');
  return keys.map((key) => ({
    key,
    label:
      key === 'tasks'
        ? `${label(job ? 'tasks' : 'items')} (${model.value.items.length})`
        : label(key),
  }));
});
function values(schema: VbenFormSchema[]): VbenFormSchema[] {
  return schema.map((field) => {
    if (!('fieldName' in field) || !field.fieldName) return field;
    const value = Reflect.get(model.value, field.fieldName) ?? undefined;
    return {
      ...field,
      defaultValue: value,
      componentProps: {
        ...field.componentProps,
        ...(readonly ? { disabled: true } : {}),
      },
    } as VbenFormSchema;
  });
}
const ownerLocked = computed(() => fixed || model.value.items.length > 0);
function common() {
  const id = model.value.warehouseId;
  return values([
    { ...warehouse(ownerLocked.value), rules: 'selectRequired' },
    {
      ...partner(
        'entrusterId',
        'ENTRUSTER',
        id,
        undefined,
        !id || ownerLocked.value,
      ),
      rules: 'selectRequired',
    },
    {
      ...dictionary('locoutType', 'LOCOUT_TYPE', assigned),
      rules: 'selectRequired',
    },
    text('customerOrderNo'),
    date('sendingTime', true),
    date('deliveringTime', true),
    {
      fieldName: 'bonded',
      component: 'Switch',
      label: label('bonded'),
      componentProps: { disabled: assigned },
    },
    text('remark', 500),
  ]);
}
function sync(values: Record<string, unknown>) {
  Object.assign(model.value, values);
}
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  schema: common(),
  handleValuesChange: sync,
});
watch([ownerLocked, () => model.value.warehouseId], () =>
  form.setState({ schema: common() }),
);
const [Destination, destination] = useVbenForm({
  layout: 'horizontal',
  schema: values([
    text('consigneeName', 255),
    text('consigneeContactName'),
    text('consigneeContactPhone', 50),
    {
      fieldName: 'consigneeCountryCode',
      component: markRaw(CountrySelect),
      modelPropName: 'value',
      label: label('consigneeCountryCode'),
    },
    text('postalCode', 20),
    text('consigneeRegionCode', 6),
    text('consigneeProvince'),
    text('consigneeCity'),
    text('consigneeDistrict'),
    text('consigneeAddress', 500),
  ]),
  handleValuesChange: sync,
});
const [Commerce, commerce] = useVbenForm({
  layout: 'horizontal',
  schema: values([
    text('platformCode', 50),
    text('platformName'),
    text('platformOrderNo'),
    text('expressCode', 30),
    text('expressNo'),
    text('expressSortingCode'),
  ]),
  handleValuesChange: sync,
});
const [Customs, customs] = useVbenForm({
  layout: 'horizontal',
  schema: values([text('customsInvtNo')]),
  handleValuesChange: sync,
});
function transportFields() {
  const { warehouseId, entrusterId } = model.value;
  const customer = (field: string, type: string) =>
    partner(
      field,
      type,
      warehouseId,
      entrusterId,
      !warehouseId || !entrusterId,
    );
  return values([
    customer('carrierId', 'CARRIER'),
    text('carrierContactName'),
    text('carrierContactPhone', 50),
    text('vehicleNo', 50),
    dictionary('vehicleType', 'VEHICLE_TYPE'),
    ...(job
      ? [
          decimal('palletQty'),
          dictionary('jobMode', 'JOB_MODE'),
          dictionary('handlingMode', 'HANDLING_MODE'),
          ...[
            'loadingTeamId',
            'forkliftTeamId',
            'craneProviderId',
            'tallyCompanyId',
          ].map((field) => customer(field, 'PROVIDER')),
        ]
      : [text('returnReason', 255)]),
  ]);
}
const [Transport, transport] = useVbenForm({
  layout: 'horizontal',
  schema: transportFields(),
  handleValuesChange: sync,
});
watch(
  () => model.value.entrusterId,
  () => {
    if (!fixed) model.value.locoutExtJson = {};
    transport.setState({ schema: transportFields() });
  },
);
watch(
  () => props.row,
  (row) => {
    if (readonly && row) model.value = draft(props.type, row);
  },
);
async function leave() {
  if (await canClose()) emit('closed', false);
}
async function save() {
  if (saving.value || readonly || busy.value || failed.value) return;
  const validation = await form.validate();
  if (!validation.valid) return;
  for (const [api, key] of [
    [transport, 'transport'],
    [destination, 'destination'],
    [commerce, 'commerce'],
    [customs, 'customs'],
  ] as const) {
    const section = await api.validate();
    if (!section.valid) {
      tab.value = key;
      return;
    }
  }
  if (model.value.items.length === 0) {
    tab.value = 'tasks';
    message.warning(label('emptyLines'));
    return;
  }
  const missing = headerFields.value.find(
    (c) =>
      c.required &&
      ['', null, undefined].includes(
        model.value.locoutExtJson[c.fieldName] as null | string | undefined,
      ),
  );
  if (missing) {
    tab.value = 'attributes';
    message.warning($t('ui.formRules.required', [missing.displayName]));
    return;
  }
  await submit(
    () => api.save(props.mode === 'edit', payload(props.type, model.value)),
    () => emit('closed', true),
  );
}
</script>
<template>
  <div class="@container flex h-full min-h-0 min-w-0 flex-col gap-3">
    <header
      class="card-box flex shrink-0 flex-wrap items-center justify-between gap-3 px-4 py-3"
    >
      <div class="flex min-w-0 items-center gap-3">
        <Button type="link" class="px-0" :disabled="saving" @click="leave">
          ← {{ $t('goods.back') }}
        </Button>
        <h2 class="truncate text-base font-semibold">
          {{ label(type) }} ·
          {{ (job ? model.locoutJobNo : model.locoutOrderNo) || label('new') }}
        </h2>
        <JoeDictTag
          v-if="row && mode !== 'create'"
          :dict-code="job ? 'LOCOUT_STATUS' : 'LOCOUT_ORDER_STATUS'"
          :code="row.locoutStatus"
        />
      </div>
      <div v-if="!readonly" class="flex flex-wrap gap-2">
        <Button :disabled="saving" @click="leave">
          {{ $t('goods.cancel') }}
        </Button>
        <Button
          type="primary"
          :loading="saving"
          :disabled="busy || failed"
          @click="save"
        >
          {{ $t('common.action.save') }}
        </Button>
      </div>
    </header>
    <div class="min-h-0 flex-1 space-y-3 overflow-y-auto" :inert="saving">
      <section class="card-box p-5">
        <h3 class="mb-4 text-sm font-semibold">
          {{ $t('common.field.basic') }}
          <span v-if="assigned" class="ml-4 text-muted-foreground">
            {{ label('locoutOrderNo') }} {{ model.locoutOrderNo }}
          </span>
        </h3>
        <VbenDescriptions
          v-if="readonly && row"
          :column="{ xs: 1, sm: 2, md: 2, lg: 3, xl: 4, xxl: 4 }"
        >
          <VbenDescriptionsItem :label="label('warehouseId')">
            {{ row.warehouseName }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="label('entrusterId')">
            {{ row.entrusterName }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="label('locoutType')">
            <JoeDictTag dict-code="LOCOUT_TYPE" :code="row.locoutType" />
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="label('bonded')">
            {{ label(row.bonded ? 'bonded' : 'general') }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="label('customerOrderNo')">
            {{ row.customerOrderNo || '—' }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="label('sendingTime')">
            {{ row.sendingTime || '—' }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="label('deliveringTime')">
            {{ row.deliveringTime || '—' }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="label('remark')">
            {{ row.remark || '—' }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem
            v-for="key in metrics"
            :key="key"
            :label="label(key)"
          >
            <strong class="text-primary">{{ byUnit(row.totals, key) }}</strong>
          </VbenDescriptionsItem>
        </VbenDescriptions>
        <Form v-else />
        <Button v-if="failed" type="link" @click="attempt++">
          {{ $t('common.message.retryHint') }}
        </Button>
      </section>
      <section class="card-box p-5 pt-1">
        <Tabs v-model:active-key="tab" :items="tabs" />
        <div
          v-if="
            tab === 'tasks' &&
            jobDetail &&
            readonly &&
            hasPermission('Ecwms:Locout:JobTask:Page')
          "
          class="h-[460px]"
        >
          <TaskGrid
            :job-id="jobDetail.locoutJobId"
            :warehouse-id="jobDetail.warehouseId"
            @changed="emit('refresh')"
          />
        </div>
        <Items
          v-else-if="tab === 'tasks' || tab === 'items'"
          v-model="model"
          :job="job"
          :assigned="assigned"
          :readonly="readonly"
          :fields="itemFields"
          :busy="busy || failed"
        />
        <div v-show="tab === 'transport'"><Transport /></div>
        <div v-show="tab === 'destination'"><Destination /></div>
        <div v-show="tab === 'commerce'"><Commerce /></div>
        <div v-show="tab === 'customs'"><Customs /></div>
        <template v-if="tab === 'attributes'">
          <PropertyForm
            v-if="headerFields.length"
            v-model="model.locoutExtJson"
            :fields="headerFields"
            :readonly="readonly"
          /><Empty v-else />
        </template>
        <Attachments
          v-if="jobDetail && tab === 'attachments'"
          :job="jobDetail"
          @refresh="emit('refresh')"
        />
      </section>
    </div>
  </div>
</template>
