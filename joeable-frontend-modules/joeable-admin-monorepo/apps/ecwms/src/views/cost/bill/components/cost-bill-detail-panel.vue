<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import type {
  BillAction,
  BillDetail,
  BillItem,
  BillRecord,
  BillRow,
  BillTrace,
} from '#/api/cost/bill/model';

import { computed, onScopeDispose, ref, shallowRef } from 'vue';

import { VbenDescriptions, VbenDescriptionsItem } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { Button, Tabs } from 'antdv-next';

import { billTrace } from '#/api/cost/bill';

import {
  billAuth,
  column,
  dict,
  label,
  textField,
} from '../../shared/billing/cost-billing-fields';
import {
  billActions,
  canAdjust,
  lineGroup,
  money,
  visibleLines,
} from '../cost-bill-actions';
import Trace from './cost-bill-trace-drawer.vue';

const props = defineProps<{ detail: BillDetail }>();
const emit = defineEmits<{
  back: [];
  open: [id: string];
  manual: [];
  action: [
    entry: { bill: BillRow; action: 'adjust' | BillAction; item?: BillItem },
  ];
}>();
const { hasPermission } = useSysRights();
const bill = computed(() => props.detail.bill);
const actions = computed(() =>
  billActions(bill.value.costStatus).filter((a) =>
    hasPermission(billAuth(a.charAt(0).toUpperCase() + a.slice(1))),
  ),
);
const totals = ['incomeAmount', 'expenseAmount', 'adjustAmount'] as const;
const first = props.detail.items.find((item) => !item.cancelTime);
const tab = ref(first ? lineGroup(first) : 'history');
const tabs = computed(() => {
  const lines = ['jobs', 'rent', 'manualLines', 'history'].map((key) => ({
    key,
    label: `${label(key)} (${props.detail.items.filter((item) => lineGroup(item) === key).length})`,
  }));
  return [
    ...lines,
    { key: 'adjustments', label: label('adjustments') },
    { key: 'records', label: label('records') },
  ];
});
const filters = ref<{
  keyword?: string;
  costRateCode?: string;
  businessNode?: string;
}>({});
const [Filter] = useVbenForm({
  layout: 'horizontal',
  schema: [
    textField('lineKeyword'),
    dict('costRateCode', 'COST_RATE_CODE'),
    dict('businessNode', 'COST_NODE'),
  ],
  handleValuesChange: (v) => {
    filters.value = {
      keyword: v.lineKeyword,
      costRateCode: v.costRateCode,
      businessNode: v.businessNode,
    };
  },
});
const rows = computed(() =>
  visibleLines(props.detail.items, tab.value, filters.value),
);
const trace = shallowRef<BillTrace>();
let request: AbortController | undefined;
onScopeDispose(() => request?.abort());
async function view(item: BillItem) {
  request?.abort();
  request = new AbortController();
  const { signal } = request;
  const data = await billTrace(item.costItemId, signal);
  if (!signal.aborted) trace.value = data;
}
function rowActions(item: BillItem): JoeTableActionItem[] {
  return [
    {
      key: 'trace',
      type: 'view',
      text: label('trace'),
      auth: billAuth('Trace'),
      onClick: () => view(item),
    },
    {
      key: 'adjust',
      text: label('adjust'),
      auth: billAuth('Adjust'),
      ifShow: canAdjust(bill.value) && !item.cancelTime,
      onClick: () =>
        emit('action', { bill: bill.value, action: 'adjust', item }),
    },
  ];
}
function adjustmentActions(row: BillRow): JoeTableActionItem[] {
  return [
    {
      key: 'view',
      type: 'view',
      text: $t('common.action.detail'),
      auth: billAuth('GetById'),
      ifShow: row.costId !== bill.value.costId,
      onClick: () => emit('open', row.costId),
    },
  ];
}
const options = {
  height: 360,
  pagerConfig: { enabled: false },
  toolbarConfig: { enabled: false },
};
const [Lines] = useVbenVxeGrid<BillItem>({
  gridClass: 'p-0',
  gridOptions: {
    ...options,
    rowConfig: { keyField: 'costItemId' },
    columns: [
      column('costRateCode', 178, 'code'),
      column('businessNode', 140, 'node'),
      column('costBasis', 130, 'basis'),
      column('costValue'),
      column('costUnit', 95),
      column('price', 106),
      column('amount', 138, 'amount'),
      column('skuCode'),
      column('locJobNo', 205),
      column('locoutLoadNo', 205),
      column('revisionNo', 100),
      column('costTime', 188),
      column('manualReason', 200),
      column('remark', 220),
      column('adjustReason', 200),
      column('cancelReason', 188),
      { ...column('actions', 194, 'actions'), fixed: 'right' },
    ],
  },
});
const [History] = useVbenVxeGrid<BillRecord>({
  gridClass: 'p-0',
  gridOptions: {
    ...options,
    columns: [
      column('time', 184),
      column('costStatus', 140, 'status'),
      column('operatorId', 222),
      column('contactName'),
      column('confirmDate'),
      column('remark', 260),
    ],
  },
});
const [Adjusted] = useVbenVxeGrid<BillRow>({
  gridClass: 'p-0',
  gridOptions: {
    ...options,
    columns: [
      column('costNo', 220),
      column('costStatus', 140, 'status'),
      column('adjustAmount', 145, 'adjustAmount'),
      column('adjustReason', 208),
      column('createTime', 188),
      { ...column('actions', 140, 'actions'), fixed: 'right' },
    ],
  },
});
</script>
<template>
  <div class="flex min-h-0 flex-1 flex-col gap-3 overflow-auto">
    <header
      class="card-box sticky top-0 z-10 flex flex-wrap items-center gap-3 p-4"
    >
      <Button @click="emit('back')">{{ label('back') }}</Button>
      <strong class="break-all">{{ bill.costNo }}</strong>
      <JoeDictTag dict-code="COST_TYPE" :code="bill.costType" />
      <JoeDictTag dict-code="COST_STATUS" :code="bill.costStatus" />
      <div class="ml-auto flex flex-wrap gap-2">
        <Button
          v-if="bill.originalCostId"
          @click="emit('open', bill.originalCostId)"
        >
          {{ label('original') }} {{ bill.originalCostNo }}
        </Button>
        <Button
          v-if="
            bill.costStatus === 0 &&
            bill.costType === 'NORMAL' &&
            hasPermission(billAuth('Manual'))
          "
          @click="emit('manual')"
        >
          {{ label('manual') }}
        </Button>
        <Button
          v-for="action in actions"
          :key="action"
          :type="['cancel', 'dispute'].includes(action) ? 'default' : 'primary'"
          :danger="action === 'cancel'"
          @click="emit('action', { bill, action })"
        >
          {{ label(action) }}
        </Button>
      </div>
    </header>
    <section class="card-box p-4">
      <VbenDescriptions :column="{ xs: 1, sm: 2, md: 2, lg: 3, xl: 4, xxl: 4 }">
        <VbenDescriptionsItem :label="label('contractNo')">
          {{ bill.contractNo }} · {{ bill.contractName }} V{{ bill.revisionNo }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('warehouseName')">
          {{ bill.warehouseName }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('entrusterName')">
          {{ bill.entrusterName }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('costCustomerName')">
          {{ bill.costCustomerName }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('period')">
          {{ bill.costStartTime.slice(0, 10) }} ·
          {{ bill.costEndTime.slice(0, 10) }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('ieTag')">
          <JoeDictTag dict-code="COST_DIRECTION" :code="bill.ieTag" />
        </VbenDescriptionsItem>
        <VbenDescriptionsItem
          v-for="key in totals"
          :key="key"
          :label="label(key)"
        >
          {{ money(bill[key], bill.decimalPlaces) }} {{ bill.currencyCode }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('netAmount')">
          <div class="text-primary text-lg font-semibold">
            {{
              money(
                bill.ieTag === 1 ? bill.incomeAmount : bill.expenseAmount,
                bill.decimalPlaces,
              )
            }}
            {{ bill.currencyCode }}
          </div>
        </VbenDescriptionsItem>
      </VbenDescriptions>
    </section>
    <section class="card-box @container px-4 pb-4">
      <Tabs v-model:active-key="tab" :items="tabs" />
      <History v-if="tab === 'records'" :table-data="detail.records">
        <template #status="{ row }">
          <JoeDictTag dict-code="COST_STATUS" :code="row.status" />
        </template>
      </History>
      <Adjusted
        v-else-if="tab === 'adjustments'"
        :table-data="detail.adjustments"
      >
        <template #adjustAmount="{ row }">
          {{ money(row.adjustAmount, row.decimalPlaces) }}
          {{ row.currencyCode }}
        </template>
        <template #status="{ row }">
          <JoeDictTag dict-code="COST_STATUS" :code="row.costStatus" />
        </template>
        <template #actions="{ row }">
          <JoeTableAction
            :actions="adjustmentActions(row)"
            :has-permission="hasPermission"
            :more-text="$t('common.action.more')"
          />
        </template>
      </Adjusted>
      <div v-show="tab !== 'records' && tab !== 'adjustments'">
        <Filter />
        <Lines :table-data="rows">
          <template #amount="{ row }">
            {{ money(row.amount, bill.decimalPlaces) }}
          </template>
          <template #code="{ row }">
            <JoeDictTag dict-code="COST_RATE_CODE" :code="row.costRateCode" />
          </template>
          <template #node="{ row }">
            <JoeDictTag dict-code="COST_NODE" :code="row.businessNode" />
          </template>
          <template #basis="{ row }">
            <JoeDictTag dict-code="COST_BASIS" :code="row.costBasis" />
          </template>
          <template #actions="{ row }">
            <JoeTableAction
              :actions="rowActions(row)"
              :has-permission="hasPermission"
              :more-text="$t('common.action.more')"
            />
          </template>
        </Lines>
      </div>
    </section>
    <Trace v-if="trace" :trace="trace" @closed="trace = undefined" />
  </div>
</template>
