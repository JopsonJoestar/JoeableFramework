<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';
import type { VxeTableGridOptions } from '@joeable/core/adapter/vxe-table';
import type { JoeTableActionItem } from '@joeable/ui';

import type { ContractOption, ContractPeriod } from '#/api/cost/contract/model';
import type {
  RentAction,
  RentRow,
  RentScope,
  RentStatus,
} from '#/api/cost/rent/model';

import { computed, markRaw, onScopeDispose, ref, shallowRef, watch } from 'vue';
import { useRouter } from 'vue-router';

import { Page } from '@vben/common-ui';
import { usePreferences } from '@vben/preferences';

import { useVbenForm } from '@joeable/core/adapter/form';
import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { usePageQuery } from '@joeable/core/hooks/use-page-query';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { useTableActions } from '@joeable/core/hooks/use-table-actions';
import { $t } from '@joeable/core/locales';
import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { Button, Tag } from 'antdv-next';

import { contractOptions, contractPeriods } from '#/api/cost/contract';
import { calculateRent, rentDetail, rentPage } from '#/api/cost/rent';
import { CustomerSelect } from '#/components/basedata';

import {
  contractChoices,
  warehouse,
} from '../shared/billing/cost-billing-fields';
import RentDetail from './components/cost-rent-detail-drawer.vue';
import { column, label, permission, status } from './cost-rent-summary';

defineOptions({ name: 'CostRent' });

type Mode = 'history' | 'saved' | RentAction;
const { hasPermission } = useSysRights();
const { isMobile } = usePreferences();
const router = useRouter();
const catalog = shallowRef<ContractOption[]>([]);
const warehouseId = ref<string>();
const entrusterId = ref<string>();
const chosen = ref<RentStatus>();
const mode = ref<Mode>('saved');
const contracts = computed(() =>
  catalog.value.filter(
    (c) => !entrusterId.value || c.entrusterId === entrusterId.value,
  ),
);
const detail = shallowRef<RentRow>();
const period = shallowRef<ContractPeriod>();
const scope = shallowRef<RentScope>();
const results = shallowRef<RentRow[]>([]);
const working = ref(false);
const previewing = computed(
  () => mode.value === 'preview' || mode.value === 'recalculate',
);
const counts = computed(
  () => results.value.filter((row) => row.changed).length,
);
let pending: AbortController | undefined;
let opening: AbortController | undefined;
onScopeDispose(() => {
  pending?.abort();
  opening?.abort();
});

function schema(): VbenFormSchema[] {
  return [
    warehouse(true),
    {
      fieldName: 'entrusterId',
      component: markRaw(CustomerSelect),
      modelPropName: 'value',
      label: label('entrusterId'),
      componentProps: {
        customerType: 'ENTRUSTER',
        warehouseId: warehouseId.value,
        disabled: !warehouseId.value,
        allowClear: true,
      },
    },
    {
      fieldName: 'costContractId',
      component: 'Select',
      label: label('contract'),
      rules: 'selectRequired',
      componentProps: {
        allowClear: true,
        class: 'w-full',
        disabled: !warehouseId.value,
        showSearch: true,
        optionFilterProp: 'label',
        options: contractChoices(contracts.value),
      },
    },
    {
      fieldName: 'date',
      component: 'DatePicker',
      label: label('date'),
      rules: 'required',
      componentProps: {
        class: 'w-full',
        valueFormat: 'YYYY-MM-DD',
        placeholder: label('dateTip'),
      },
    },
    {
      fieldName: 'status',
      component: 'Select',
      label: label('state'),
      componentProps: {
        allowClear: true,
        class: 'w-full',
        disabled: !previewing.value,
        options: ['new', 'same', 'changed'].map((value) => ({
          value,
          label: label(value),
        })),
      },
    },
  ];
}
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  commonConfig: { labelWidth: 112 },
  schema: schema(),
  showDefaultActions: false,
  handleValuesChange(values, fields) {
    warehouseId.value = values.warehouseId;
    entrusterId.value = values.entrusterId;
    chosen.value = values.status;
    if (fields.includes('warehouseId')) {
      void form.setFieldValue('entrusterId', undefined, false);
    }
    if (fields.includes('warehouseId') || fields.includes('entrusterId')) {
      void form.setFieldValue('costContractId', undefined, false);
    }
    if (fields.some((key) => key !== 'status')) {
      pending?.abort();
      opening?.abort();
      working.value = false;
      period.value = undefined;
      scope.value = undefined;
      results.value = [];
      void grid.query();
    }
  },
});
watch(warehouseId, async (id, _, cleanup) => {
  let active = true;
  cleanup(() => {
    active = false;
  });
  catalog.value = [];
  if (id) {
    const options = await contractOptions(id);
    if (active) catalog.value = options;
  }
});
watch([contracts, previewing], () => form.setState({ schema: schema() }));
watch(chosen, () => {
  if (previewing.value) void grid.reload();
});

