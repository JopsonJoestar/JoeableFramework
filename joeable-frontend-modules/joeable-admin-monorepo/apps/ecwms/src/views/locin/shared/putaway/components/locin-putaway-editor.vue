<script setup lang="ts">
import type { PlanDraft, PutDraft } from '../locin-putaway-draft';

import { computed, onMounted, ref } from 'vue';

import { useVbenModal } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { useEditorGuard } from '@joeable/core/hooks/use-editor-guard';
import { $t } from '@joeable/core/locales';
import { message } from 'antdv-next';

import { decimal, scaled } from '#/utils/decimal';

import {
  binField,
  numberField,
  textField,
  title,
} from '../../operation/locin-operation-fields';

const props = defineProps<{
  row: PutDraft;
  warehouseId: string;
  plan?: PlanDraft;
}>();
const emit = defineEmits<{
  closed: [];
  savePlan: [line: PlanDraft];
  savePut: [row: PutDraft];
}>();
const { source } = props.row;
const qty = ref(String(props.plan?.qty ?? props.row.qty));
const pieces = computed(() => {
  if (source.piece === undefined || source.piece === null) return '—';
  const original = scaled(source.qty);
  return decimal(
    (scaled(qty.value) * scaled(source.piece) + original / 2n) / original,
  );
});
let selectedLabel = props.plan?.label;
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  wrapperClass: 'grid-cols-1',
  schema: [
    ...(props.plan
      ? [
          binField(props.warehouseId, props.plan.wareBinId, (option) => {
            selectedLabel = option.label;
          }),
        ]
      : [textField('palletNo', props.row.palletNo)]),
    numberField('qty', qty.value, source.decimalPlaces, true),
  ],
  handleValuesChange(values) {
    qty.value = String(values.qty ?? '0');
  },
});
const guard = useEditorGuard(form);
const [Modal, modal] = useVbenModal({
  title: `${title(props.plan ? 'plan' : 'putaway')} · ${source.skuName}`,
  contentClass: '@container p-5',
  onClosed: () => emit('closed'),
  onBeforeClose: guard.onBeforeClose,
  confirmText: $t('common.action.save'),
  onConfirm: (): Promise<void> =>
    guard.submit(
      modal,
      async (values) => {
        if (!scaled(values.qty) || scaled(values.qty) > scaled(source.qty)) {
          message.warning(title('qtyLimit'));
          throw new Error('Invalid amount');
        }
        return values;
      },
      (values) => {
        if (props.plan)
          emit('savePlan', {
            label: selectedLabel,
            wareBinId: values.wareBinId,
            qty: values.qty,
          });
        else
          emit('savePut', {
            ...props.row,
            qty: values.qty,
            palletNo: values.palletNo || undefined,
            selected: true,
          });
      },
    ),
});
onMounted(() => modal.open());
</script>
<template>
  <Modal>
    <p class="mb-4">
      {{ title('pendingQty') }} {{ source.qty }} · {{ title('piece') }}
      {{ pieces }}
    </p>
    <Form />
    <p v-if="!plan" class="text-sm text-muted-foreground">
      {{ title('unbindHint') }}
    </p>
  </Modal>
</template>
