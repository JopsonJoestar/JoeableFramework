<script setup lang="ts">
import type { LocoutJobTaskItemRow } from '#/api/locout/job-task/model';

import { computed, reactive, ref, shallowRef, watch } from 'vue';
import { useRoute } from 'vue-router';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { usePageQuery } from '@joeable/core/hooks/use-page-query';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { JoeDictTag } from '@joeable/ui';
import { Button, Checkbox, message } from 'antdv-next';

import { taskPage } from '#/api/locout/job-task';
import { pendingField } from '#/components/dashboard/pending-task-field';

import {
  dictionary,
  label,
  partner,
  text,
  warehouse,
} from '../../shared/document/locout-document-fields';
import { eligible } from '../locout-job-task-selection';
import PlanDialog from './locout-job-task-plan-modal.vue';

const props = defineProps<{ jobId?: string; warehouseId?: string }>();
const emit = defineEmits<{ changed: [] }>();
const route = useRoute();
const initial =
  route.query.pending === 'ALLOCATE'
    ? String(route.query.warehouseId ?? '')
    : undefined;
const prefix = 'Ecwms:Locout:JobTask:';
const { hasPermission } = useSysRights();
const selected = reactive(new Map<string, LocoutJobTaskItemRow>());
const current = shallowRef<LocoutJobTaskItemRow[]>([]);
const expanded = ref<{ selected: LocoutJobTaskItemRow[]; cancel: boolean }>();
const selectable = computed(() =>
  current.value.filter((row) => eligible(row, false) || eligible(row, true)),
);
const selectedHere = computed(
  () =>
    selectable.value.filter((r) => selected.has(r.locoutJobTaskItemId)).length,
);
function toggle(lines: LocoutJobTaskItemRow[], check: boolean) {
  if (check) {
    const warehouses = new Set(
      [...selected.values(), ...lines].map((r) => r.warehouseId),
    );
    if (warehouses.size > 1) {
      message.warning(label('sameWarehouse'));
      return;
    }
  }
  for (const row of lines) {
    if (check) selected.set(row.locoutJobTaskItemId, row);
    else selected.delete(row.locoutJobTaskItemId);
  }
}
function open(cancel: boolean) {
  const rows = [...selected.values()];
  if (rows.length === 0 || rows.some((row) => !eligible(row, cancel))) {
    message.warning(label(cancel ? 'cancelHint' : 'planHint'));
    return;
  }
  expanded.value = { selected: rows, cancel };
}
const { appliedFilters, loadingRows, failed, proxyConfig, gridClass } =
  usePageQuery(async (page, filters: Record<string, unknown>, signal) => {
    const result = await taskPage(
      {
        ...filters,
        ...(props.jobId
          ? { locoutJobId: props.jobId, warehouseId: props.warehouseId }
          : {}),
        page: page.currentPage,
        pageSize: page.pageSize,
      },
      signal,
    );
    if (!signal.aborted) current.value = result.items ?? [];
    return result;
  });
