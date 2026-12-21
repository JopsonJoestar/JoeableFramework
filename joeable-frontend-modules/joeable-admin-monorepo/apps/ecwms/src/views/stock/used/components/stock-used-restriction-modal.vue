<script setup lang="ts">
import type { StockRow } from '#/api/stock/item/model';
import type { StockRestriction } from '#/api/stock/used/model';

import { onBeforeUnmount, onMounted, ref, shallowRef } from 'vue';

import { useVbenModal } from '@vben/common-ui';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { formatDateTime } from '@joeable/core/utils/date-util';
import { JoeDictTag } from '@joeable/ui';

import { stockRestrictions } from '#/api/stock/used';
import { label } from '#/components/stock/stock-label';

const props = defineProps<{ row: StockRow }>();
const emit = defineEmits<{ closed: [] }>();
const rows = shallowRef<StockRestriction[]>([]);
const loading = ref(true);
const controller = new AbortController();
const [Dialog, modal] = useVbenModal({
  class: 'w-[880px] max-w-[96vw]',
  title: label('restrictions'),
  showConfirmButton: false,
  onClosed: () => emit('closed'),
});
const [Grid] = useVbenVxeGrid<StockRestriction>({
  gridClass: 'p-0',
  gridOptions: {
    height: 330,
    pagerConfig: { enabled: false },
    columns: [
      {
        field: 'kind',
        title: label('kind'),
        minWidth: 110,
        slots: { default: 'kind' },
      },
      { field: 'bizNo', title: label('bizNo'), minWidth: 209 },
      {
        field: 'reason',
        title: label('reason'),
        minWidth: 124,
        slots: { default: 'reason' },
      },
      { field: 'qty', title: label('qty'), minWidth: 130, align: 'right' },
      {
        field: 'time',
        title: label('eventTime'),
        minWidth: 174,
        slots: { default: 'time' },
      },
    ],
  },
});
onBeforeUnmount(() => controller.abort());
onMounted(async () => {
  modal.open();
  try {
    rows.value = await stockRestrictions(props.row, controller.signal);
  } finally {
    loading.value = false;
  }
});
</script>
<template>
  <Dialog>
    <p class="text-sm mb-3">
      {{ row.skuName }} · {{ row.wareBinCode }} · {{ row.qtyUnitName }}
    </p>
    <Grid :table-data="rows" :loading="loading">
      <template #kind="{ row: entry }">{{ label(entry.kind) }}</template>
      <template #reason="{ row: entry }">
        <JoeDictTag
          v-if="entry.reason"
          dict-code="LOCNER_FROZEN_TYPE"
          :code="entry.reason"
        />
      </template>
      <template #time="{ row: entry }">
        {{ formatDateTime(entry.time) }}
      </template>
    </Grid>
  </Dialog>
</template>