const { gridClass, loadingRows, proxyConfig, failed } = usePageQuery<
  Record<string, never>,
  RentRow
>(async (page, _, signal) => {
  if (!scope.value) return { items: [], total: 0 };
  if (!previewing.value)
    return rentPage(
      {
        ...scope.value,
        history: mode.value === 'history',
        page: page.currentPage,
        pageSize: page.pageSize,
      },
      signal,
    );
  const rows = results.value.filter(
    (row) => !chosen.value || status(row) === chosen.value,
  );
  const start = (page.currentPage - 1) * page.pageSize;
  return {
    items: rows.slice(start, start + page.pageSize),
    total: rows.length,
  };
});
const { actionWidth } = useTableActions('view');
const columns = computed<VxeTableGridOptions<RentRow>['columns']>(() => [
  {
    ...column('rentDate', 122),
    fixed: isMobile.value ? undefined : 'left',
  },
  column('rateName', 180, 'rate'),
  column('openingValue'),
  column('inboundValue'),
  column('outboundValue'),
  column('closingValue'),
  column('freeValue'),
  column('costValue', 128, 'quantity'),
  column('amount', 150, 'amount'),
  column('state', 132, 'version'),
  column('gainValue'),
  column('lossValue'),
  column('maturedValue', 135),
  column('billablePeak'),
  column('occupiedValue'),
  column('palletDeltaValue', 145),
  {
    field: 'actions',
    title: $t('common.field.operation'),
    slots: { default: 'actions' },
    fixed: 'right',
    width: actionWidth.value,
  },
]);
const [Grid, grid] = useVbenVxeGrid<RentRow>({
  gridClass,
  tableTitle: label('title'),
  gridOptions: {
    height: 'auto',
    rowConfig: { isHover: true },
    cellConfig: { height: 54 },
    toolbarConfig: { custom: true, refresh: false },
    pagerConfig: {
      enabled: true,
      pageSize: 31,
      pageSizes: [10, 20, 31, 50, 100],
      pagerCount: 5,
    },
    proxyConfig: proxyConfig(() => ({})),
    columns: columns.value,
  },
});
watch(columns, (value) => grid.setGridOptions({ columns: value }));
watch(loadingRows, (value) => grid.setLoading(value));
async function run(command: Mode) {
  const { valid } = await form.validate();
  if (!valid || working.value) return;
  const values = await form.getValues();
  const query: RentScope = {
    costContractId: values.costContractId,
    date: values.date,
  };
  pending?.abort();
  opening?.abort();
  pending = new AbortController();
  const { signal } = pending;
  working.value = true;
  try {
    const range = await contractPeriods(query.costContractId, query.date);
    if (signal.aborted) return;
    const rows =
      command === 'saved' || command === 'history'
        ? []
        : await calculateRent(command, query, signal);
    if (signal.aborted) return;
    mode.value = command;
    if (!previewing.value) await form.setFieldValue('status', undefined, false);
    period.value = range;
    scope.value = query;
    results.value = rows;
    await grid.reload();
  } finally {
    if (!signal.aborted) working.value = false;
  }
}
async function open(row: RentRow) {
  opening?.abort();
  opening = new AbortController();
  const { signal } = opening;
  const selected = row.costRentDayId
    ? await rentDetail(row.costRentDayId, signal)
    : row;
  if (!signal.aborted) detail.value = selected;
}
function actions(row: RentRow): JoeTableActionItem[] {
  return [
    {
      key: 'view',
      type: 'view',
      auth: permission('Detail'),
      text: $t('common.action.detail'),
      onClick: () => open(row),
    },
  ];
}
</script>