const [Grid, grid] = useVbenVxeGrid<LocoutJobTaskItemRow>({
  gridClass,
  formOptions: {
    showCollapseButton: !props.jobId,
    handleValuesChange(_values, changed) {
      if (changed.includes('warehouseId')) selected.clear();
    },
    schema: props.jobId
      ? [text('skuKeyword'), dictionary('locoutStatus', 'LOCOUT_STATUS')]
      : [
          { ...warehouse(), defaultValue: initial },
          pendingField(
            ['ALLOCATE'],
            'pending',
            initial ? 'ALLOCATE' : undefined,
          ),
          partner('entrusterId', 'ENTRUSTER'),
          text('skuKeyword'),
          dictionary('locoutStatus', 'LOCOUT_STATUS'),
          text('locoutJobNo', 80),
          partner('shipperId', 'SHIPPER'),
          text('batchNo', 50),
          text('palletNo', 50),
        ],
  },
  gridOptions: {
    height: 'auto',
    rowConfig: { keyField: 'locoutJobTaskItemId', isHover: true },
    pagerConfig: {
      enabled: true,
      pageSize: 20,
      pageSizes: [10, 20, 50, 100, 200],
      pagerCount: 5,
    },
    toolbarConfig: { custom: true },
    proxyConfig: proxyConfig((): Record<string, unknown> =>
      grid.formApi.getLatestSubmissionValues(),
    ),
    columns: [
      {
        field: 'selection',
        width: 44,
        fixed: 'left',
        slots: { header: 'selectAll', default: 'select' },
      },
      {
        field: 'locoutJobNo',
        title: label('locoutJobNo'),
        minWidth: 224,
        visible: !props.jobId,
      },
      {
        field: 'skuCode',
        title: label('skuId'),
        minWidth: 172,
        align: 'left',
        slots: { default: 'sku' },
      },
      {
        field: 'locoutStatus',
        title: label('locoutStatus'),
        width: 125,
        slots: { default: 'status' },
      },
      { field: 'shipperName', title: label('shipperId'), minWidth: 140 },
      ...[
        'taskQty',
        'planQty',
        'pickQty',
        'reviewQty',
        'loadQty',
        'qtyUnit',
        'palletNo',
        'batchNo',
        'productionDate',
        'expiryDate',
        'taskPiece',
        'pieceUnit',
        'taskGrossWeight',
        'weightUnit',
        'taskVolume',
        'volumeUnit',
        'planTime',
      ].map((field) => ({
        field,
        title: label(field),
        minWidth: field === 'planTime' ? 177 : 128,
      })),
    ],
    cellConfig: { height: 56 },
  },
});
watch(loadingRows, (v) => {
  grid.setLoading(v);
  if (v) current.value = [];
});
watch(
  () => appliedFilters.value?.warehouseId,
  () => selected.clear(),
);
function changed() {
  selected.clear();
  void grid.query();
  emit('changed');
}
</script>
<template>
  <div class="@container flex h-full min-h-0 flex-col">
    <div class="card-box mb-2 flex flex-wrap items-center gap-2 p-2">
      <Button
        v-if="
          hasPermission(`${prefix}PlanPreview`) &&
          hasPermission(`${prefix}Plan`)
        "
        type="primary"
        :disabled="!selected.size"
        @click="open(false)"
      >
        {{ label('plan') }}
      </Button>
      <Button
        v-if="hasPermission(`${prefix}CancelPlan`)"
        :disabled="!selected.size"
        @click="open(true)"
      >
        {{ label('cancelPlan') }}
      </Button>
      <span>{{ $t('warehouse.selected', { count: selected.size }) }}</span>
      <Button v-if="selected.size" type="link" @click="selected.clear()">
        {{ $t('common.action.clear') }}
      </Button>
    </div>
    <div class="min-h-0 flex-1">
      <Grid>
        <template #selectAll>
          <Checkbox
            :aria-label="label('selectPage')"
            :disabled="loadingRows || !selectable.length"
            :checked="!!selectable.length && selectedHere === selectable.length"
            :indeterminate="
              selectedHere > 0 && selectedHere < selectable.length
            "
            @update:checked="(v) => toggle(selectable, v)"
          />
        </template>
        <template #select="{ row }">
          <Checkbox
            :aria-label="row.skuCode"
            :disabled="!eligible(row, false) && !eligible(row, true)"
            :checked="selected.has(row.locoutJobTaskItemId)"
            @update:checked="(v) => toggle([row], v)"
          />
        </template>
        <template #sku="{ row }">
          <div class="truncate font-medium">{{ row.skuName }}</div>
          <div class="truncate text-xs text-muted-foreground">
            {{ row.skuCode }}
          </div>
        </template>
        <template #status="{ row }">
          <JoeDictTag dict-code="LOCOUT_STATUS" :code="row.locoutStatus" />
        </template>
        <template #empty>
          <Button v-if="failed" type="link" @click="grid.query()">
            {{ $t('common.message.retryHint') }}
          </Button>
          <span v-else-if="!loadingRows">{{
            $t('common.message.noMatches')
          }}</span>
        </template>
      </Grid>
    </div>
    <PlanDialog
      v-if="expanded"
      v-bind="expanded"
      @changed="changed"
      @closed="expanded = undefined"
    />
  </div>
</template>
