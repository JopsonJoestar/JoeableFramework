<script setup lang="ts">
import { useVbenForm } from '@joeable/core/adapter/form';

import { title } from '../locin-operation-fields';

const props = defineProps<{ sku: boolean; pallet: boolean; busy: boolean }>();
const emit = defineEmits<{ scan: [barcode: string, pallet: boolean] }>();
const options = [
  { value: 'sku', label: title('bySku'), disabled: !props.sku },
  { value: 'pallet', label: title('byPallet'), disabled: !props.pallet },
];
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  wrapperClass: 'grid-cols-1 @[520px]:grid-cols-2',
  schema: [
    {
      fieldName: 'mode',
      component: 'Select',
      label: title('scanMode'),
      defaultValue: props.sku ? 'sku' : 'pallet',
      componentProps: { options, allowClear: false },
    },
    {
      fieldName: 'barcode',
      component: 'Input',
      label: title('barcode'),
      componentProps: {
        allowClear: true,
        maxlength: 100,
        placeholder: title('barcodeHint'),
      },
      rules: 'required',
    },
  ],
  submitOnEnter: true,
  showDefaultActions: true,
  showCollapseButton: false,
  actionButtonsReverse: true,
  submitButtonOptions: { content: title('scan') },
  async handleSubmit(values) {
    if (!props.busy && values.barcode) {
      emit('scan', values.barcode, values.mode === 'pallet');
      await form.setFieldValue('barcode', '', false);
    }
  },
});
</script>
<template>
  <Form />
</template>
