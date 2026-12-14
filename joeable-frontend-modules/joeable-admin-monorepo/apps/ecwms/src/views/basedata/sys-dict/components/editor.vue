<script setup lang="ts">
import type { VbenFormSchema } from '#/adapter/form';
import type { SysDictItemRow } from '#/api/basedata/sys-dict-item/model';
import type { SysDictRow } from '#/api/basedata/sys-dict/model';

import { h, onMounted, ref } from 'vue';

import { useVbenDrawer } from '@vben/common-ui';

import { dictColorClass, dictColors } from '@joeable/ui';
import { message } from 'antdv-next';

import { formValidation, useVbenForm, z } from '#/adapter/form';
import { saveSysDict } from '#/api/basedata/sys-dict';
import { saveSysDictItem } from '#/api/basedata/sys-dict-item';
import { $t } from '#/locales';

const props = defineProps<{
  dict?: SysDictRow;
  item?: SysDictItemRow;
  editingItem: boolean;
}>();
const emit = defineEmits<{
  closed: [];
  saved: [id: string, dictCode: string];
}>();
const { dict, item, editingItem } = props;
const detail = editingItem ? item : dict;
const codeReadonly = !!detail && (!editingItem || !!dict?.fixed);
const nameField = editingItem ? 'sysDictItemName' : 'sysDictName';
const codeField = editingItem ? 'sysDictItemCode' : 'sysDictCode';
const createTitle = editingItem ? 'dict.addItem' : 'dict.add';
const editTitle = editingItem ? 'dict.editItem' : 'dict.edit';
const previewName = ref(item?.sysDictItemName);
const previewColor = ref(item?.color);
const required = z
  .string({ error: $t('resource.required') })
  .regex(/\S/, $t('resource.required'))
  .max(100);
const basic: Extract<VbenFormSchema, { type: 'group' }>['children'] = [
  {
    component: 'Input',
    componentProps: {
      maxlength: 100,
      readonly: codeReadonly,
      class: codeReadonly
        ? 'bg-muted! text-muted-foreground! font-mono'
        : 'font-mono',
    },
    fieldName: codeField,
    label: $t(editingItem ? 'dict.itemCode' : 'dict.code'),
    defaultValue: editingItem ? item?.sysDictItemCode : dict?.sysDictCode,
    rules: required,
  },
  {
    component: 'Input',
    componentProps: { maxlength: 100 },
    fieldName: nameField,
    label: $t(editingItem ? 'dict.itemName' : 'dict.name'),
    defaultValue: editingItem ? item?.sysDictItemName : dict?.sysDictName,
    rules: required,
  },
];
const schema: VbenFormSchema[] = [
  {
    type: 'group',
    title: $t('business.basic'),
    collapsible: false,
    children: basic,
  },
];
if (editingItem) {
  schema.push({
    type: 'group',
    title: $t('dict.preview'),
    collapsible: false,
    extra: () =>
      h(
        'span',
        {
          class: [
            'inline-block max-w-36 truncate rounded-md border px-2 py-0.5 text-xs font-medium',
            dictColorClass(previewColor.value),
          ],
        },
        previewName.value || $t('dict.itemName'),
      ),
    children: [
      {
        component: 'RadioGroup',
        fieldName: 'color',
        label: $t('dict.color'),
        defaultValue: item?.color ?? 'default',
        componentProps: {
          class: 'flex flex-wrap gap-y-1',
          optionType: 'button',
          size: 'small',
          options: ['default', ...dictColors].map((value) => ({
            value,
            label: $t(`dict.colors.${value}`),
          })),
        },
      },
    ],
  });
}
const settings: Extract<VbenFormSchema, { type: 'group' }>['children'] = [
  {
    component: 'InputNumber',
    fieldName: 'sortNo',
    label: $t('resource.sort'),
    componentProps: {
      precision: 0,
      min: -2_147_483_648,
      max: 2_147_483_647,
      class: 'w-full',
    },
    defaultValue: detail?.sortNo ?? 0,
    rules: z.number({ error: $t('resource.required') }).int(),
  },
];
if (!detail) {
  settings.push({
    component: 'Switch',
    fieldName: 'enabled',
    label: $t('resource.enabled'),
    defaultValue: true,
  });
}
settings.push({
  component: 'Textarea',
  formItemClass: 'col-span-full',
  fieldName: 'remark',
  label: $t('resource.remark'),
  defaultValue: detail?.remark ?? undefined,
  componentProps: { maxlength: 500, rows: 3 },
});

schema.push({
  type: 'group',
  title: $t('business.other'),
  collapsible: false,
  children: settings,
});
const [Form, form] = useVbenForm({
  schema,
  handleValuesChange(values) {
    previewName.value = values.sysDictItemName;
    previewColor.value = values.color;
  },
});
const [Drawer, drawer] = useVbenDrawer({
  class: 'w-full sm:w-[520px]',
  title: $t(detail ? editTitle : createTitle),
  contentClass: '@container p-5',
  confirmText: $t('resource.save'),
  onClosed: () => emit('closed'),
  async onConfirm() {
    const { valid } = await form.validate();
    if (!valid) return;
    drawer.lock();
    try {
      const values = await form.getValues();
      const common = {
        sortNo: values.sortNo,
        remark: values.remark ?? null,
        ...(!detail && { enabled: values.enabled }),
      };
      const config = formValidation(form);
      let selectedId: string;
      let dictCode: string;
      if (editingItem && dict) {
        await saveSysDictItem(
          {
            ...common,
            ...(item
              ? { sysDictItemId: item.sysDictItemId }
              : { sysDictId: dict.sysDictId }),
            sysDictItemCode: values.sysDictItemCode,
            sysDictItemName: values.sysDictItemName,
            color: values.color === 'default' ? null : values.color,
          },
          config,
        );
        selectedId = dict.sysDictId;
        dictCode = dict.sysDictCode;
      } else {
        dictCode = values.sysDictCode;
        selectedId = await saveSysDict(
          {
            ...common,
            sysDictId: dict?.sysDictId,
            sysDictCode: dictCode,
            sysDictName: values.sysDictName,
          },
          config,
        );
      }
      message.success($t('resource.saved'));
      await drawer.close();
      emit('saved', selectedId, dictCode);
    } catch {
      drawer.unlock();
    }
  },
});
onMounted(() => drawer.open());
</script>

<template>
  <Drawer>
    <div
      v-if="editingItem && dict"
      class="bg-muted/50 mb-4 flex items-center gap-3 rounded-lg border px-3 py-2.5 text-sm"
    >
      <span class="text-muted-foreground shrink-0">{{
        $t('dict.parent')
      }}</span>
      <div class="min-w-0">
        <p class="truncate font-medium" :title="dict.sysDictName">
          {{ dict.sysDictName }}
        </p>
        <p
          class="text-muted-foreground truncate font-mono text-xs"
          :title="dict.sysDictCode"
        >
          {{ dict.sysDictCode }}
        </p>
      </div>
    </div>
    <Form />
    <p
      v-if="editingItem && item && !dict?.fixed"
      class="text-muted-foreground mt-3 text-sm"
    >
      {{ $t('dict.manualHint') }}
    </p>
  </Drawer>
</template>
