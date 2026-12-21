<script setup lang="ts">
import type {
  CountOption,
  CountReading,
  CountRow,
} from '#/api/locner/count/model';

import { onMounted, onScopeDispose } from 'vue';

import { useVbenModal } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { useEditorGuard } from '@joeable/core/hooks/use-editor-guard';
import { message } from 'antdv-next';

import { countOptions } from '#/api/locner/count';

import { date, dictionary, input, title } from '../locner-count-fields';

const props = defineProps<{
  row: CountRow;
  save: (reading: CountReading) => Promise<void>;
}>();
const emit = defineEmits<{ closed: [] }>();
const bins = new Map(
  props.row.groups?.map((g) => [g.wareBinId, g.wareBinCode]),
);
let timer: ReturnType<typeof setTimeout> | undefined;
let controller: AbortController | undefined;
let options: CountOption[] = [];
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  wrapperClass: 'grid-cols-1',
  schema: [
    {
      fieldName: 'wareBinId',
      label: title('wareBinId'),
      component: 'Select',
      rules: 'selectRequired',
      defaultValue: bins.size === 1 ? bins.keys().next().value : undefined,
      componentProps: {
        showSearch: true,
        optionFilterProp: 'label',
        options: [...bins].map(([value, label]) => ({ value, label })),
      },
    },
    { ...input('barcode', 100), rules: 'required' },
    {
      fieldName: 'option',
      label: title('match'),
      component: 'Select',
      rules: 'selectRequired',
      componentProps: {
        options: [],
        showSearch: true,
        optionFilterProp: 'label',
      },
    },
    {
      ...dictionary('qcStatus', 'QC_STATUS'),
      rules: 'selectRequired',
      defaultValue: props.row.qcStatus || 'NORMAL',
    },
    {
      fieldName: 'qty',
      label: title('qty'),
      component: 'InputNumber',
      componentProps: {
        min: 0,
        precision: 6,
        stringMode: true,
        class: 'w-full',
      },
      rules: 'required',
    },
    { ...input('batchNo'), defaultValue: props.row.batchNo ?? undefined },
    { ...input('palletNo'), defaultValue: props.row.palletNo ?? undefined },
    date('productionDate'),
    date('expiryDate'),
  ],
  handleValuesChange(values, fields) {
    if (!fields.includes('barcode')) return;
    clearTimeout(timer);
    controller?.abort();
    options = [];
    void form.setFieldValue('option', undefined, false);
    void form.updateSchema([
      { fieldName: 'option', componentProps: { options: [] } },
    ]);
    if (values.barcode) timer = setTimeout(() => lookup(values.barcode), 280);
  },
});
async function lookup(code: string) {
  controller = new AbortController();
  const { signal } = controller;
  try {
    const found = await countOptions(props.row.locnerCountId, code, signal);
    if (signal.aborted) return;
    options = found;
    await form.updateSchema([
      {
        fieldName: 'option',
        componentProps: {
          options: found.map((option, index) => ({
            label: [
              option.skuCode,
              option.skuName,
              option.packName,
              option.shipperName,
            ].join(' · '),
            value: String(index),
          })),
          showSearch: true,
          optionFilterProp: 'label',
        },
      },
    ]);
    if (found.length === 1 && !signal.aborted)
      await form.setFieldValue('option', '0');
    if (found.length === 0) message.warning(title('noProduct'));
  } catch {
    // 已取消请求会静默结束，其他错误由统一请求层提示。
  }
}
onScopeDispose(() => {
  clearTimeout(timer);
  controller?.abort();
});
const guard = useEditorGuard(form);
const [Dialog, modal] = useVbenModal({
  title: title('supplement'),
  contentClass: '@container p-5',
  onClosed: () => emit('closed'),
  onBeforeClose: guard.onBeforeClose,
  onConfirm: (): Promise<void> =>
    guard.submit(
      modal,
      async (values) => {
        const choice = options[Number(values.option)];
        if (!choice) {
          message.warning(title('noProduct'));
          throw new Error('No matching stock count option');
        }
        await props.save({
          wareBinId: values.wareBinId,
          qty: values.qty,
          packId: choice.packId,
          shipperId: choice.shipperId,
          skuId: choice.skuId,
          batchNo: values.batchNo || undefined,
          palletNo: values.palletNo || undefined,
          qcStatus: values.qcStatus,
          productionDate: values.productionDate || undefined,
          expiryDate: values.expiryDate || undefined,
        });
      },
      () => {},
    ),
});
onMounted(() => modal.open());
</script>
<template>
  <Dialog><Form /></Dialog>
</template>
