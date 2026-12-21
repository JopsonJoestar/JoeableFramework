<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';
import type { VxeTableGridOptions } from '@joeable/core/adapter/vxe-table';

import type { ExtFieldConfigRow } from '#/api/basedata/ext-field-config/model';
import type { CatalogList } from '#/components/basedata/use-catalog-editor';

import { markRaw, ref } from 'vue';

import { Page } from '@vben/common-ui';

import { getEnabledFilterSchema } from '@joeable/core/adapter/form';
import { $t } from '@joeable/core/locales';

import {
  deleteExtFieldConfigById,
  getExtFieldConfigById,
  getExtFieldConfigPage,
  setExtFieldConfigEnabled,
} from '#/api/basedata/ext-field-config';
import { CustomerSelect } from '#/components/basedata';
import CatalogGrid from '#/components/basedata/catalog-grid.vue';
import { useCatalogRecord } from '#/components/basedata/use-catalog-editor';

import ExtFieldEditor from './components/ext-field-config-editor.vue';
import { scalarTypes } from './ext-field-config-schema';

defineOptions({ name: 'ExtFieldConfig' });
const list = ref<CatalogList>();
const { editor, open } = useCatalogRecord(getExtFieldConfigById);
const sequence = ref(0);
const schema: VbenFormSchema[] = [
  {
    component: markRaw(CustomerSelect),
    modelPropName: 'value',
    fieldName: 'entrusterId',
    label: $t('goods.entruster'),
    componentProps: { allowClear: true, customerType: 'ENTRUSTER' },
  },
  {
    component: 'JoeDictSelect',
    fieldName: 'extScope',
    label: $t('goods.extScope'),
    componentProps: { dictCode: 'EXT_SCOPE', allowClear: true },
  },
  {
    component: 'Input',
    fieldName: 'displayName',
    label: $t('goods.displayName'),
    componentProps: { allowClear: true },
  },
  {
    component: 'Input',
    fieldName: 'fieldName',
    label: $t('goods.fieldName'),
    componentProps: { allowClear: true },
  },
  {
    component: 'JoeDictSelect',
    fieldName: 'dataType',
    label: $t('goods.dataType'),
    componentProps: {
      dictCode: 'DATA_TYPE',
      allowClear: true,
      allowedCodes: scalarTypes,
    },
  },
  getEnabledFilterSchema(),
];
const columns: NonNullable<VxeTableGridOptions<ExtFieldConfigRow>['columns']> =
  [
    {
      field: 'displayName',
      title: $t('goods.displayName'),
      minWidth: 180,
      align: 'left',
      slots: { default: 'name' },
    },
    { field: 'entrusterName', title: $t('goods.entruster'), minWidth: 150 },
    {
      field: 'extScope',
      title: $t('goods.extScope'),
      width: 135,
      slots: { default: 'dict' },
      params: { dictCode: 'EXT_SCOPE' },
    },
    {
      field: 'dataType',
      title: $t('goods.dataType'),
      width: 115,
      slots: { default: 'dict' },
      params: { dictCode: 'DATA_TYPE' },
    },
    {
      field: 'controlType',
      title: $t('goods.controlType'),
      width: 140,
      slots: { default: 'dict' },
      params: { dictCode: 'EXT_CONTROL' },
    },
    {
      field: 'locked',
      title: $t('goods.locked'),
      width: 100,
      formatter: ({ row }) =>
        $t(row.locked ? 'common.status.yes' : 'common.status.no'),
    },
    { field: 'sortNo', title: $t('common.field.sort'), width: 88 },
  ];
function close(again: boolean) {
  sequence.value++;
  editor.value = again ? { mode: 'create' } : undefined;
}
</script>
<template>
  <Page auto-content-height>
    <CatalogGrid
      ref="list"
      object-name="ExtFieldConfig"
      :title="$t('goods.extTitle')"
      key-field="extFieldConfigId"
      :label="(row) => row.displayName"
      :read="getExtFieldConfigPage"
      :remove="deleteExtFieldConfigById"
      :change-enabled="setExtFieldConfigEnabled"
      :columns="columns"
      :schema="schema"
      @open="(row, mode) => open(row.extFieldConfigId, mode)"
      @create="open()"
    >
      <template #name="{ row }">
        <div class="truncate font-medium">{{ row.displayName }}</div>
        <div class="truncate text-xs text-muted-foreground">
          {{ row.fieldName }}
        </div>
      </template>
    </CatalogGrid>
    <ExtFieldEditor
      v-if="editor"
      :key="sequence"
      v-bind="editor"
      @closed="close"
      @saved="list?.refresh()"
    />
  </Page>
</template>
