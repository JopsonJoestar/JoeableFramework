<script setup lang="ts">
import type { LocinJobDetail } from '#/api/locin/job/model';

import { onMounted } from 'vue';

import { useVbenModal } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { useEditorGuard } from '@joeable/core/hooks/use-editor-guard';

import { operationApi } from '#/api/locin/operation';

import { title } from './fields';
import { left, scaled } from './measure';

const props = defineProps<{ job: LocinJobDetail }>();
const emit = defineEmits<{ closed: []; saved: [] }>();
const choices = props.job.items
  .filter((item) => !item.forced && scaled(item.actQty) < scaled(item.taskQty))
  .map((item) => ({
    label: `${item.lineNo} · ${item.skuName} · ${item.shipperName} · ${title('short')} ${left(item.taskQty, item.actQty)}`,
    value: item.locinJobTaskItemId,
  }));
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  wrapperClass: 'grid-cols-1',
  schema: [
    {
      label: title('task'),
      component: 'Select',
      fieldName: 'task',
      rules: 'required',
      componentProps: {
        options: [...choices, { value: 'all', label: title('wholeJob') }],
        allowClear: false,
      },
    },
  ],
});
const guard = useEditorGuard(form);
const [Modal, modal] = useVbenModal({
  title: title('force'),
  contentClass: '@container p-5',
  onClosed: () => emit('closed'),
  onBeforeClose: guard.onBeforeClose,
  confirmText: title('force'),
  onConfirm: (): Promise<void> =>
    guard.submit(
      modal,
      (values) =>
        operationApi.forceComplete(
          props.job,
          values.task === 'all' ? undefined : values.task,
        ),
      () => emit('saved'),
    ),
});
onMounted(() => modal.open());
</script>
<template>
  <Modal>
    <Form />
    <p class="text-sm text-muted-foreground">{{ title('forceHint') }}</p>
  </Modal>
</template>
