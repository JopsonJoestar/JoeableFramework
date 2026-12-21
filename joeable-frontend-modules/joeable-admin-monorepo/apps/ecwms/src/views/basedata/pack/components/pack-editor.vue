<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type { PackRow, PackSave } from '#/api/basedata/pack/model';
import type { EditorMode } from '#/components/basedata/use-catalog-editor';

import { markRaw, onMounted } from 'vue';

import { useVbenDrawer } from '@vben/common-ui';

import { useVbenForm, z } from '@joeable/core/adapter/form';
import { $t } from '@joeable/core/locales';
import { Button, message } from 'antdv-next';

import { savePack } from '#/api/basedata/pack';
import { UnitSelect } from '#/components/basedata';
import { useCatalogEditor } from '#/components/basedata/use-catalog-editor';

import { checkPack, levels } from '../pack-quantities';

const { mode, row = undefined } = defineProps<{
  mode: EditorMode;
  row?: PackRow;
}>();
const emit = defineEmits<{ closed: [again: boolean]; saved: [] }>();
const { model, submit, saving, readonly, canClose } =
  useCatalogEditor<PackSave>(mode, () => ({
    packId: row?.packId,
    version: row?.version,
    packName: row?.packName ?? '',
    mainUnit: row?.mainUnit,
    innerUnit: row?.innerUnit,
    innerQty: row?.innerQty,
    outerUnit: row?.outerUnit,
    outerQty: row?.outerQty,
    palletUnit: row?.palletUnit,
    palletQty: row?.palletQty,
    remark: row?.remark,
  }));

const schema: VbenFormSchema[] = [
  {
    component: 'Input',
    fieldName: 'packName',
    label: $t('goods.packName'),
    defaultValue: model.value.packName,
    componentProps: { maxlength: 100, disabled: readonly },
    rules: z.string().regex(/\S/, $t('common.message.required')),
  },
  {
    component: markRaw(UnitSelect),
    modelPropName: 'value',
    fieldName: 'mainUnit',
    label: `${$t('goods.mainUnit')} ×1`,
    defaultValue: row?.mainUnit,
    componentProps: { disabled: readonly },
    rules: 'selectRequired',
  },
];
for (const level of levels) {
  schema.push(
    {
      component: markRaw(UnitSelect),
      modelPropName: 'value',
      fieldName: `${level}Unit`,
      label: $t(`goods.${level}`),
      defaultValue: row?.[`${level}Unit`] ?? undefined,
      componentProps: { disabled: readonly, allowClear: true },
    },
    {
      component: 'InputNumber',
      fieldName: `${level}Qty`,
      label: $t('goods.ratioLabel'),
      defaultValue: row?.[`${level}Qty`] ?? undefined,
      componentProps: {
        disabled: readonly,
        stringMode: true,
        min: 0,
        precision: 6,
        class: 'w-full',
      },
    },
  );
}
schema.push({
  component: 'Textarea',
  fieldName: 'remark',
  label: $t('common.field.remark'),
  formItemClass: 'col-span-full',
  defaultValue: row?.remark ?? undefined,
  componentProps: { disabled: readonly, maxlength: 500, rows: 3 },
});
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  schema,
  handleValuesChange(values) {
    Object.assign(model.value, values);
  },
});
let again = false;
async function save(continuous = false) {
  if (readonly || saving.value) return;
  const { valid } = await form.validate();
  if (!valid) return;
  Object.assign(model.value, await form.getValues());
  const error = checkPack(model.value);
  if (error) {
    message.warning($t(`goods.${error}`));
    return;
  }
  await submit(
    () => savePack(model.value),
    () => {
      again = continuous;
      emit('saved');
      void drawer.close();
    },
  );
}
const [Drawer, drawer] = useVbenDrawer({
  class: 'w-full sm:w-[640px]',
  contentClass: '@container p-5',
  title: $t(`goods.pack${mode}`),
  showConfirmButton: !readonly,
  confirmText: $t('common.action.save'),
  cancelText: readonly ? $t('common.action.close') : undefined,
  onConfirm: () => save(),
  onBeforeClose: canClose,
  onClosed: () => emit('closed', again),
});
onMounted(() => drawer.open());
</script>
<template>
  <Drawer>
    <Form />
    <p class="text-xs text-muted-foreground">{{ $t('goods.packHelp') }}</p>
    <template #prepend-footer>
      <Button
        v-if="mode === 'create'"
        class="me-auto"
        :loading="saving"
        @click="save(true)"
      >
        {{ $t('goods.again') }}
      </Button>
    </template>
  </Drawer>
</template>
