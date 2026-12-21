<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';
import type { VxeTableGridOptions } from '@joeable/core/adapter/vxe-table';
import type { JoeTableActionItem } from '@joeable/ui';

import type { PackRow } from '#/api/basedata/pack/model';
import type { CatalogList } from '#/components/basedata/use-catalog-editor';

import { markRaw, ref, shallowRef } from 'vue';

import { Page } from '@vben/common-ui';

import { getEnabledFilterSchema } from '@joeable/core/adapter/form';
import { $t } from '@joeable/core/locales';

import {
  deletePackById,
  getPackById,
  getPackPage,
  setPackEnabled,
} from '#/api/basedata/pack';
import { UnitSelect } from '#/components/basedata';
import CatalogGrid from '#/components/basedata/catalog-grid.vue';
import { useCatalogRecord } from '#/components/basedata/use-catalog-editor';

import PackEditor from './components/pack-editor.vue';
import PackTrial from './components/pack-trial-modal.vue';

defineOptions({ name: 'Pack' });
const list = ref<CatalogList>();
const { editor, open } = useCatalogRecord(getPackById);
const trial = shallowRef<PackRow>();
const sequence = ref(0);
const schemas: VbenFormSchema[] = [
  {
    component: 'Input',
    fieldName: 'packName',
    label: $t('goods.packName'),
    componentProps: { allowClear: true },
  },
  {
    component: markRaw(UnitSelect),
    modelPropName: 'value',
    fieldName: 'mainUnit',
    label: $t('goods.mainUnit'),
    componentProps: { allowClear: true },
  },
  getEnabledFilterSchema(),
];
const columns: NonNullable<VxeTableGridOptions<PackRow>['columns']> = [
  {
    field: 'packName',
    title: $t('goods.packName'),
    minWidth: 180,
    align: 'left',
  },
  { field: 'mainUnit', title: $t('goods.mainUnit'), width: 100 },
  ...(['inner', 'outer', 'pallet'] as const).map((level) => ({
    field: `${level}Qty`,
    title: $t(`goods.${level}`),
    minWidth: 145,
    formatter: ({ row }: { row: PackRow }) =>
      row[`${level}Unit`]
        ? `1 ${row[`${level}Unit`]} = ${row[`${level}Qty`]} ${row.mainUnit}`
        : '—',
  })),
  { field: 'remark', title: $t('common.field.remark'), minWidth: 150 },
];
function extra(row: PackRow): JoeTableActionItem[] {
  return [
    {
      key: 'convert',
      text: $t('goods.convert'),
      icon: 'lucide:calculator',
      auth: 'Ecwms:BaseData:Pack:Convert',
      disabled: !row.enabled,
      onClick: () => {
        trial.value = row;
      },
    },
  ];
}
function close(again: boolean) {
  sequence.value++;
  editor.value = again ? { mode: 'create' } : undefined;
}
</script>
<template>
  <Page auto-content-height>
    <CatalogGrid
      ref="list"
      object-name="Pack"
      :title="$t('goods.packTitle')"
      key-field="packId"
      :label="(row) => row.packName"
      :read="getPackPage"
      :remove="deletePackById"
      :change-enabled="setPackEnabled"
      :columns="columns"
      :schema="schemas"
      :extra="extra"
      @open="(row, mode) => open(row.packId, mode)"
      @create="open()"
    />
    <PackEditor
      v-if="editor"
      :key="sequence"
      v-bind="editor"
      @closed="close"
      @saved="list?.refresh()"
    />
    <PackTrial v-if="trial" :row="trial" @closed="trial = undefined" />
  </Page>
</template>
