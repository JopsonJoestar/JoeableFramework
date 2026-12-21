<script setup lang="ts">
import type { AnalysisRow } from '#/api/analysis/shared/query/model';

import { computed, watch } from 'vue';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';

import { format, t } from './analysis-metrics';

const props = defineProps<{
  rows: AnalysisRow[];
  fields: string[];
  actions?: boolean;
}>();
const columns = computed(() => [
  ...props.fields.map((field) => ({
    field,
    title: t(field),
    minWidth: field === 'label' ? 175 : 128,
    formatter: ({ row }: { row: AnalysisRow }) => format(row, field),
  })),
  ...(props.actions
    ? [{ title: t('detail'), minWidth: 140, slots: { default: 'action' } }]
    : []),
]);
const [Grid, api] = useVbenVxeGrid({
  gridOptions: {
    columns: columns.value,
    data: props.rows,
    pagerConfig: { enabled: false },
    maxHeight: 460,
    showOverflow: true,
    toolbarConfig: { enabled: false },
  },
});
watch([columns, () => props.rows], () =>
  api.setGridOptions({ data: props.rows, columns: columns.value }),
);
</script>
<template>
  <Grid>
    <template #action="{ row }"><slot :row="row"></slot></template>
  </Grid>
</template>
