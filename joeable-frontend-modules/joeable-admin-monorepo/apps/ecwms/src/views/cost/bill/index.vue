<script setup lang="ts">
import type { VxeTableGridOptions } from '@joeable/core/adapter/vxe-table';
import type { JoeTableActionItem } from '@joeable/ui';

import type {
  BillAction,
  BillDetail,
  BillItem,
  BillQuery,
  BillRow,
} from '#/api/cost/bill/model';

import {
  computed,
  nextTick,
  onScopeDispose,
  ref,
  shallowRef,
  watch,
} from 'vue';
import { useRoute } from 'vue-router';

import { Page } from '@vben/common-ui';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { usePageQuery } from '@joeable/core/hooks/use-page-query';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { useTableActions } from '@joeable/core/hooks/use-table-actions';
import { $t } from '@joeable/core/locales';
import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { Button, message } from 'antdv-next';

import { billDetail, billPage } from '#/api/cost/bill';

import {
  billAuth,
  column,
  dateField,
  dict,
  label,
  warehouse,
} from '../shared/billing/cost-billing-fields';
import ActionModal from './components/cost-bill-action-modal.vue';
import Detail from './components/cost-bill-detail-panel.vue';
import Manual from './components/cost-bill-manual-drawer.vue';
import { money } from './cost-bill-actions';

defineOptions({ name: 'CostBill' });
const route = useRoute();
const { hasPermission } = useSysRights();
const detail = shallowRef<BillDetail>();
const action = shallowRef<{
  bill: BillRow;
  action: 'adjust' | BillAction;
  item?: BillItem;
}>();
const manual = shallowRef<{ bill?: BillRow; warehouseId?: string }>();
const contract = ref(
  typeof route.query.costContractId === 'string'
    ? route.query.costContractId
    : undefined,
);
const { failed, loadingRows, gridClass, proxyConfig, appliedFilters } =
  usePageQuery(
    async (page, filters: Omit<BillQuery, 'page' | 'pageSize'>, signal) =>
      billPage(
        {
          ...filters,
          costContractId: contract.value,
          page: page.currentPage,
          pageSize: page.pageSize,
        },
        signal,
      ),
  );
