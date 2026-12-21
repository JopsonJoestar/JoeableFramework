<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';
import type { VxeTableGridOptions } from '@joeable/core/adapter/vxe-table';
import type { JoeTableActionItem } from '@joeable/ui';

import type { StandardApi } from '#/api/basedata/shared/standard-data';
import type {
  StandardKind,
  StandardRow,
} from '#/api/basedata/shared/standard-data/model';
import type {
  CatalogList,
  EditorMode,
} from '#/components/basedata/use-catalog-editor';

import { ref, shallowRef } from 'vue';

import { Page } from '@vben/common-ui';

import { getEnabledFilterSchema } from '@joeable/core/adapter/form';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { Button } from 'antdv-next';

import CatalogGrid from '#/components/basedata/catalog-grid.vue';

import Trial from '../../../unit/components/unit-trial-modal.vue';
import Editor from './standard-data-editor.vue';
import ImportDialog from './standard-data-import-modal.vue';

const { kind, objectName, api } = defineProps<{
  kind: StandardKind;
  objectName: string;
  api: StandardApi;
}>();
const list = ref<CatalogList>();
const editor = shallowRef<{ mode: EditorMode; row?: StandardRow }>();
const importing = ref(false);
const { hasPermission } = useSysRights();
const prefix = `Ecwms:BaseData:${objectName}:`;
const trial = shallowRef<StandardRow>();
const sequence = ref(0);
const code = `${kind}Code` as const;
const name = `${kind}Name` as const;

function input(fieldName: string): VbenFormSchema {
  return {
    component: 'Input',
    fieldName,
    label: $t(`standard.${fieldName}`),
    componentProps: { allowClear: true },
  };
}
const schema: VbenFormSchema[] = [input(code), input(name)];
if (kind === 'unit')
  schema.push({
    component: 'JoeDictSelect',
    fieldName: 'unitType',
    label: $t('standard.unitType'),
    componentProps: { dictCode: 'UNIT_TYPE', allowClear: true },
  });
else schema.push(input('iso'));
schema.push(getEnabledFilterSchema(), input(`${name}En`));
if (kind === 'country') schema.push(input('helpCode'));
schema.push({
  component: 'RangePicker',
  formItemClass: '@[500px]:col-span-2',
  fieldName: 'period',
  label: $t('standard.period'),
  componentProps: { valueFormat: 'YYYY-MM-DD', allowClear: true },
});

const more = {
  unit: ['unitSymbol', 'decimalPlaces', 'conversionRate'],
  country: ['isoAlpha2', 'isoAlpha3', 'isoNumeric', 'helpCode'],
  currency: ['isoCode', 'isoNumeric', 'currencySymbol', 'decimalPlaces'],
};
const columns: NonNullable<VxeTableGridOptions<StandardRow>['columns']> = [
  {
    field: name,
    title: $t(`standard.${name}`),
    minWidth: 174,
    align: 'left',
    slots: { default: 'name' },
  },
];
if (kind === 'unit')
  columns.push({
    field: 'unitType',
    title: $t('standard.unitType'),
    width: 112,
    params: { dictCode: 'UNIT_TYPE' },
    slots: { default: 'dict' },
  });
for (const field of more[kind])
  columns.push({
    field,
    title: $t(`standard.${field}`),
    minWidth: field === 'conversionRate' ? 170 : 128,
    showOverflow: 'tooltip',
  });
columns.push(
  { field: `${name}En`, title: $t(`standard.${name}En`), minWidth: 175 },
  { field: 'sortNo', title: $t('common.field.sort'), width: 95 },
);

function extra(row: StandardRow): JoeTableActionItem[] {
  return kind === 'unit'
    ? [
        {
          key: 'convert',
          auth: 'Ecwms:BaseData:Unit:Convert',
          icon: 'lucide:calculator',
          text: $t('standard.trial'),
          disabled: !row.enabled || !row.conversionRate,
          onClick: () => {
            trial.value = row;
          },
        },
      ]
    : [];
}
async function open(row: StandardRow, mode: EditorMode) {
  editor.value = { mode, row: await api.detail(row) };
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
      :object-name="objectName"
      :title="$t(`standard.${kind}`)"
      :key-field="`${kind}Id`"
      :label="(row) => row[name] ?? ''"
      :read="api.page"
      :change-enabled="api.enabled"
      :columns="columns"
      :schema="schema"
      :extra="extra"
      @create="editor = { mode: 'create' }"
      @open="open"
    >
      <template #tools>
        <Button
          v-if="hasPermission(`${prefix}ImportPreview`)"
          @click="importing = true"
        >
          {{ $t('standard.importBuiltin') }}
        </Button>
      </template>
      <template #name="{ row }">
        <div class="truncate font-medium" :title="row[name]">
          {{ row[name] }}
        </div>
        <div class="text-xs tabular-nums text-muted-foreground">
          {{ row[code] }}
        </div>
      </template>
    </CatalogGrid>
    <Editor
      v-if="editor"
      :key="sequence"
      v-bind="editor"
      :kind="kind"
      :api="api"
      @closed="close"
      @saved="list?.refresh()"
    />
    <ImportDialog
      v-if="importing"
      :api="api"
      :kind="kind"
      :prefix="prefix"
      @closed="importing = false"
      @saved="list?.refresh()"
    />
    <Trial v-if="trial" :row="trial" @closed="trial = undefined" />
  </Page>
</template>
