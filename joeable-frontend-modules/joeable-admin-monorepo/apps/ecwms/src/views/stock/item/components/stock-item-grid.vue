<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import type { StockFilter, StockRow } from '#/api/stock/item/model';
import type { StockTab } from '#/views/stock/item/stock-item-tabs';

import { computed, ref, shallowRef, watch } from 'vue';
import { useRouter } from 'vue-router';

import { RotateCw } from '@vben/icons';
import { usePreferences } from '@vben/preferences';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { usePageQuery } from '@joeable/core/hooks/use-page-query';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { useTableActions } from '@joeable/core/hooks/use-table-actions';
import { $t } from '@joeable/core/locales';
import { formatDateTime } from '@joeable/core/utils/date-util';
import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { Button, Tag } from 'antdv-next';

import { stockTotals } from '#/api/stock/item';
import { label } from '#/components/stock/stock-label';
import { stockTabs } from '#/views/stock/item/stock-item-tabs';

import RestrictionDialog from '../../used/components/stock-used-restriction-modal.vue';
import { columns, schema } from '../stock-item-fields';

const props = defineProps<{ tab: StockTab; trace?: StockFilter }>();
const emit = defineEmits<{ open: [tab: StockTab, filters?: StockFilter] }>();
const router = useRouter();
const { hasPermission } = useSysRights();
const { isMobile } = usePreferences();
const { actionWidth, maxVisible } = useTableActions('single');
const restriction = ref<StockRow>();
const totals = shallowRef<StockRow[]>([]);
const fields = [
  'stockQty',
  'availableQty',
  'receivingQty',
  'defectiveQty',
  'moveUsedQty',
  'locoutUsedQty',
  'frozenQty',
] as const;
const { appliedFilters, gridClass, proxyConfig, failed, loadingRows } =
  usePageQuery(async (page, filters: StockFilter, signal) => {
    const params = {
      ...filters,
      ...(props.tab === 'summary' ? {} : props.trace),
      page: page.currentPage,
      pageSize: page.pageSize,
    };
    const showTotals =
      ['details', 'summary'].includes(props.tab) &&
      hasPermission('Ecwms:Stock:Item:Totals');
    const [result, stats] = await Promise.all([
      stockTabs[props.tab].query(params, signal),
      showTotals ? stockTotals(params, signal) : [],
    ]);
    signal.throwIfAborted();
    totals.value = stats;
    return result;
  });
const viewColumns = computed(() => [
  ...columns(props.tab, isMobile.value),
  {
    title: $t('common.field.operation'),
    field: 'actions',
    slots: { default: 'actions' },
    width: actionWidth.value,
    fixed: 'right' as const,
  },
]);
const [Grid, grid] = useVbenVxeGrid<StockRow>({
  gridClass,
  tableTitle: label(props.tab),
  formOptions: {
    schema: schema(props.tab).map((f) =>
      props.tab === 'summary' &&
      props.trace?.warehouseId &&
      f.fieldName === 'warehouseId'
        ? { ...f, defaultValue: props.trace.warehouseId }
        : f,
    ),
  },
  gridOptions: {
    height: 'auto',
    cellConfig: { height: 55 },
    rowConfig: { isHover: true },
    pagerConfig: {
      enabled: true,
      pagerCount: 5,
      pageSize: 20,
      pageSizes: [10, 20, 50, 100],
    },
    toolbarConfig: { custom: true },
    columns: viewColumns.value,
    proxyConfig: proxyConfig((): StockFilter =>
      grid.formApi.getLatestSubmissionValues(),
    ),
  },
});
watch(viewColumns, (next) => grid.setGridOptions({ columns: next }));
watch(loadingRows, (loading) => {
  grid.setLoading(loading);
});

watch(failed, (value) => {
  if (value) totals.value = [];
});
function valueOfField(row: StockRow, field: string) {
  const value = row[field as keyof StockRow];
  return typeof value === 'boolean' || value === null || value === undefined
    ? undefined
    : String(value);
}