const { actionWidth } = useTableActions('view');
const columns = computed<VxeTableGridOptions<BillRow>['columns']>(() => [
  column('costNo', 242, 'costNo'),
  column('contractNo', 200, 'contract'),
  column('costCustomerName', 165),
  column('period', 215, 'period'),
  column('ieTag', 104, 'direction'),
  column('amount', 138, 'amount'),
  column('costStatus', 124, 'status'),
  column('warehouseName', 155),
  column('entrusterName', 155),
  column('createName'),
  column('createTime', 190),
  column('updateName'),
  column('updateTime', 190),
  {
    field: 'actions',
    title: $t('common.field.operation'),
    slots: { default: 'actions' },
    width: actionWidth.value,
    fixed: 'right',
  },
]);
const [Grid, grid] = useVbenVxeGrid<BillRow>({
  gridClass,
  tableTitle: label('bills'),
  formOptions: {
    schema: [
      warehouse(false),
      {
        fieldName: 'keyword',
        component: 'Input',
        label: $t('common.field.keyword'),
        componentProps: {
          allowClear: true,
          maxlength: 100,
          placeholder: label('keyword'),
        },
      },
      dict('costStatus', 'COST_STATUS'),
      dict('ieTag', 'COST_DIRECTION'),
      dict('costType', 'COST_TYPE'),
      dateField('date', false),
    ],
  },
  gridOptions: {
    height: 'auto',
    rowConfig: { keyField: 'costId', isHover: true },
    cellConfig: { height: 54 },
    pagerConfig: { enabled: true, pageSize: 20, pageSizes: [10, 20, 50, 100] },
    toolbarConfig: { custom: true },
    proxyConfig: proxyConfig((): Record<string, unknown> =>
      grid.formApi.getLatestSubmissionValues(),
    ),
    columns: columns.value,
  },
});
watch(columns, (value) => grid.setGridOptions({ columns: value }));
watch(loadingRows, (b) => grid.setLoading(b));
let pending: AbortController | undefined;
let scroll: undefined | { scrollLeft: number; scrollTop: number };
onScopeDispose(() => pending?.abort());
async function open(id: string) {
  if (!hasPermission(billAuth('GetById'))) return;
  pending?.abort();
  pending = new AbortController();
  const { signal } = pending;
  const data = await billDetail(id, signal);
  if (signal.aborted) return;
  if (!detail.value) scroll = grid.grid?.getScroll();
  detail.value = data;
}
async function back() {
  pending?.abort();
  detail.value = undefined;
  await nextTick();
  if (scroll) await grid.grid.scrollTo(scroll.scrollLeft, scroll.scrollTop);
}
function rowActions(row: BillRow): JoeTableActionItem[] {
  return [
    {
      key: 'view',
      type: 'view',
      text: $t('common.action.detail'),
      auth: billAuth('GetById'),
      onClick: () => open(row.costId),
    },
  ];
}
async function newManual() {
  const { warehouseId } = await grid.formApi.getValues();
  if (loadingRows.value) return;
  if (
    warehouseId &&
    (failed.value || warehouseId !== appliedFilters.value?.warehouseId)
  ) {
    message.warning($t('ecwms.queryWarehouse'));
    return;
  }
  manual.value = { warehouseId };
}
function clearContract() {
  contract.value = undefined;
  grid.reload();
}
watch(
  () => route.query.costContractId,
  (id) => {
    if (route.path === '/cost/bill' && typeof id === 'string') {
      back();
      contract.value = id;
      grid.reload();
    }
  },
);
watch(
  () => route.query.costId,
  (id) => {
    if (route.path === '/cost/bill' && typeof id === 'string') open(id);
  },
  { immediate: true },
);
async function refresh(id?: string) {
  await grid.query();
  const selected = id ?? detail.value?.bill.costId;
  if (selected) await open(selected);
}
</script>
<template>
  <Page auto-content-height>
    <div v-show="!detail" class="@container h-full min-h-0 min-w-0">
      <Grid>
        <template #toolbar-tools>
          <Button v-if="contract" type="link" @click="clearContract">
            {{ label('allContracts') }}
          </Button>
          <Button
            v-if="hasPermission(billAuth('Manual'))"
            type="primary"
            :disabled="loadingRows"
            @click="newManual"
          >
            {{ label('newManual') }}
          </Button>
        </template>
        <template #costNo="{ row }">
          <div>{{ row.costNo }}</div>
          <JoeDictTag dict-code="COST_TYPE" :code="row.costType" />
        </template>
        <template #contract="{ row }">
          <div>{{ row.contractName }}</div>
          <div class="text-muted-foreground text-xs">
            {{ row.contractNo }} V{{ row.revisionNo }}
          </div>
        </template>
        <template #period="{ row }">
          {{ row.costStartTime?.slice(0, 10) }} ·
          {{ row.costEndTime?.slice(0, 10) }}
        </template>
        <template #direction="{ row }">
          <JoeDictTag dict-code="COST_DIRECTION" :code="row.ieTag" />
        </template>
        <template #amount="{ row }">
          <strong>{{
            money(
              row.ieTag === 1 ? row.incomeAmount : row.expenseAmount,
              row.decimalPlaces,
            )
          }}</strong>
          {{ row.currencyCode }}
        </template>
        <template #status="{ row }">
          <JoeDictTag dict-code="COST_STATUS" :code="row.costStatus" />
        </template>
        <template #actions="{ row }">
          <JoeTableAction
            :actions="rowActions(row)"
            :has-permission="hasPermission"
            :more-text="$t('common.action.more')"
          />
        </template>
        <template #empty>
          <Button v-if="failed" type="link" @click="grid.query()">
            {{ $t('common.message.retryHint') }}
          </Button>
          <div v-else-if="!loadingRows">
            {{ $t('common.message.noMatches') }}
          </div>
        </template>
      </Grid>
    </div>
    <Detail
      v-if="detail"
      :key="detail.bill.costId"
      :detail="detail"
      @back="back"
      @open="open"
      @manual="manual = { bill: detail.bill }"
      @action="action = $event"
    />
    <ActionModal
      v-if="action"
      v-bind="action"
      @closed="action = undefined"
      @success="refresh"
    />
    <Manual
      v-if="manual"
      v-bind="manual"
      @closed="manual = undefined"
      @success="refresh"
    />
  </Page>
</template>
