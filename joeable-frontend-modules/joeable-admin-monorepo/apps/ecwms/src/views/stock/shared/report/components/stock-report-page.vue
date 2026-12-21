<script setup lang="ts">
import type { Drill, Report } from '#/api/stock/shared/report/model';

import { computed, ref, watch } from 'vue';
import { useRoute } from 'vue-router';

import { Page } from '@vben/common-ui';

import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { Button } from 'antdv-next';

import { t } from '../stock-report-fields';
import ReportGrid from './stock-report-grid.vue';

const props = defineProps<{ report: Report }>();
const route = useRoute();
const { hasPermission } = useSysRights();
const stack = ref<Drill[]>([]);
const initial = ref<Drill['filters']>();
const active = computed(() => stack.value.at(-1));
const canTrace = hasPermission(`Ecwms:Stock:${props.report}:Details`);
function fromStock() {
  const { warehouseId, stockOriginId } = route.query;
  if (typeof warehouseId === 'string' && !stockOriginId) {
    stack.value = [];
    initial.value = Object.fromEntries(
      Object.entries(route.query).filter(
        ([key, value]) =>
          [
            'cutoff',
            'endDate',
            'entrusterId',
            'exactExpiry',
            'expiryStatus',
            'pieceUnit',
            'qcStatus',
            'qtyUnit',
            'shipperId',
            'sku',
            'skuId',
            'startDate',
            'volumeUnit',
            'warehouseId',
            'warningDays',
            'weightUnit',
          ].includes(key) && typeof value === 'string',
      ),
    ) as Drill['filters'];
  } else initial.value = undefined;
  if (
    canTrace &&
    typeof warehouseId === 'string' &&
    typeof stockOriginId === 'string'
  ) {
    stack.value = [
      {
        report: props.report,
        filters: { warehouseId, stockOriginId },
        title: t('source'),
      },
    ];
  }
}
watch(
  () => route.fullPath,
  () => {
    if (route.path === `/stock/${props.report.toLowerCase()}`) fromStock();
  },
  { immediate: true },
);
</script>
<template>
  <Page auto-content-height>
    <div class="flex h-full min-w-0 flex-col gap-2">
      <div
        v-if="active"
        class="flex flex-wrap items-center gap-3 rounded-md bg-card px-3 py-2"
      >
        <Button @click="stack.pop()">← {{ t('back') }}</Button>
        <strong>{{ t(active.report) }} · {{ active.title }}</strong>
      </div>
      <KeepAlive :max="4">
        <ReportGrid
          :key="JSON.stringify(active ?? initial) || report"
          :initial="active ? undefined : initial"
          :report="active?.report ?? report"
          :trace="active?.filters"
          @open="stack.push($event)"
        />
      </KeepAlive>
    </div>
  </Page>
</template>