<template>
  <Page auto-content-height>
    <div class="@container flex h-full min-h-0 flex-col gap-3">
      <section class="card-box px-4 pt-4">
        <Form />
        <div class="flex flex-wrap items-center gap-2 pb-4">
          <Button
            v-if="hasPermission(permission('Preview'))"
            type="primary"
            :loading="working"
            @click="run('preview')"
          >
            {{ label('preview') }}
          </Button>
          <Button
            v-if="hasPermission(permission('Recalculate'))"
            :disabled="working"
            @click="run('recalculate')"
          >
            {{ label('recalculate') }}
          </Button>
          <Button :disabled="working" @click="run('saved')">
            {{ label('saved') }}
          </Button>
          <Button :disabled="working" @click="run('history')">
            {{ label('history') }}
          </Button>
          <Button :disabled="working" type="link" @click="form.reset()">
            {{ $t('common.action.reset') }}
          </Button>
        </div>
      </section>
      <section
        v-if="period"
        class="card-box flex flex-wrap items-center gap-3 px-4 py-3 text-sm"
      >
        <strong>{{ label(mode) }}</strong>
        <div>
          {{ period.start }} — {{ period.end }} {{ label('exclusive') }}
        </div>
        <Tag :color="period.closed ? 'green' : 'orange'">
          {{ label(period.closed ? 'closed' : 'open') }}
        </Tag>
        <span v-if="previewing">{{ label('changed') }} {{ counts }}</span>
        <p v-if="mode === 'recalculate'" class="text-muted-foreground">
          {{ label('replayTip') }}
        </p>
        <Button
          v-if="previewing && hasPermission('Ecwms:Cost:Calculate:Page')"
          class="ms-auto"
          type="link"
          @click="router.push('/cost/calculate')"
        >
          {{ label('calculate') }}
        </Button>
      </section>
      <Grid class="min-h-0 flex-1">
        <template #empty>
          <Button v-if="failed" type="link" @click="grid.query()">
            {{ $t('common.message.retryHint') }}
          </Button>
          <span v-else-if="!loadingRows && !working">
            {{ scope ? $t('common.message.noMatches') : label('queryHint') }}
          </span>
        </template>
        <template #rate="{ row }">
          <div>{{ row.rateName }}</div>
          <JoeDictTag dict-code="RENT_METHOD" :code="row.rentMethod" />
        </template>
        <template #quantity="{ row }">
          <strong>{{ row.costValue }} {{ row.costUnit }}</strong>
          <div v-if="row.changed" class="text-muted-foreground text-xs">
            {{ label('prior') }} {{ row.previousValue }}
          </div>
        </template>
        <template #amount="{ row }">
          <div v-if="row.amount != null">
            {{ row.amount }} {{ row.currencyCode }}
          </div>
          <span v-else class="text-muted-foreground">{{
            label('periodPrice')
          }}</span>
          <div
            v-if="row.changed && row.previousAmount != null"
            class="text-muted-foreground text-xs"
          >
            {{ label('prior') }} {{ row.previousAmount }}
          </div>
        </template>
        <template #version="{ row }">
          <Tag :color="row.changed ? 'orange' : 'blue'">
            {{ label(status(row)) }}
          </Tag>
          <span v-if="row.revisionNo">V{{ row.revisionNo }}</span>
        </template>
        <template #actions="{ row }">
          <JoeTableAction
            :actions="actions(row)"
            :has-permission="hasPermission"
            :more-text="$t('common.action.more')"
          />
        </template>
      </Grid>
      <RentDetail v-if="detail" :row="detail" @closed="detail = undefined" />
    </div>
  </Page>
</template>
