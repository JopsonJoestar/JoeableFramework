<script setup lang="ts">
import type { PickRow } from '#/api/locout/execution';
import type { PlanSource } from '#/api/locout/job-task';

import { onScopeDispose, ref, shallowRef } from 'vue';

import { useVbenModal } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { $t } from '@joeable/core/locales';
import { message } from 'antdv-next';

import { reallocate, sources } from '#/api/locout/job-task';
import { scaled, submissionKey } from '#/views/locin/operations/measure';

import { label, text } from '../order/components/fields';
import { selectSources } from './selection';
import SourceGrid from './source-grid.vue';

const emit = defineEmits<{ success: [] }>();
const row = shallowRef<PickRow>();
const rows = ref<PlanSource[]>([]);
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  schema: [{ ...text('adjustReason', 255), rules: 'required' }],
});
let pending: AbortController | undefined;
const keyFor = submissionKey();
const [Dialog, modal] = useVbenModal({
  title: label('reallocate'),
  class: 'w-[1020px] max-w-[96vw]',
  onClosed() {
    pending?.abort();
    row.value = undefined;
    rows.value = [];
  },
  async onConfirm() {
    const old = row.value;
    const validation = await form.validate();
    if (!old || !validation.valid) return;
    const values = await form.getValues();
    const stocks = selectSources(rows.value);
    if (
      stocks.length === 0 ||
      stocks.reduce((n, s) => n + scaled(s.qty), 0n) !== scaled(old.planQty)
    ) {
      message.warning(label('fullRequired'));
      return;
    }
    const data = {
      locoutJobPickItemId: old.locoutJobPickItemId,
      version: old.version,
      adjustReason: values.adjustReason as string,
      stocks,
    };
    modal.lock();
    try {
      await reallocate({ ...data, eventKey: keyFor(data) });
      message.success($t('common.message.saved'));
      emit('success');
      await modal.close();
    } finally {
      modal.unlock();
    }
  },
});
async function open(old: PickRow) {
  pending?.abort();
  pending = new AbortController();
  const { signal } = pending;
  row.value = old;
  rows.value = [];
  modal.open();
  modal.setState({ loading: true });
  try {
    const list = await sources(old.locoutJobTaskItemId, signal);
    if (!signal.aborted) {
      rows.value = list.filter((r) => r.stockItemId !== old.stockItemId);
      await form.reset();
    }
  } finally {
    if (!signal.aborted) modal.setState({ loading: false });
  }
}
defineExpose({ open });
onScopeDispose(() => pending?.abort());
</script>
<template>
  <Dialog>
    <div class="mb-3 font-medium">
      {{ row?.locoutJobNo }} · {{ row?.skuCode }} · {{ label('planQty') }}
      {{ row?.planQty }} {{ row?.qtyUnit }}
    </div>
    <Form />
    <SourceGrid :rows="rows" editable />
  </Dialog>
</template>
