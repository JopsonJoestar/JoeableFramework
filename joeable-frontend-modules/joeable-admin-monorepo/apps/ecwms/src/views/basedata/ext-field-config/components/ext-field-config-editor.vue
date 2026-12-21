<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type {
  ExtFieldConfigRow,
  FieldType,
} from '#/api/basedata/ext-field-config/model';
import type { EditorMode } from '#/components/basedata/use-catalog-editor';

import { computed, markRaw, onMounted, watch } from 'vue';

import { useVbenDrawer } from '@vben/common-ui';

import { useVbenForm, z } from '@joeable/core/adapter/form';
import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { $t } from '@joeable/core/locales';
import { JoeTableAction } from '@joeable/ui';
import { Button, Input, message } from 'antdv-next';

import { saveExtFieldConfig } from '#/api/basedata/ext-field-config';
import { CustomerSelect } from '#/components/basedata';
import { useCatalogEditor } from '#/components/basedata/use-catalog-editor';

import {
  controls,
  draft,
  hasOptions,
  scalarTypes,
  validateConfig,
} from '../ext-field-config-schema';

const { mode, row = undefined } = defineProps<{
  mode: EditorMode;
  row?: ExtFieldConfigRow;
}>();
const emit = defineEmits<{ closed: [again: boolean]; saved: [] }>();
const { model, readonly, submit, saving, canClose } = useCatalogEditor(
  mode,
  () => draft(row),
);
const locked = readonly || !!row?.locked;
const fixedOptions = row?.locked ? row.options.length : 0;
const optionControl = computed(() => hasOptions(model.value.controlType));

// 表格仅管理行序号，选项仍属于表单。编辑单元格时不刷新数据，也不把表格内部字段带入保存请求。
const [OptionsGrid, optionsGrid] = useVbenVxeGrid<{ index: number }>({
  gridClass: 'p-0',
  gridOptions: {
    pagerConfig: { enabled: false },
    toolbarConfig: { enabled: false },
    showOverflow: false,
    maxHeight: 340,
    minHeight: 100,
    cellConfig: { height: 48 },
    columns: [
      {
        field: 'code',
        title: $t('goods.optionCode'),
        minWidth: 100,
        slots: { default: 'code' },
      },
      {
        field: 'label',
        title: $t('goods.optionLabel'),
        minWidth: 100,
        slots: { default: 'label' },
      },
      {
        field: 'operation',
        visible: !readonly,
        title: $t('common.field.operation'),
        width: 94,
        slots: { default: 'actions' },
      },
    ],
  },
});
watch(
  () => model.value.options.length,
  (length) => {
    optionsGrid.setGridOptions({
      data: Array.from({ length }, (_, index) => ({ index })),
    });
  },
  { immediate: true },
);

function updateOption(index: number, key: 'code' | 'label', value: string) {
  const option = model.value.options[index];
  if (!option || readonly || (key === 'code' && index < fixedOptions)) return;
  option[key] = value;
}

