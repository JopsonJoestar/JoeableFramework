<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type { StandardRow } from '#/api/basedata/shared/standard-data/model';

import { markRaw, onMounted, ref } from 'vue';

import { useVbenModal } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { $t } from '@joeable/core/locales';

import { convertUnit } from '#/api/basedata/unit';
import { UnitSelect } from '#/components/basedata';

const props = defineProps<{ row: StandardRow }>();
const emit = defineEmits<{ closed: [] }>();
const result = ref<string>();
const schema: VbenFormSchema[] = [
  ...(['source', 'target'] as const).map((key): VbenFormSchema => ({
    component: markRaw(UnitSelect),
    modelPropName: 'value',
    fieldName: key,
    componentProps: { unitType: props.row.unitType },
    defaultValue: key === 'source' ? props.row.unitCode : undefined,
    label: $t(`standard.${key}`),
    rules: 'selectRequired',
  })),
  {
    component: 'Input',
    fieldName: 'quantity',
    label: $t('standard.quantity'),
    componentProps: { inputmode: 'decimal', maxlength: 19 },
    defaultValue: '1',
    rules: 'required',
  },
];
const [Form, form] = useVbenForm({
  schema,
  handleValuesChange() {
    result.value = undefined;
  },
});
const [Modal, modal] = useVbenModal({
  title: $t('standard.trial'),
  confirmText: $t('standard.calculate'),
  cancelText: $t('common.action.close'),
  onClosed: () => emit('closed'),
  async onConfirm() {
    const { valid } = await form.validate();
    if (!valid) return;
    modal.lock();
    try {
      const { source, target, quantity } = await form.getValues();
      result.value = await convertUnit(source, target, quantity);
    } finally {
      modal.unlock();
    }
  },
});
onMounted(() => modal.open());
</script>
<template>
  <Modal>
    <Form />
    <div
      class="flex items-center justify-between rounded-md bg-muted px-3 py-4"
    >
      <span>{{ $t('standard.result') }}</span>
      <strong class="text-lg text-primary tabular-nums">{{
        result ?? '—'
      }}</strong>
    </div>
  </Modal>
</template>
