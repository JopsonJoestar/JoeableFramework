<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type { SysDictItemRow } from '../../../../api/basedata/sys-dict-item/model';
import type { SysDictRow } from '../../../../api/basedata/sys-dict/model';

import { h, markRaw, onMounted, ref } from 'vue';

import { confirm, useVbenDrawer } from '@vben/common-ui';

import { formValidation, useVbenForm, z } from '@joeable/core/adapter/form';
import { useEditorGuard } from '@joeable/core/hooks/use-editor-guard';
import { $t } from '@joeable/core/locales';
import { getDictTagColor, getDictTagProps } from '@joeable/ui';
import { message, Tag } from 'antdv-next';

import { saveSysDict } from '../../../../api/basedata/sys-dict';
import { saveSysDictItem } from '../../../../api/basedata/sys-dict-item';
import { SysDictCode } from '../../../../api/basedata/sys-dict/model';
import SysDictColorPicker from './sys-dict-color-picker.vue';

const props = defineProps<{
  dict?: SysDictRow;
  item?: SysDictItemRow;
  editingItem: boolean;
}>();
const emit = defineEmits<{
  closed: [];
  saved: [id: string, dictCode: string, target: 'create' | 'item' | 'update'];
}>();
const { dict, item, editingItem } = props;
const detail = editingItem ? item : dict;
const operation = dict ? 'update' : 'create';
const palette = dict?.fixed && dict.sysDictCode === SysDictCode.SYS_DICT_COLOR;
const codeReadonly = !!detail && (!editingItem || !!dict?.fixed);
const nameField = editingItem ? 'sysDictItemName' : 'sysDictName';
const codeField = editingItem ? 'sysDictItemCode' : 'sysDictCode';
const createTitle = editingItem ? 'admin.sysDict.addItem' : 'admin.sysDict.add';
const editTitle = editingItem ? 'admin.sysDict.editItem' : 'admin.sysDict.edit';
const previewName = ref(item?.sysDictItemName);
const previewColor = ref(item?.color);
const required = z
  .string({ error: $t('common.message.required') })
  .regex(/\S/, $t('common.message.required'))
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
    label: $t(editingItem ? 'admin.sysDict.itemCode' : 'admin.sysDict.code'),
    defaultValue: editingItem ? item?.sysDictItemCode : dict?.sysDictCode,
    rules: required,
  },
  {
    component: 'Input',
    componentProps: { maxlength: 100 },
    fieldName: nameField,
    label: $t(editingItem ? 'admin.sysDict.itemName' : 'admin.sysDict.name'),
    defaultValue: editingItem ? item?.sysDictItemName : dict?.sysDictName,
    rules: required,
  },
];
const schema: VbenFormSchema[] = [
  {
    type: 'group',
    title: $t('common.field.basic'),
    collapsible: false,
    children: basic,
  },
];
if (editingItem && !palette) {
  schema.push({
    type: 'group',
    title: $t('common.action.preview'),
    collapsible: false,
    extra: () =>
      h(
        Tag,
        {
          ...getDictTagProps(previewColor.value),
          class: 'max-w-36 truncate',
        },
        () => previewName.value || $t('admin.sysDict.itemName'),
      ),
    children: [
      {
        component: markRaw(SysDictColorPicker),
        modelPropName: 'modelValue',
        fieldName: 'color',
        label: $t('admin.sysDict.color'),
        defaultValue: item?.color ?? null,
        rules: z
          .string()
          .refine(
            (value) => !!getDictTagColor(value),
            $t('admin.sysDict.invalidColor'),
          )
          .nullish(),
      },
    ],
  });
}
const settings: Extract<VbenFormSchema, { type: 'group' }>['children'] = [
  {
    component: 'InputNumber',
    fieldName: 'sortNo',
    label: $t('common.field.sort'),
    componentProps: {
      precision: 0,
      min: -2_147_483_648,
      max: 2_147_483_647,
      class: 'w-full',
    },
    defaultValue: detail?.sortNo ?? 0,
    rules: z.number({ error: $t('common.message.required') }).int(),
  },
];
if (!detail) {
  settings.push({
    component: 'Switch',
    fieldName: 'enabled',
    label: $t('common.status.enabled'),
    defaultValue: true,
  });
}
settings.push({
  component: 'Textarea',
  formItemClass: 'col-span-full',
  fieldName: 'remark',
  label: $t('common.field.remark'),
  defaultValue: detail?.remark ?? undefined,
  componentProps: { maxlength: 500, rows: 3 },
});

schema.push({
  type: 'group',
  title: $t('common.field.other'),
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
const guard = useEditorGuard(form);
const [Drawer, drawer] = useVbenDrawer({
  class: 'w-full sm:w-[520px]',
  title: $t(detail ? editTitle : createTitle),
  contentClass: '@container p-5',
  confirmText: $t('common.action.save'),
  onClosed: () => emit('closed'),
  closeOnPressEscape: true,
  onBeforeClose: guard.onBeforeClose,
  async onConfirm(): Promise<void> {
    await guard.submit(
      drawer,
      async (values) => {
        const common = {
          sortNo: values.sortNo,
          remark: values.remark ?? null,
          ...(!detail && { enabled: values.enabled }),
        };
        const config = formValidation(form);
        let selectedId: string;
        let dictCode: string;
        if (editingItem && dict) {
          if (
            item &&
            !dict.fixed &&
            values.sysDictItemCode !== item.sysDictItemCode
          ) {
            await confirm({
              title: $t('admin.sysDict.changeCodeTitle'),
              content: $t('admin.sysDict.changeCodeContent', {
                oldCode: item.sysDictItemCode,
                newCode: values.sysDictItemCode,
              }),
              confirmText: $t('admin.sysDict.confirmChangeCode'),
              contentClass: '[overflow-wrap:anywhere]',
              icon: 'warning',
            });
          }
          await saveSysDictItem(
            {
              ...common,
              ...(item
                ? { sysDictItemId: item.sysDictItemId }
                : { sysDictId: dict.sysDictId }),
              sysDictItemCode: values.sysDictItemCode,
              sysDictItemName: values.sysDictItemName,
              color: palette ? (item?.color ?? null) : (values.color ?? null),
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
        message.success($t('common.message.saved'));
        return { selectedId, dictCode };
      },
      ({ selectedId, dictCode }) =>
        emit('saved', selectedId, dictCode, editingItem ? 'item' : operation),
    );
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
        $t('admin.sysDict.parent')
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
      {{ $t('admin.sysDict.customHint') }}
    </p>
  </Drawer>
</template>
