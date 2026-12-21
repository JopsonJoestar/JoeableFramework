<script setup lang="ts">
import type { RateRow, Simulation } from '#/api/cost/rate/model';

import { onMounted, shallowRef } from 'vue';

import {
  useVbenModal,
  VbenDescriptions,
  VbenDescriptionsItem,
} from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { $t } from '@joeable/core/locales';

import { simulateRate } from '#/api/cost/rate';

import { label, numberField } from '../../shared/terms/cost-term-fields';
const props = defineProps<{ row: RateRow }>();
const emit = defineEmits<{ closed: [] }>();
const quote = shallowRef<Simulation>();
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  schema: [{ ...numberField('value'), defaultValue: 1 }],
  handleValuesChange() {
    quote.value = undefined;
  },
});
const [Grid] = useVbenVxeGrid({
  gridClass: 'p-0',
  gridOptions: {
    height: 180,
    pagerConfig: { enabled: false },
    toolbarConfig: { enabled: false },
    columns: ['start', 'end', 'value', 'price', 'amount'].map((field) => ({
      field,
      title: label(field),
      minWidth: 108,
    })),
  },
});
const [Modal, modal] = useVbenModal({
  class: 'w-[760px] max-w-[96vw]',
  title: label('trial'),
  confirmText: label('calculate'),
  cancelText: $t('common.action.close'),
  onClosed: () => emit('closed'),
  async onConfirm() {
    const { valid } = await form.validate();
    if (!valid) return;
    modal.lock();
    try {
      const { value } = await form.getValues();
      quote.value = await simulateRate(props.row, value);
    } finally {
      modal.unlock();
    }
  },
});
onMounted(() => modal.open());
</script>
<template>
  <Modal>
    <h3 class="mb-4 font-semibold">{{ row.rateName }} · {{ row.rateNo }}</h3>
    <Form />
    <template v-if="quote">
      <Grid :table-data="quote.steps" />
      <VbenDescriptions class="mt-4" :column="1">
        <VbenDescriptionsItem :label="label('rawAmount')">
          {{ quote.rawAmount }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('minimumAdded')">
          {{ quote.minimumAdded }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="label('finalAmount')">
          <strong class="text-primary">
            {{ quote.amount }} · {{ row.currencyCode }}
          </strong>
        </VbenDescriptionsItem>
      </VbenDescriptions>
    </template>
  </Modal>
</template>
