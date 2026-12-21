<script setup lang="ts">
import { onMounted } from 'vue';

import { useVbenModal } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { useEditorGuard } from '@joeable/core/hooks/use-editor-guard';
import { $t } from '@joeable/core/locales';
import { message } from 'antdv-next';

import { label } from '../use-locout-execution-grid';
const props = defineProps<{
  title: string;
  save: (reason: string) => Promise<void>;
}>();
const emit = defineEmits<{ closed: []; success: [] }>();
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  wrapperClass: 'grid-cols-1',
  schema: [
    {
      fieldName: 'reason',
      label: label('reason'),
      component: 'Textarea',
      rules: 'required',
      componentProps: { maxlength: 500, rows: 4 },
    },
  ],
});
const guard = useEditorGuard(form);
const [Popup, modal] = useVbenModal({
  title: props.title,
  contentClass: '@container p-5',
  onClosed: () => emit('closed'),
  onBeforeClose: guard.onBeforeClose,
  onConfirm: (): Promise<void> =>
    guard.submit(
      modal,
      (values) => props.save(values.reason),
      () => {
        message.success($t('common.message.saved'));
        emit('success');
      },
    ),
});
onMounted(() => modal.open());
</script>
<template>
  <Popup><Form /></Popup>
</template>
