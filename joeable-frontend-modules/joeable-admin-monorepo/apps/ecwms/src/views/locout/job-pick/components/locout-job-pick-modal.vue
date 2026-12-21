<script setup lang="ts">
import type { PickRow } from '#/api/locout/job-pick/model';

import { onMounted } from 'vue';

import { useVbenModal } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { useEditorGuard } from '@joeable/core/hooks/use-editor-guard';
import { $t } from '@joeable/core/locales';
import { message } from 'antdv-next';

import { confirmPick } from '#/api/locout/job-pick';
import { submissionKey } from '#/utils/submission-key';

import { label } from '../../shared/execution/use-locout-execution-grid';

const props = defineProps<{ row: PickRow }>();
const emit = defineEmits<{ closed: []; success: [] }>();
const row = props.row;
const key = submissionKey();
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  wrapperClass: 'grid-cols-1',
  schema: [
    {
      fieldName: 'sourceBin',
      label: label('sourceBin'),
      component: 'Input',
      rules: 'required',
      componentProps: { maxlength: 100, autofocus: true },
    },
    {
      fieldName: 'barcode',
      label: label('scanProduct'),
      component: 'Input',
      rules: 'required',
      componentProps: { maxlength: 100 },
    },
    {
      fieldName: 'qty',
      label: label('qty'),
      component: 'InputNumber',
      rules: 'required',
      defaultValue: String(row.planQty),
      componentProps: {
        min: 0,
        max: row.planQty,
        precision: 6,
        stringMode: true,
        class: 'w-full',
        controls: false,
      },
    },
    {
      fieldName: 'targetBin',
      label: label('targetBin'),
      component: 'Input',
      rules: 'required',
      componentProps: { maxlength: 100 },
    },
    {
      fieldName: 'targetPalletNo',
      label: label('targetPalletNo'),
      component: 'Input',
      componentProps: {
        maxlength: 100,
        allowClear: true,
        placeholder: label('loose'),
      },
    },
  ],
});
const guard = useEditorGuard(form);
const [Popup, modal] = useVbenModal({
  title: label('confirmPick'),
  contentClass: '@container p-5',
  onClosed: () => emit('closed'),
  onBeforeClose: guard.onBeforeClose,
  onConfirm: (): Promise<void> =>
    guard.submit(
      modal,
      async (values) => {
        const data = {
          warehouseId: row.warehouseId,
          locoutJobId: row.members ? undefined : row.locoutJobId,
          locoutJobWaveId: row.members ? row.locoutJobWaveId : undefined,
          items: row.members ?? [
            { id: row.locoutJobPickItemId, version: row.version },
          ],
          sourceBin: values.sourceBin,
          barcode: values.barcode,
          targetBin: values.targetBin,
          targetPalletNo: values.targetPalletNo || undefined,
          qty: values.qty,
        };
        await confirmPick({ ...data, eventKey: key(data) });
      },
      () => {
        message.success($t('common.message.saved'));
        emit('success');
      },
    ),
});
onMounted(() => modal.open());
</script>
<template>
  <Popup>
    <div class="mb-5 rounded-md bg-muted p-3">
      <strong>{{ row.skuName }} · {{ row.skuCode }}</strong>
      <p>
        {{ row.locoutJobWaveNo || row.locoutJobNo }} · {{ row.wareBinCode }} ·
        {{ row.batchNo || '—' }} · {{ row.palletNo || '—' }}
      </p>
      <p>{{ label('planQty') }} {{ row.planQty }} {{ row.qtyUnit }}</p>
    </div>
    <Form />
  </Popup>
</template>
