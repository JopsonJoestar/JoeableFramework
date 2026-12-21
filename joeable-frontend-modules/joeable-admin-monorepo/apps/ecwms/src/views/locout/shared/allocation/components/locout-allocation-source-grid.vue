<script setup lang="ts">
import type { PlanSource } from '#/api/locout/job-task/model';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { InputNumber } from 'antdv-next';

import { numeric } from '../../document/locout-document-draft';
import { label } from '../../document/locout-document-fields';

const props = defineProps<{ rows: PlanSource[]; editable: boolean }>();
const emit = defineEmits<{ changed: [] }>();
function change(row: PlanSource, value: unknown) {
  const target = props.rows.find(
    (source) => source.stockItemId === row.stockItemId,
  );
  if (!target) return;
  target.qty =
    value === null || value === undefined ? undefined : String(value);
  emit('changed');
}
const [Grid] = useVbenVxeGrid<PlanSource>({
  gridClass: 'p-0',
  gridOptions: {
    height: 228,
    border: true,
    pagerConfig: { enabled: false },
    toolbarConfig: { enabled: false },
    rowConfig: { keyField: 'stockItemId' },
    columns: [
      ...[
        'wareBinCode',
        'palletNo',
        'batchNo',
        'availableQty',
        'expiryDate',
        'receiveTime',
        'stockOriginId',
      ].map((field) => ({
        field,
        title: label(field === 'availableQty' ? 'freeQty' : field),
        minWidth: field === 'receiveTime' ? 175 : 120,
      })),
      {
        field: 'qty',
        fixed: 'right',
        title: label('planQty'),
        width: 155,
        slots: { default: 'qty' },
      },
    ],
  },
});
</script>
<template>
  <Grid :table-data="props.rows">
    <template #qty="{ row }">
      <InputNumber
        v-if="editable"
        :aria-label="row.wareBinCode"
        :value="row.qty"
        :min="0"
        :max="row.availableQty"
        :precision="6"
        string-mode
        class="w-full"
        @update:value="(value) => change(row, value)"
      />
      <span v-else>{{ numeric(row.qty) }}</span>
    </template>
  </Grid>
</template>