function actions(row: StockRow): JoeTableActionItem[] {
  const items: JoeTableActionItem[] = [];
  function trace(tab: StockTab, filters: StockFilter) {
    items.push({
      key: tab,
      text: label(tab),
      auth: `Ecwms:Stock:${stockTabs[tab].permission}`,
      onClick: () => emit('open', tab, filters),
    });
  }
  if (props.tab === 'summary') {
    const { warehouseId, entrusterId, shipperId, skuId, qcStatus } = row;
    trace('details', {
      ...appliedFilters.value,
      warehouseId,
      entrusterId,
      shipperId,
      skuId,
      qcStatus,
    });
  }
  if (row.stockOriginId) {
    if (row.warehouseId && hasPermission('Ecwms:Stock:Aging:Page'))
      items.push({
        key: 'aging',
        text: $t('report.Aging'),
        auth: 'Ecwms:Stock:Aging:Details',
        onClick: () => {
          void router.push({
            path: '/stock/aging',
            query: {
              warehouseId: row.warehouseId,
              stockOriginId: row.stockOriginId,
            },
          });
        },
      });
    if (props.tab !== 'origins')
      trace('origins', { stockOriginId: row.stockOriginId });
    if (props.tab !== 'events')
      trace('events', { stockOriginId: row.stockOriginId });
  }
  if (props.tab === 'details') {
    items.push({
      key: 'restrictions',
      text: label('restrictions'),
      auth: 'Ecwms:Stock:Used:Page',
      onClick: () => {
        restriction.value = row;
      },
    });
    if (row.stockStage === 'STORED') {
      const {
        warehouseId,
        stockItemId,
        wareBinId,
        skuId,
        entrusterId,
        shipperId,
      } = row;
      for (const [kind, permission] of [
        ['move', 'Move:Create'],
        ['count', 'Count:Create'],
        ['frozen', 'Frozen:Freeze'],
      ] as const) {
        items.push({
          key: kind,
          text: label(kind),
          auth: `Ecwms:Locner:${permission}`,
          onClick: () => {
            const query =
              kind === 'count'
                ? { warehouseId, wareBinId, skuId, entrusterId, shipperId }
                : { warehouseId, stockItemId };
            void router.push({ path: `/locner/${kind}`, query });
          },
        });
      }
    }
  }
  if (row.locinJobId)
    items.push({
      key: 'job',
      text: label('showJob'),
      auth: 'Ecwms:Locin:Job:GetById',
      onClick: () => {
        void router.push({
          path: '/locin/job',
          query: { locinJobId: row.locinJobId },
        });
      },
    });
  if (row.locinOrderId)
    items.push({
      key: 'order',
      text: label('showOrder'),
      auth: 'Ecwms:Locin:Order:GetById',
      onClick: () => {
        void router.push({
          path: '/locin/order',
          query: { locinOrderId: row.locinOrderId },
        });
      },
    });
  return items;
}
</script>
<template>
  <div class="@container flex min-h-0 min-w-0 flex-1 flex-col gap-2">
    <div
      v-if="totals.length"
      class="max-h-28 overflow-auto rounded-md bg-card px-4 py-2"
      :title="label('qtyHint')"
    >
      <div
        v-for="total in totals"
        :key="total.qtyUnit"
        class="flex min-w-max items-center gap-6 py-1"
      >
        <Tag>{{ total.qtyUnitName || total.qtyUnit }}</Tag>
        <span
          v-for="field in fields"
          :key="field"
          class="text-sm text-muted-foreground"
        >
          {{ label(field) }}
          <strong class="ms-1 text-base tabular-nums text-foreground">
            {{ total[field] }}
          </strong>
        </span>
      </div>
    </div>
    <div class="min-h-0 flex-1">
      <Grid>
        <template #toolbar-tools>
          <Button v-if="trace" type="link" @click="emit('open', tab)">
            {{ label('clear') }}
          </Button>
          <Button
            type="text"
            :title="$t('common.action.refresh')"
            @click="grid.query()"
          >
            <template #icon><RotateCw class="size-4" /></template>
          </Button>
        </template>
        <template #skuName="{ row }">
          <div class="truncate font-medium">{{ row.skuName }}</div>
          <div class="text-xs text-muted-foreground">
            {{ row.skuCode }}
          </div>
        </template>
        <template #dict="{ row, column }">
          <Tag
            v-if="column.field === 'changeType' && row.reversedEventId"
            color="orange"
          >
            {{ label('reversal') }}
          </Tag>
          <JoeDictTag
            v-if="valueOfField(row, column.field)"
            :dict-code="column.params.dictCode"
            :code="valueOfField(row, column.field)"
          />
        </template>
        <template #cancelled="{ row }">
          <Tag :color="row.cancelled ? 'orange' : 'green'">
            {{
              label(
                row.locnerCountId ? 'gain' : row.cancelled ? 'cancel' : 'valid',
              )
            }}
          </Tag>
        </template>
        <template #bonded="{ row }">
          {{ label(row.bonded ? 'yes' : 'no') }}
        </template>
        <template #date="{ row, column }">
          {{ formatDateTime(valueOfField(row, column.field)) }}
        </template>
        <template #amount="{ row, column }">
          <span
            v-if="valueOfField(row, column.field) !== undefined"
            class="tabular-nums"
          >
            {{ valueOfField(row, column.field) }}
            <span class="text-xs text-muted-foreground">
              {{ valueOfField(row, column.params.unit) }}
            </span>
          </span>
        </template>
        <template #actions="{ row }">
          <JoeTableAction
            :actions="actions(row)"
            :has-permission="hasPermission"
            :max-visible="maxVisible"
            :more-text="$t('common.action.more')"
            align="center"
          />
        </template>
        <template #empty>
          <Button v-if="failed" type="link" @click="grid.query()">
            {{ $t('common.message.retryHint') }}
          </Button>
          <span v-else-if="!loadingRows">
            {{ $t('common.message.noMatches') }}
          </span>
        </template>
      </Grid>
    </div>
    <RestrictionDialog
      v-if="restriction"
      :row="restriction"
      @closed="restriction = undefined"
    />
  </div>
</template>
