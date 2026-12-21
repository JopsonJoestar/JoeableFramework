<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type { ExtFieldConfigRow } from '#/api/basedata/ext-field-config/model';
import type { EditorMode } from '#/components/basedata/use-catalog-editor';
import type {
  DocumentRow,
  DocumentType,
} from '#/views/locin/shared/document/locin-document';

import { computed, ref, watch } from 'vue';

import { VbenDescriptions, VbenDescriptionsItem } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { JoeDictTag } from '@joeable/ui';
import { Button, Empty, message, Tabs } from 'antdv-next';

import { locinJobApi } from '#/api/locin/job';
import { getFields, locinOrderApi } from '#/api/locin/order';
import PropertyForm from '#/components/basedata/sku-property-form.vue';
import { useCatalogEditor } from '#/components/basedata/use-catalog-editor';

import Operations from '../../../job/components/locin-job-action-panel.vue';
import Attachments from '../../../job/components/locin-job-attachment-grid.vue';
import { useLocinOrderPrint } from '../../../order/use-locin-order-print';
import { byUnit, draft, payload } from '../locin-document-draft';
import {
  date,
  decimal,
  dictionary,
  label,
  partner,
  text,
  warehouse,
} from '../locin-document-fields';
import Items from './locin-document-item-grid.vue';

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
const { canPrintOrder, printing, printOrder } = useLocinOrderPrint();
const job = props.type === 'job';
const api = job ? locinJobApi : locinOrderApi;
const jobDetail = computed(() =>
  props.row && 'locinJobId' in props.row ? props.row : undefined,
);
const assigned = job && !!model.value.locinOrderId;
const fixed = props.mode !== 'create' || assigned;
const tab = ref('tasks');
const actionTab = computed(() => {
  const v = tab.value;
  return v === 'tasks' || v === 'receipts' || v === 'plans' || v === 'puts'
    ? v
    : undefined;
});
const metrics = job
  ? (['taskQty', 'actQty', 'putQty', 'pendingQty', 'pendingPutQty'] as const)
  : (['orderQty', 'taskQty', 'availableQty', 'actQty', 'putQty'] as const);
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
      !hasPermission('Ecwms:Locin:Order:Fields')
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
  fields.value.filter((c) => c.extScope === 'INBOUND'),
);
const itemFields = computed(() =>
  fields.value.filter((c) => c.extScope === 'ITEM'),
);
const tabs = computed(() => {
  const keys = ['tasks'];
  if (job && readonly) keys.push('receipts', 'plans', 'puts');
  keys.push('transport', 'supply');
  if (headerFields.value.length > 0) keys.push('attributes');
  if (
    job &&
    readonly &&
    (hasPermission('Ecwms:Locin:Job:Attachment') ||
      hasPermission('Ecwms:Locin:Job:Attachments'))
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
      ...dictionary('locinType', 'LOCIN_TYPE', assigned),
      rules: 'selectRequired',
    },
    text('customerOrderNo'),
    date('arrivingTime', true),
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
  schema: common(),
  handleValuesChange: sync,
});
watch([ownerLocked, () => model.value.warehouseId], () =>
  form.setState({ schema: common() }),
);
const [Transport, transport] = useVbenForm({
  schema: values([
    text('vehicleNo', 50),
    dictionary('vehicleType', 'VEHICLE_TYPE'),
    text('containerNo'),
    text('sealNo'),
    text('billNo'),
    text('voyageNo', 50),
    decimal('palletQty'),
    ...(job
      ? [
          date('arrivedTime', true),
          dictionary('jobMode', 'JOB_MODE'),
          dictionary('handlingMode', 'HANDLING_MODE'),
        ]
      : [text('returnReason', 500)]),
  ]),
  handleValuesChange: sync,
});
function cooperation() {
  const { warehouseId, entrusterId } = model.value;
  const customer = (name: string, type: string) =>
    partner(name, type, warehouseId, entrusterId, !warehouseId || !entrusterId);
  return values([
    customer('supplierId', 'SUPPLIER'),
    text('supplierContactName'),
    text('supplierContactPhone', 50),
    ...(job
      ? [
          customer('carrierId', 'CARRIER'),
          text('carrierContactName'),
          text('carrierContactPhone', 50),
          ...[
            'loadingTeamId',
            'forkliftTeamId',
            'craneProviderId',
            'tallyCompanyId',
          ].map((key) => customer(key, 'PROVIDER')),
        ]
      : []),
  ]);
}
const [Supply, supply] = useVbenForm({
  schema: cooperation(),
  handleValuesChange: sync,
});
watch(
  () => model.value.entrusterId,
  () => {
    if (!fixed) model.value.locinExtJson = {};
    supply.setState({ schema: cooperation() });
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
    [supply, 'supply'],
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
        model.value.locinExtJson[c.fieldName] as null | string | undefined,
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
          {{ (job ? model.locinJobNo : model.locinOrderNo) || label('new') }}
        </h2>
        <JoeDictTag
          v-if="row && mode !== 'create'"
          dict-code="LOCIN_STATUS"
          :code="row.locinStatus"
        />
      </div>
      <Button
        v-if="readonly && row && !job && canPrintOrder(row)"
        type="primary"
        :loading="printing"
        @click="printOrder(row)"
      >
        {{ $t('designer.print') }}
      </Button>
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
            {{ label('locinOrderNo') }} {{ model.locinOrderNo }}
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
          <VbenDescriptionsItem :label="label('locinType')">
            <JoeDictTag dict-code="LOCIN_TYPE" :code="row.locinType" />
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="label('bonded')">
            {{ label(row.bonded ? 'bonded' : 'general') }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="label('customerOrderNo')">
            {{ row.customerOrderNo || '—' }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="label('arrivingTime')">
            {{ row.arrivingTime || '—' }}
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
        <Operations
          v-if="readonly && jobDetail && actionTab"
          :job="jobDetail"
          :active-tab="actionTab"
          @refresh="emit('refresh')"
        />
        <Items
          v-if="tab === 'tasks'"
          v-model="model"
          :job="job"
          :assigned="assigned"
          :readonly="readonly"
          :fields="itemFields"
          :busy="busy || failed"
        />
        <div v-show="tab === 'transport'"><Transport /></div>
        <div v-show="tab === 'supply'"><Supply /></div>
        <template v-if="tab === 'attributes'">
          <PropertyForm
            v-if="headerFields.length"
            v-model="model.locinExtJson"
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
