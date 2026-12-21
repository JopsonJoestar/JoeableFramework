<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type { PackRow } from '#/api/basedata/pack/model';

import { onMounted, ref } from 'vue';

import { useVbenModal } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { $t } from '@joeable/core/locales';

import { convertPack } from '#/api/basedata/pack';

import { levels } from '../pack-quantities';

const { row } = defineProps<{ row: PackRow }>();
const emit = defineEmits<{ closed: [] }>();
const result = ref<number | string>();
const schema: VbenFormSchema[] = [];
for (const level of ['main', ...levels] as const) {
  const unit = row[`${level}Unit`];
  if (!unit) continue;
  schema.push({
    component: 'InputNumber',
    fieldName: `${level}Qty`,
    label: `${$t(`goods.${level}`)} · ${unit}`,
    componentProps: { min: 0, precision: 6, class: 'w-full' },
  });
}
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  wrapperClass: 'grid-cols-1',
  schema,
  handleValuesChange() {
    result.value = undefined;
  },
});
const [Modal, modal] = useVbenModal({
  title: $t('goods.convert'),
  confirmText: $t('goods.calculate'),
  cancelText: $t('common.action.close'),
  onClosed: () => emit('closed'),
  async onConfirm() {
    modal.lock();
    try {
      const { valid } = await form.validate();
      if (!valid) return;
      const quantities = await form.getValues();
      result.value = await convertPack({ ...quantities, packId: row.packId });
    } finally {
      modal.unlock();
    }
  },
});
onMounted(() => modal.open());
</script>
<template>
  <Modal>
    <div class="p-2">
      <h3 class="mb-4 font-semibold">{{ row.packName }}</h3>
      <Form />
      <div class="flex items-center justify-between rounded-md bg-muted p-3">
        <span>{{ $t('goods.total') }}</span>
        <strong class="text-xl text-primary tabular-nums">
          {{ result ?? '—' }} {{ row.mainUnit }}
        </strong>
      </div>
    </div>
  </Modal>
</template>