const schema: VbenFormSchema[] = [
  {
    component: markRaw(CustomerSelect),
    modelPropName: 'value',
    fieldName: 'entrusterId',
    label: $t('goods.entruster'),
    defaultValue: model.value.entrusterId,
    componentProps: { customerType: 'ENTRUSTER', disabled: mode !== 'create' },
    rules: 'selectRequired',
  },
  {
    component: 'JoeDictSelect',
    fieldName: 'extScope',
    label: $t('goods.extScope'),
    defaultValue: model.value.extScope,
    componentProps: { dictCode: 'EXT_SCOPE', disabled: locked },
    rules: 'selectRequired',
  },
  {
    component: 'Input',
    fieldName: 'fieldName',
    label: $t('goods.fieldName'),
    defaultValue: model.value.fieldName,
    componentProps: {
      disabled: locked,
      maxlength: 50,
      placeholder: 'productColor',
    },
    rules: z
      .string()
      .regex(/^[A-Za-z][A-Za-z0-9_]{0,49}$/, $t('goods.fieldKeyHelp')),
  },
  {
    component: 'Input',
    fieldName: 'displayName',
    label: $t('goods.displayName'),
    defaultValue: model.value.displayName,
    componentProps: { disabled: readonly, maxlength: 100 },
    rules: z.string().regex(/\S/, $t('common.message.required')),
  },
  {
    component: 'JoeDictSelect',
    fieldName: 'dataType',
    label: $t('goods.dataType'),
    defaultValue: model.value.dataType,
    componentProps: {
      dictCode: 'DATA_TYPE',
      disabled: locked,
      allowedCodes: scalarTypes,
    },
    rules: 'selectRequired',
  },
  {
    component: 'JoeDictSelect',
    fieldName: 'controlType',
    label: $t('goods.controlType'),
    defaultValue: model.value.controlType,
    rules: 'selectRequired',
    componentProps: { dictCode: 'EXT_CONTROL', disabled: readonly },
    dependencies: {
      triggerFields: ['dataType'],
      resolve: ({ values }) => {
        const type: FieldType = values.dataType ?? model.value.dataType;
        return {
          componentProps: {
            allowedCodes: controls[type].filter(
              (control) => fixedOptions === 0 || hasOptions(control),
            ),
          },
        };
      },
    },
  },
];
for (const flag of [
  'required',
  'formVisible',
  'detailVisible',
  'listVisible',
  'queryVisible',
] as const) {
  schema.push({
    component: 'Switch',
    fieldName: flag,
    label: $t(`goods.${flag}Label`),
    defaultValue: model.value[flag],
    componentProps: { disabled: readonly },
    dependencies:
      flag === 'formVisible'
        ? {
            triggerFields: ['required'],
            resolve: ({ values }) => ({
              disabled: readonly || values.required,
            }),
          }
        : undefined,
  });
}
schema.push(
  {
    component: 'InputNumber',
    fieldName: 'sortNo',
    defaultValue: model.value.sortNo ?? 0,
    label: $t('common.field.sort'),
    componentProps: { disabled: readonly, precision: 0, class: 'w-full' },
    rules: z.number().int(),
  },
  {
    component: 'Textarea',
    fieldName: 'remark',
    label: $t('common.field.remark'),
    formItemClass: 'col-span-full',
    defaultValue: row?.remark ?? undefined,
    componentProps: { disabled: readonly, maxlength: 500, rows: 3 },
  },
);
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  schema,
  handleValuesChange(values, fields) {
    Object.assign(model.value, values);
    if (fields.includes('dataType')) {
      void form.setFieldValue('controlType', controls[model.value.dataType][0]);
    }
    if (fields.includes('required') && model.value.required) {
      void form.setFieldValue('formVisible', true);
    }
  },
});
let again = false;
async function save(continuous = false) {
  if (readonly || saving.value) return;
  const { valid } = await form.validate();
  if (!valid) return;
  Object.assign(model.value, await form.getValues());
  const error = validateConfig(model.value);
  if (error) {
    message.warning($t(`goods.${error}`));
    return;
  }
  const payload = {
    ...model.value,
    options: optionControl.value ? model.value.options : [],
  };
  await submit(
    () => saveExtFieldConfig(payload),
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
  title: $t(`goods.ext${mode}`),
  showConfirmButton: !readonly,
  confirmText: $t('common.action.save'),
  cancelText: readonly ? $t('common.action.close') : undefined,
  onBeforeClose: canClose,
  onClosed: () => emit('closed', again),
  onConfirm: () => save(),
});
onMounted(() => drawer.open());
</script>
<template>
  <Drawer>
    <Form />
    <p class="text-xs text-muted-foreground">
      {{ $t(row?.locked ? 'goods.lockHelp' : 'goods.fieldKeyHelp') }}
    </p>
    <section v-if="optionControl" class="mt-5 space-y-3">
      <div class="flex items-center justify-between">
        <strong>{{ $t('goods.options') }}</strong>
        <Button
          v-if="!readonly"
          size="small"
          @click="model.options.push({ code: '', label: '' })"
        >
          {{ $t('goods.addOption') }}
        </Button>
      </div>
      <OptionsGrid>
        <template #code="{ row: entry }">
          <Input
            v-if="model.options[entry.index]"
            :value="model.options[entry.index]?.code"
            :aria-label="$t('goods.optionCode')"
            :placeholder="$t('goods.optionCode')"
            :disabled="readonly || entry.index < fixedOptions"
            @update:value="updateOption(entry.index, 'code', $event)"
          />
        </template>
        <template #label="{ row: entry }">
          <Input
            v-if="model.options[entry.index]"
            :value="model.options[entry.index]?.label"
            :aria-label="$t('goods.optionLabel')"
            :placeholder="$t('goods.optionLabel')"
            :disabled="readonly"
            @update:value="updateOption(entry.index, 'label', $event)"
          />
        </template>
        <template #actions="{ row: entry }">
          <JoeTableAction
            v-if="!readonly && entry.index >= fixedOptions"
            align="center"
            :actions="[
              {
                type: 'delete',
                key: 'remove',
                text: $t('goods.remove'),
                onClick: () => {
                  model.options.splice(entry.index, 1);
                },
              },
            ]"
          />
        </template>
      </OptionsGrid>
    </section>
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
