<script setup lang="ts">
import type { EchartsUIType } from '@vben/plugins/echarts';

import type { RentRow, RentSource, RentStep } from '#/api/cost/rent/model';

import { computed, onMounted, ref } from 'vue';

import {
  useVbenDrawer,
  VbenDescriptions,
  VbenDescriptionsItem,
} from '@vben/common-ui';
import { EchartsUI, useEcharts } from '@vben/plugins/echarts';
import { usePreferences } from '@vben/preferences';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { formatDateTime } from '@joeable/core/utils/date-util';
import { JoeDictTag } from '@joeable/ui';
import { Button, Tag } from 'antdv-next';

import { column, label, trend } from '../cost-rent-summary';

const props = defineProps<{ row: RentRow }>();
const emit = defineEmits<{ closed: [] }>();
const { row } = props;
const { basis } = row;
const { isMobile } = usePreferences();
const points = trend(row, basis?.events ?? []);
const peak = points.find(
  (point) => point.billable === Number(row.billablePeak),
);
const chart = ref<EchartsUIType>();
const { renderEcharts } = useEcharts(chart);
const focus = ref<string>();
const events = computed(() =>
  (basis?.events ?? [])
    .filter((event) => !focus.value || focus.value === event.stockEventId)
    .flatMap((event) =>
      event.movements.map((movement) => ({
        ...movement,
        stockEventId: event.stockEventId,
        bizNo: event.bizNo,
        businessTime: formatDateTime(event.businessTime),
        eventTime: formatDateTime(event.eventTime),
        physical: event.physical,
        billable: event.billable,
      })),
    ),
);
async function render() {
  const instance = await renderEcharts({
    legend: { top: 0 },
    grid: { left: 12, right: 24, top: 42, bottom: 8, containLabel: true },
    tooltip: { trigger: 'axis' },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: points.map((point) => point.label),
    },
    yAxis: { type: 'value', min: 0 },
    series: [
      {
        name: label('physical'),
        type: 'line',
        step: 'end',
        data: points.map((point) => point.physical),
        symbolSize: 7,
        color: '#3782ed',
      },
      {
        name: label('billable'),
        type: 'line',
        step: 'end',
        data: points.map((point) => point.billable),
        symbolSize: 7,
        color: '#059669',
      },
    ],
  });
  instance?.on('click', (event) => {
    focus.value = points[event.dataIndex]?.stockEventId;
  });
}
const [Drawer, drawer] = useVbenDrawer({
  title: `${row.rentDate} · ${row.rateName}`,
  class: 'w-full sm:w-[1080px] max-w-full',
  footer: false,
  contentClass: 'p-4',
  onClosed: () => emit('closed'),
  onOpened: render,
});
onMounted(() => drawer.open());
const [Sources] = useVbenVxeGrid<RentSource>({
  gridClass: 'p-0',
  gridOptions: {
    height: 260,
    pagerConfig: { enabled: false },
    toolbarConfig: { enabled: false },
    showOverflow: true,
    columns: [
      column('skuCode', 150),
      column('receiveTime', 180, 'received'),
      column('billableFrom', 150, 'start'),
      column('sourceUnit'),
      column('originalOpening', 142),
      column('convertedOpening', 135),
      column('originalClosing', 142),
      column('convertedClosing', 135),
      column('openingPallets', 155, 'before'),
      column('closingPallets', 155, 'after'),
      column('stockOriginId', 285),
      column('shipperId', 285),
    ],
  },
});
const [Events] = useVbenVxeGrid({
  gridClass: 'p-0',
  gridOptions: {
    height: 240,
    pagerConfig: { enabled: false },
    toolbarConfig: { enabled: false },
    showOverflow: true,
    columns: [
      column('businessTime', 175),
      column('bizNo', 218),
      column('changeType', 150, 'change'),
      column('convertedValue', 128),
      column('physical'),
      column('billable'),
      column('palletNo'),
      column('originalValue'),
      column('eventTime', 175),
      column('stockEventId', 285),
      column('stockOriginId', 285),
      column('stockEventItemId', 285),
    ],
  },
});
const [Steps] = useVbenVxeGrid<RentStep>({
  gridClass: 'p-0',
  gridOptions: {
    maxHeight: 250,
    pagerConfig: { enabled: false },
    toolbarConfig: { enabled: false },
    columns: [
      column('start'),
      column('end'),
      column('value'),
      column('price'),
      column('amount'),
    ],
  },
});
</script>
<template>
  <Drawer>
    <div v-if="basis" class="space-y-4">
      <VbenDescriptions bordered :column="isMobile ? 1 : 3">
        <VbenDescriptionsItem :label="label('contract')">
          {{ basis.contractNo }} V{{ basis.contractRevision }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('rentMethod')">
          <JoeDictTag dict-code="RENT_METHOD" :code="row.rentMethod" />
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('costBasis')">
          <JoeDictTag dict-code="COST_BASIS" :code="row.costBasis" />
          {{ row.costUnit }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('openingValue')">
          {{ row.openingValue }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('closingValue')">
          {{ row.closingValue }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('peakValue')">
          {{ row.peakValue }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('billableClosing')">
          {{ row.billableClosing }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('occupiedValue')">
          {{ row.occupiedValue }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('billablePeak')">
          {{ row.billablePeak }} · {{ peak?.label }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('timeZone')">
          {{ row.timeZone }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('cutoffTime')">
          {{ formatDateTime(row.cutoffTime) }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('freeDays')">
          <JoeDictTag dict-code="RENT_START" :code="basis.rentStart" />
          {{ basis.freeDays }}
        </VbenDescriptionsItem>
      </VbenDescriptions>
      <div class="flex flex-wrap items-center justify-between gap-2">
        <h3 class="font-semibold">{{ label('trend') }}</h3>
        <span class="text-muted-foreground text-sm">{{
          label('trendHint')
        }}</span>
      </div>
      <EchartsUI ref="chart" height="240px" />
      <h3 class="font-semibold">
        {{ label('events') }}
        <Button v-if="focus" type="link" @click="focus = undefined">
          {{ label('allEvents') }}
        </Button>
      </h3>
      <Events :table-data="events">
        <template #change="{ row: line }">
          <JoeDictTag dict-code="STOCK_CHANGE" :code="line.changeType" />
        </template>
      </Events>
      <h3 class="font-semibold">{{ label('sources') }}</h3>
      <Sources :table-data="basis.sources">
        <template #received="{ row: source }">
          {{ formatDateTime(source.receiveTime) }}
        </template>
        <template #start="{ row: source }">
          {{ source.billableFrom }}
          <Tag v-if="source.billableFrom > row.rentDate" color="green">
            {{ label('free') }}
          </Tag>
        </template>
        <template #before="{ row: source }">
          {{ source.openingPallets?.join(' · ') }}
        </template>
        <template #after="{ row: source }">
          {{ source.closingPallets?.join(' · ') }}
        </template>
      </Sources>
      <h3 class="font-semibold">{{ label('pricing') }}</h3>
      <VbenDescriptions bordered :column="isMobile ? 1 : 3">
        <VbenDescriptionsItem :label="label('rateName')">
          {{ basis.rateNo }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('formula')">
          <JoeDictTag dict-code="COST_FORMULA" :code="basis.formulaCode" />
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('costValue')">
          {{ row.costValue }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('pricingValue')">
          {{ basis.pricingValue ?? '—' }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('rawAmount')">
          {{ basis.rawAmount ?? '—' }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('minimumAmount')">
          {{ basis.minimumAmount ?? '—' }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('minimumAdded')">
          {{ basis.minimumAdded ?? '—' }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('amount')">
          {{ row.amount ?? '—' }} {{ row.currencyCode }}
        </VbenDescriptionsItem>
      </VbenDescriptions>
      <p v-if="row.periodPricing" class="text-muted-foreground text-sm">
        {{ label('periodTip') }}
      </p>
      <Steps v-if="basis.steps?.length" :table-data="basis.steps" />
    </div>
  </Drawer>
</template>
