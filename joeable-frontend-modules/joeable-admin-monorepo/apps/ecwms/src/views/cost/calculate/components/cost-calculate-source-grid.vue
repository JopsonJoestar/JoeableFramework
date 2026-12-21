<script setup lang="ts">
import type { CalculateSource } from '#/api/cost/calculate/model';

import { computed, ref } from 'vue';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { JoeDictTag } from '@joeable/ui';
import { Tabs, Tag } from 'antdv-next';

import { column, label } from '../../shared/billing/cost-billing-fields';
import { basisCounts, unmatched } from '../cost-calculate-preview';

const props = defineProps<{ rows: CalculateSource[] }>();
const active = ref('sourceCount');
const counts = computed(() => basisCounts(props.rows));
const groups = computed(() => [
  { key: 'sourceCount', rows: props.rows },
  { key: 'unmatched', rows: props.rows.filter((row) => unmatched(row)) },
  { key: 'pending', rows: props.rows.filter((row) => row.pending) },
]);
const tabs = computed(() =>
  groups.value.map(({ key, rows }) => ({
    key,
    label: `${label(key)} (${rows.length})`,
  })),
);
const visible = computed(
  () => groups.value.find((g) => g.key === active.value)?.rows ?? [],
);
const [Sources] = useVbenVxeGrid<CalculateSource>({
  gridClass: 'p-0',
  gridOptions: {
    height: 280,
    toolbarConfig: { enabled: false },
    pagerConfig: { enabled: false },
    columns: [
      column('businessNode', 130, 'node'),
      column('matched', 230, 'matched'),
      column('locJobNo', 215),
      column('locoutLoadNo', 215),
      column('skuCode'),
      column('qty', 110),
      column('qtyUnit', 95),
      column('businessTime', 190),
      column('eventId', 250),
    ],
  },
});
</script>
<template>
  <div class="space-y-3">
    <div v-if="counts.length" class="flex flex-wrap gap-3">
      <div
        v-for="group in counts"
        :key="group.businessNode"
        class="rounded-md border px-3 py-2"
      >
        <JoeDictTag :code="group.businessNode" dict-code="COST_NODE" />
        {{ label('jobCount') }} {{ group.jobs }} · {{ label('eventCount') }}
        {{ group.events }}
      </div>
    </div>
    <Tabs v-model:active-key="active" :items="tabs" size="small" />
    <div class="text-muted-foreground text-sm">
      {{ label('unmatchedHint') }}
    </div>
    <Sources :table-data="visible">
      <template #node="{ row }">
        <JoeDictTag :code="row.businessNode" dict-code="COST_NODE" />
      </template>
      <template #matched="{ row }">
        <span v-if="row.error" class="text-destructive">{{ row.error }}</span>
        <Tag v-if="unmatched(row)">{{ label('unmatched') }}</Tag>
        <Tag v-if="row.pending" color="orange">{{ label('pending') }}</Tag>
        <JoeDictTag
          v-for="code in row.matched"
          :key="code"
          :code="code"
          dict-code="COST_RATE_CODE"
        />
      </template>
    </Sources>
  </div>
</template>
