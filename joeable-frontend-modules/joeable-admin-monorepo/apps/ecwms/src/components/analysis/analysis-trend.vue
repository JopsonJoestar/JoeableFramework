<script setup lang="ts">
import type {
  AnalysisResult,
  AnalysisRow,
} from '#/api/analysis/shared/query/model';

import { computed, ref } from 'vue';
import { useRouter } from 'vue-router';

import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { Select } from 'antdv-next';

import Chart from './analysis-chart.vue';
import Grid from './analysis-grid.vue';
import { flow, reportQuery, t, trendRows, unitLabel } from './analysis-metrics';
const props = defineProps<{
  data: AnalysisResult;
  inventory?: boolean;
  group?: string;
  client?: string;
  metric?: string;
  workspace?: boolean;
}>();
const { hasPermission } = useSysRights();
const router = useRouter();
const unit = ref<string>();
const units = computed(() => [
  ...new Set(props.data.items.map((r) => r.unit ?? '')),
]);
const fields = computed(() =>
  props.inventory
    ? ['closing', 'inbound', 'outbound']
    : ['inbound', 'outbound'].filter(
        (k) =>
          !props.workspace ||
          hasPermission(
            `Ecwms:Stock:${k === 'inbound' ? 'Inbound' : 'Outbound'}:Totals`,
          ),
      ),
);
const rows = computed(() => {
  const selected =
    units.value.find((u) => u === unit.value) ?? units.value[0] ?? '';
  return props.group === 'WEEK' || props.group === 'MONTH'
    ? props.data.items.filter((r) => r.unit === selected)
    : trendRows(props.data, selected, props.inventory);
});
function unitField() {
  switch (props.metric) {
    case 'VOLUME': {
      return 'volumeUnit';
    }
    case 'GROSS':
    case 'NET': {
      return 'weightUnit';
    }
    case 'PIECE': {
      return 'pieceUnit';
    }
    default: {
      return 'qtyUnit';
    }
  }
}
function point(row: AnalysisRow, key: string) {
  if (!row.label || row.label.length !== 10 || key === 'closing') return;
  const target = key === 'inbound' ? 'Inbound' : 'Outbound';
  if (hasPermission(`Ecwms:Stock:${target}:Page`))
    void router.push({
      path: `/stock/${key}`,
      query: {
        ...reportQuery(props.data, { entrusterId: props.client }),
        ...(row.unit ? { [unitField()]: row.unit } : {}),
        startDate: row.label,
        endDate: row.label,
      },
    });
}
</script>
<template>
  <div v-if="units.length" class="min-w-0">
    <Select
      v-if="units.length > 1"
      class="min-w-28"
      :value="unit ?? units[0]"
      :options="
        units.map((value) => ({
          value,
          label: unitLabel(
            data.items.find((r) => r.unit === value) ?? { unit: value },
          ),
        }))
      "
      @change="(v) => (unit = String(v))"
    />
    <Chart :rows="rows" :fields="fields" @point="point" />
    <details>
      <summary class="text-muted-foreground cursor-pointer py-2">
        {{ t('table') }}
      </summary>
      <Grid :fields="['label', ...(inventory ? flow : fields)]" :rows="rows" />
    </details>
  </div>
  <p v-else class="text-muted-foreground py-8 text-center">{{ t('empty') }}</p>
</template>
