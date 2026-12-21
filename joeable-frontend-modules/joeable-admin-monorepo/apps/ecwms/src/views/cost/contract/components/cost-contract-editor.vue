<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';
import type { JoeTableActionItem } from '@joeable/ui';

import type { ContractOption, ContractRow } from '#/api/cost/contract/model';
import type { EditorMode } from '#/components/basedata/use-catalog-editor';

import { computed, markRaw, ref, watch } from 'vue';
import { useRouter } from 'vue-router';

import { VbenDescriptions, VbenDescriptionsItem } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { Button, message, Tabs } from 'antdv-next';

import { contractPartners, saveContract } from '#/api/cost/contract';
import { CustomerSelect } from '#/components/basedata';
import { useCatalogEditor } from '#/components/basedata/use-catalog-editor';

import {
  currency,
  dict,
  label,
  numberField,
  populate,
  text,
  validity,
  warehouse,
} from '../../shared/terms/cost-term-fields';
import { contractDraft, contractPayload } from '../cost-contract-draft';
import Bindings from './cost-contract-binding-grid.vue';

type Field = Extract<VbenFormSchema, { fieldName: string }>;
const props = defineProps<{ mode: EditorMode; row?: ContractRow }>();
const emit = defineEmits<{ closed: [saved: boolean]; version: [id: string] }>();
const { model, readonly, canClose, saving, submit } = useCatalogEditor(
  props.mode,
  () => contractDraft(props.row),
);
const { hasPermission } = useSysRights();
const router = useRouter();
const fixed = props.mode !== 'create';
const tab = ref('rates');
const tabs = computed(() => [
  { key: 'rates', label: `${label('rates')} (${model.value.rates.length})` },
  { key: 'rent', label: label('rent') },
  ...(fixed ? [{ key: 'versions', label: label('versions') }] : []),
]);
const serviceRoles = ['CARRIER', 'LOADER', 'FORKLIFT', 'CRANE', 'TALLY'].map(
  (value) => ({ value, label: label(value) }),
);
const role = props.row?.serviceRole;
const relation = ref(
  props.row && props.row.costCustomerId !== props.row.entrusterId
    ? 'OTHER'
    : 'ENTRUSTER',
);
const linked = computed(() => model.value.rates.length > 0);
function partner(fieldName: string, customerType?: string): Field {
  const { warehouseId, entrusterId } = model.value;
  const client = customerType === 'ENTRUSTER';
  const scoped = !!customerType && !client;
  return {
    fieldName,
    component: markRaw(CustomerSelect),
    modelPropName: 'value',
    label: label(fieldName),
    componentProps: {
      allowClear: true,
      customerType,
      warehouseId: customerType ? warehouseId : undefined,
      ...(scoped
        ? {
            entrusterId,
            loadOptions: contractPartners,
            optionAuth: 'Ecwms:Cost:Contract:Partners',
          }
        : {}),
      disabled: !warehouseId || (scoped && !entrusterId),
    },
    rules: fieldName === 'shipperId' ? undefined : 'selectRequired',
  };
}
function fields() {
  const { serviceRole, ieTag } = model.value;
  const expense = ieTag === -1;
  const settlement: Field[] = expense
    ? [
        {
          component: 'Select',
          fieldName: 'serviceRole',
          label: label('serviceRole'),
          componentProps: { class: 'w-full', options: serviceRoles },
          rules: 'selectRequired',
        },
        partner(
          'costCustomerId',
          serviceRole === 'CARRIER' ? 'CARRIER' : 'PROVIDER',
        ),
      ]
    : [
        {
          component: 'Select',
          fieldName: 'relation',
          label: label('costCustomerId'),
          componentProps: {
            class: 'w-full',
            options: [
              { label: label('asClient'), value: 'ENTRUSTER' },
              { label: label('asShipper'), value: 'SHIPPER' },
              { label: label('other'), value: 'OTHER' },
            ],
          },
        },
        ...(relation.value === 'OTHER' ? [partner('costCustomerId')] : []),
      ];
  return populate(
    [
      text('contractNo', 60, true, fixed),
      text('contractName', 150, true),
      { ...warehouse(fixed || linked.value), rules: 'selectRequired' },
      partner('entrusterId', 'ENTRUSTER'),
      partner('shipperId', 'SHIPPER'),
      {
        ...dict('ieTag', 'COST_DIRECTION', true),
        componentProps: { dictCode: 'COST_DIRECTION', disabled: linked.value },
      },
      {
        ...currency(),
        rules: 'selectRequired',
        componentProps: { disabled: linked.value },
      },
      ...settlement,
      ...validity(),
      numberField('settlementDay', true, true, 1, 31),
      {
        fieldName: 'enabled',
        label: $t('common.field.status'),
        component: 'Switch',
        componentProps: { disabled: fixed },
      },
      { ...text('remark', 500), formItemClass: 'col-span-full' },
    ],
    { ...model.value, relation: relation.value },
    readonly,
  );
}
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  schema: fields(),
  handleValuesChange(values) {
    const { relation: mode, ...basic } = values;
    if (mode) relation.value = mode;
    Object.assign(model.value, basic);
  },
});
watch(
  [
    () => model.value.warehouseId,
    () => model.value.entrusterId,
    () => model.value.serviceRole,
    () => model.value.ieTag,
    relation,
    linked,
  ],
  () => {
    if (!readonly) form.setState({ schema: fields() });
  },
);
const [Rent, rent] = useVbenForm({
  layout: 'horizontal',
  schema: populate(
    [
      dict('rentMethod', 'RENT_METHOD', true),
      numberField('freeDays', true),
      dict('rentStart', 'RENT_START', true),
    ],
    model.value,
    readonly,
  ),
  handleValuesChange(values) {
    Object.assign(model.value, values);
  },
});
const [Versions] = useVbenVxeGrid<ContractOption>({
  gridClass: 'p-0',
  gridOptions: {
    height: 230,
    pagerConfig: { enabled: false },
    toolbarConfig: { enabled: false },
    columns: [
      ...[
        'revisionNo',
        'contractNo',
        'contractName',
        'effectiveStartTime',
        'effectiveEndTime',
      ].map((field) => ({ field, title: label(field), minWidth: 130 })),
      {
        field: 'operation',
        title: $t('common.field.operation'),
        fixed: 'right',
        width: 165,
        slots: { default: 'actions' },
      },
    ],
  },
});
function history(costContractId: string) {
  void router.push({ path: '/cost/bill', query: { costContractId } });
}
function actions(row: ContractOption): JoeTableActionItem[] {
  return [
    {
      key: 'view',
      type: 'view',
      text: $t('common.action.detail'),
      auth: 'Ecwms:Cost:Contract:GetById',
      ifShow: readonly && row.costContractId !== props.row?.costContractId,
      onClick: () => emit('version', row.costContractId),
    },
    {
      key: 'history',
      text: label('history'),
      auth: 'Ecwms:Cost:Bill:Page',
      onClick: () => history(row.costContractId),
    },
  ];
}
async function leave() {
  if (await canClose()) emit('closed', false);
}
async function save() {
  if (readonly || saving.value) return;
  const { valid } = await form.validate();
  if (!valid) return;
  const { valid: rentValid } = await rent.validate();
  if (!rentValid) {
    tab.value = 'rent';
    return;
  }
  const { relation: mode, ...data } = await form.getValues();
  Object.assign(model.value, data, await rent.getValues());
  const payload = contractPayload(model.value);
  if (payload.ieTag === 1) {
    if (mode === 'ENTRUSTER') payload.costCustomerId = payload.entrusterId;
    if (mode === 'SHIPPER') payload.costCustomerId = payload.shipperId ?? '';
  }
  if (!payload.costCustomerId) {
    message.warning(label('missingCustomer'));
    return;
  }
  if (payload.rates.some((rate) => !Number.isInteger(rate.ratePriority))) {
    tab.value = 'rates';
    message.warning(label('missingPriority'));
    return;
  }
  const id = props.row
    ? { costContractId: props.row.costContractId, version: props.row.version }
    : undefined;
  await submit(
    () => saveContract(payload, id),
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
          {{ label('Contract') }} ·
          {{ row?.contractNo ?? $t('common.action.add') }}
          <span v-if="row">V{{ row.revisionNo }}</span>
        </h2>
      </div>
      <div class="flex gap-2">
        <Button
          v-if="row && readonly && hasPermission('Ecwms:Cost:Bill:Page')"
          @click="history(row.costContractId)"
        >
          {{ label('history') }}
        </Button>
        <template v-if="!readonly">
          <Button :disabled="saving" @click="leave">
            {{ $t('goods.cancel') }}
          </Button>
          <Button type="primary" :loading="saving" @click="save">
            {{ $t('common.action.save') }}
          </Button>
        </template>
      </div>
    </header>
    <div class="min-h-0 flex-1 space-y-3 overflow-y-auto" :inert="saving">
      <section class="card-box p-5">
        <h3 class="mb-4 text-sm font-semibold">{{ label('main') }}</h3>
        <VbenDescriptions
          v-if="row && readonly"
          :column="{ xs: 1, sm: 2, md: 2, lg: 3, xl: 4, xxl: 4 }"
        >
          <VbenDescriptionsItem :label="label('contractName')">
            {{ row.contractName }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="label('warehouseId')">
            {{ row.warehouseName }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="label('entrusterId')">
            {{ row.entrusterName }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="label('shipperId')">
            {{ row.shipperName || label('openEnded') }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="label('ieTag')">
            <JoeDictTag dict-code="COST_DIRECTION" :code="row.ieTag" />
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="label('costCustomerId')">
            {{ row.costCustomerName }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem v-if="role" :label="label('serviceRole')">
            {{ label(role) }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="label('currencyCode')">
            {{ row.currencyCode }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="label('effectiveStartTime')">
            {{ row.effectiveStartTime }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="label('effectiveEndTime')">
            {{ row.effectiveEndTime ?? label('openEnded') }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="label('settlementDay')">
            {{ row.settlementDay }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="label('remark')">
            {{ row.remark || '—' }}
          </VbenDescriptionsItem>
        </VbenDescriptions>
        <Form v-else />
        <p v-if="!readonly" class="text-xs text-muted-foreground">
          {{ label('periodHint') }}
        </p>
      </section>
      <section class="card-box p-5">
        <Tabs v-model:active-key="tab" :items="tabs" />
        <Bindings
          v-show="tab === 'rates'"
          v-model="model"
          :readonly="readonly"
        />
        <div v-show="tab === 'rent'" class="py-3">
          <Rent />
          <p class="text-xs text-muted-foreground">{{ label('rentHint') }}</p>
        </div>
        <Versions v-if="tab === 'versions' && row" :table-data="row.revisions">
          <template #actions="{ row: version }">
            <JoeTableAction
              :actions="actions(version)"
              :has-permission="hasPermission"
              :more-text="$t('common.action.more')"
            />
          </template>
        </Versions>
      </section>
    </div>
  </div>
</template>
