<script setup lang="ts">
import type { Calculation, PriceRate, PriceStep } from '../cost-bill-evidence';

import type { BillTrace } from '#/api/cost/bill/model';

import { computed, onMounted } from 'vue';

import {
  useVbenDrawer,
  VbenDescriptions,
  VbenDescriptionsItem,
} from '@vben/common-ui';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { JoeDictTag } from '@joeable/ui';

import { column, label } from '../../shared/billing/cost-billing-fields';
import { measuredFacts, readSnapshot } from '../cost-bill-evidence';

const props = defineProps<{ trace: BillTrace }>();
const emit = defineEmits<{ closed: [] }>();
const calculation = computed(
  () => readSnapshot(props.trace.calculationJson) as Calculation | undefined,
);
const price = computed(() => calculation.value?.pricing ?? calculation.value);
const rate = computed(
  () => readSnapshot(props.trace.costRateJson) as PriceRate | undefined,
);
const facts = computed(() => measuredFacts(props.trace.sourceJson));
const priceFields = [
  'rawAmount',
  'minimumAdded',
  'agreedAmount',
  'amount',
] as const;
const adjustmentFields = [
  'previous',
  'difference',
  'revised',
  'reason',
] as const;
const options = {
  maxHeight: 250,
  toolbarConfig: { enabled: false },
  pagerConfig: { enabled: false },
};
const [Steps] = useVbenVxeGrid<PriceStep>({
  gridClass: 'p-0',
  gridOptions: {
    ...options,
    columns: [
      column('start', 105),
      column('end', 105, 'end'),
      column('value', 122),
      column('price', 115),
      column('amount', 130),
    ],
  },
});
const [Facts] = useVbenVxeGrid({
  gridClass: 'p-0',
  gridOptions: {
    ...options,
    columns: [
      column('businessTime', 180),
      column('costValue'),
      ...(facts.value.some((f) => f.eventId)
        ? [
            column('skuCode'),
            column('qty'),
            column('qtyUnit', 95),
            column('locJobNo', 195),
            column('locoutLoadNo', 195),
            column('eventId', 240),
          ]
        : [column('revisionNo', 95)]),
    ],
  },
});
const [Drawer, drawer] = useVbenDrawer({
  title: label('trace'),
  class: 'w-full md:w-[760px]',
  footer: false,
  onClosed: () => emit('closed'),
});
const sections: (keyof BillTrace)[] = [
  'calculationJson',
  'itemRateRangeJson',
  'sourceJson',
  'contractSnapshot',
  'costRateJson',
  'costRateRangeJson',
];
onMounted(() => drawer.open());
</script>
<template>
  <Drawer>
    <VbenDescriptions
      class="mb-4"
      :column="{ xs: 1, sm: 2, md: 2, lg: 2, xl: 2, xxl: 2 }"
    >
      <template v-if="rate">
        <VbenDescriptionsItem :label="label('rateName')">
          <div>{{ rate.rateName }}</div>
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('formulaCode')">
          <JoeDictTag dict-code="COST_FORMULA" :code="rate.formulaCode" />
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('costBasis')">
          <JoeDictTag dict-code="COST_BASIS" :code="rate.costBasis" />
          {{ rate.costUnit }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('chargeScope')">
          <JoeDictTag dict-code="CHARGE_SCOPE" :code="rate.chargeScope" />
        </VbenDescriptionsItem>
      </template>
      <template v-for="k in priceFields" :key="k">
        <VbenDescriptionsItem v-if="price?.[k] != null" :label="label(k)">
          <div>{{ price[k] }} {{ rate?.currencyCode }}</div>
        </VbenDescriptionsItem>
      </template>
      <template v-for="k in adjustmentFields" :key="k">
        <VbenDescriptionsItem
          v-if="calculation?.[k] != null"
          :label="label(k === 'previous' ? 'priorAmount' : k)"
        >
          <div>{{ calculation[k] }}</div>
        </VbenDescriptionsItem>
      </template>
    </VbenDescriptions>
    <section v-if="price?.steps?.length" class="mb-4">
      <h3 class="mb-2 font-medium">{{ label('itemRateRangeJson') }}</h3>
      <Steps :table-data="price.steps">
        <template #end="{ row }">{{ row.end ?? '∞' }}</template>
      </Steps>
    </section>
    <section v-if="facts.length" class="mb-4">
      <h3 class="mb-2 font-medium">{{ label('sourceJson') }}</h3>
      <Facts :table-data="facts" />
    </section>
    <template v-for="key in sections" :key="key">
      <details v-if="props.trace[key]" class="mb-3 rounded-md border">
        <summary class="cursor-pointer p-3 font-medium">
          {{ label(key) }}
        </summary>
        <pre
          class="bg-muted/40 overflow-auto whitespace-pre-wrap break-all p-3 text-xs leading-6"
          >{{ props.trace[key] }}</pre>
      </details>
    </template>
  </Drawer>
</template>
