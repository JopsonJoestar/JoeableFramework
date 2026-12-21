<script setup lang="ts">
import type { StockFilter, StockRow } from '#/api/stock';

import { computed, onBeforeUnmount, ref, shallowRef, watch } from 'vue';

import { useVbenModal } from '@vben/common-ui';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { usePageQuery } from '@joeable/core/hooks/use-page-query';
import { $t } from '@joeable/core/locales';
import { JoeDictTag } from '@joeable/ui';
import { Button, Checkbox } from 'antdv-next';

import { stockPage } from '#/api/stock';

import { label } from '../item/fields';

const props = defineProps<{
  disabled?: boolean;
  stockItemId?: string;
  value?: StockRow[];
  warehouseId?: string;
}>();
const emit = defineEmits<{ 'update:value': [rows: StockRow[]] }>();
const selected = ref(new Map<string, StockRow>());
const current = shallowRef<StockRow[]>([]);
const loaded = ref(false);
const { failed, loadingRows, proxyConfig, gridClass } = usePageQuery(
  async (page, filters: StockFilter, signal) => {
    current.value = [];
    const result = await stockPage(
      'details',
      {
        ...filters,
        warehouseId: props.warehouseId,
        page: page.currentPage,
        pageSize: page.pageSize,
        stockStage: 'STORED',
      },
      signal,
    );
    signal.throwIfAborted();
    current.value = result.items ?? [];
    return result;
  },
);
function canSelect(row: StockRow) {
  return Boolean(row.stockItemId) && Number(row.freeQty) > 0;
}
function select(row: StockRow, enabled: boolean) {
  if (!row.stockItemId || !canSelect(row)) return;
  if (enabled) selected.value.set(row.stockItemId, row);
  else selected.value.delete(row.stockItemId);
}
const unavailable = computed(() => loadingRows.value || failed.value);
const selectable = computed(() => current.value.filter(canSelect));
const all = computed(
  () =>
    selectable.value.length > 0 &&
    selectable.value.every((row) => selected.value.has(row.stockItemId ?? '')),
);
function selectPage() {
  if (unavailable.value) return;
  const checked = !all.value;
  for (const row of selectable.value) select(row, checked);
}
const [Grid, grid] = useVbenVxeGrid<StockRow>({
  gridClass,
  formOptions: {
    schema: [
      'keyword',
      'owner',
      'batchNo',
      'palletNo',
      'wareBinCode',
      'client',
      'qcStatus',
    ].map((fieldName) => ({
      fieldName,
      label: label(fieldName),
      component: fieldName === 'qcStatus' ? 'JoeDictSelect' : 'Input',
      componentProps:
        fieldName === 'qcStatus'
          ? { allowClear: true, dictCode: 'QC_STATUS' }
          : { allowClear: true },
    })),
  },
  gridOptions: {
    height: 'auto',
    rowConfig: { keyField: 'stockItemId', isHover: true },
    pagerConfig: { enabled: true, pageSize: 20, pageSizes: [10, 20, 50, 100] },
    columns: [
      { width: 46, slots: { default: 'select' }, fixed: 'left' },
      {
        field: 'skuName',
        title: label('skuName'),
        minWidth: 180,
        slots: { default: 'sku' },
      },
      { field: 'wareBinCode', title: label('wareBinCode'), minWidth: 130 },
      {
        field: 'freeQty',
        title: label('available'),
        minWidth: 140,
        slots: { default: 'free' },
      },
      {
        field: 'qcStatus',
        title: label('qcStatus'),
        minWidth: 105,
        slots: { default: 'quality' },
      },
      ...[
        'palletNo',
        'batchNo',
        'shipperName',
        'entrusterName',
        'stockQty',
        'usedQty',
        'frozenQty',
        'stockOriginId',
      ].map((field) => ({ field, title: label(field), minWidth: 150 })),
    ],
    cellConfig: { height: 54 },
    proxyConfig: {
      ...proxyConfig((): StockFilter =>
        grid.formApi.getLatestSubmissionValues(),
      ),
      autoLoad: false,
    },
  },
});
watch(loadingRows, (busy) => grid.setLoading(busy));
const [Dialog, modal] = useVbenModal({
  class: 'w-[1180px] max-w-[96vw]',
  title: label('selectStock'),
  onOpened() {
    loaded.value = true;
    void grid.query();
  },
  onClosed() {
    loaded.value = false;
  },
  onConfirm() {
    if (unavailable.value || !loaded.value) return;
    emit('update:value', [...selected.value.values()]);
    void modal.close();
  },
});
function open() {
  selected.value.clear();
  for (const row of props.value ?? []) select(row, true);
  modal.open();
}
let pending: AbortController | undefined;
onBeforeUnmount(() => pending?.abort());
watch(
  () => [props.warehouseId, props.stockItemId] as const,
  async ([warehouseId, stockItemId]) => {
    pending?.abort();
    selected.value.clear();
    current.value = [];
    if (loaded.value) void modal.close();
    if (!warehouseId || !stockItemId || props.disabled) return;
    pending = new AbortController();
    const { signal } = pending;
    const result = await stockPage(
      'details',
      { warehouseId, stockItemId, page: 1, pageSize: 1, stockStage: 'STORED' },
      signal,
    );
    if (!signal.aborted && result.items?.some(canSelect))
      emit('update:value', result.items);
  },
  { immediate: true },
);
</script>

<template>
  <Button type="primary" :disabled="disabled || !warehouseId" @click="open">
    {{ label('selectStock') }}
  </Button>
  <Dialog :confirm-disabled="!loaded || unavailable">
    <div class="flex h-[70vh] min-h-0 flex-col gap-2">
      <div class="flex items-center gap-3 flex-wrap">
        <Button
          size="small"
          :disabled="unavailable || !selectable.length"
          @click="selectPage"
        >
          {{ label(all ? 'clearPage' : 'selectPage') }}
        </Button>
        <Button size="small" @click="selected.clear()">
          {{ $t('stock.clearSelection') }}
        </Button>
        <span>{{ $t('stock.selected', { count: selected.size }) }}</span>
      </div>
      <div class="min-h-0 flex-1">
        <Grid>
          <template #empty>
            <Button v-if="failed" type="link" @click="grid.query()">
              {{ $t('common.message.retryHint') }}
            </Button>
            <span v-else-if="!loadingRows">{{
              $t('common.message.noMatches')
            }}</span>
          </template>
          <template #select="{ row }">
            <Checkbox
              :disabled="unavailable || !canSelect(row)"
              :aria-label="row.skuCode"
              :checked="selected.has(row.stockItemId ?? '')"
              @update:checked="(val) => select(row, Boolean(val))"
            />
          </template>
          <template #sku="{ row }">
            <div>{{ row.skuName }}</div>
            <div class="text-xs text-muted-foreground">
              {{ row.skuCode }}
            </div>
          </template>
          <template #free="{ row }">
            {{ row.freeQty }} {{ row.qtyUnitName }}
          </template>
          <template #quality="{ row }">
            <JoeDictTag dict-code="QC_STATUS" :code="row.qcStatus" />
          </template>
        </Grid>
      </div>
    </div>
  </Dialog>
</template>
