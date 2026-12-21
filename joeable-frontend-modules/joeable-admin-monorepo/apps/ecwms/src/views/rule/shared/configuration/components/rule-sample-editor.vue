<script setup lang="ts">
import type { Fields, Kind } from '#/api/rule/shared/configuration/model';

import { onMounted } from 'vue';

import { useVbenDrawer } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';

import { sampleField, title } from '../rule-forms';
import { required, rowFields } from '../rule-samples';
const props = defineProps<{
  kind: Kind;
  row: Fields;
  warehouseId: string;
  creating: boolean;
}>();
const emit = defineEmits<{ closed: []; saved: [values: Fields] }>();
let client = props.row.entrusterId;
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  schema: rowFields[props.kind].map((name) =>
    sampleField(name, props.row, required.has(name), props.warehouseId),
  ),
  handleValuesChange(v, fields) {
    if (
      fields.includes('entrusterId') &&
      v.entrusterId !== client &&
      props.kind !== 'wave'
    ) {
      client = v.entrusterId;
      void form.setFieldValue('skuId', undefined);
    }
  },
});
const [Drawer, drawer] = useVbenDrawer({
  title: title(props.creating ? 'addRow' : 'editRow'),
  class: 'w-full sm:w-[840px]',
  contentClass: '@container p-5',
  onClosed: () => emit('closed'),
  async onConfirm() {
    const validation = await form.validate();
    if (!validation.valid) return;
    emit('saved', await form.getValues<Fields>());
    await drawer.close();
  },
});
onMounted(() => drawer.open());
</script>
<template>
  <Drawer>
    <p class="mb-4 text-sm text-muted-foreground">
      {{ title(`${kind}Hint`) }}
    </p>
    <Form />
  </Drawer>
</template>
