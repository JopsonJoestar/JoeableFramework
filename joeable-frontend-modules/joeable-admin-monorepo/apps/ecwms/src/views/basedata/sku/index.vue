<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';
import type { VxeTableGridOptions } from '@joeable/core/adapter/vxe-table';

import type { SkuRow } from '#/api/basedata/sku/model';
import type { ProductQuery } from '#/components/basedata/sku-properties';
import type { CatalogList } from '#/components/basedata/use-catalog-editor';

import { computed, markRaw, ref } from 'vue';

import { Page } from '@vben/common-ui';

import { getEnabledFilterSchema } from '@joeable/core/adapter/form';
import { $t } from '@joeable/core/locales';
import { Button } from 'antdv-next';

import {
  deleteSkuById,
  getSkuById,
  getSkuPage,
  setSkuEnabled,
} from '#/api/basedata/sku';
import { CountrySelect, CustomerSelect } from '#/components/basedata';
import CatalogGrid from '#/components/basedata/catalog-grid.vue';
import {
  productFilters,
  propertyLabel,
  queryField,
  useProductFields,
} from '#/components/basedata/sku-properties';
import { useCatalogRecord } from '#/components/basedata/use-catalog-editor';

import SkuEditor from './components/sku-editor.vue';

defineOptions({ name: 'Sku' });
const list = ref<CatalogList>();
const { editor, open } = useCatalogRecord(getSkuById, () =>
  list.value?.remember(),
);
const sequence = ref(0);
const entrusterId = ref<string>();
const { configs, failed, retry } = useProductFields(() => entrusterId.value);
const textFilter = (name: string): VbenFormSchema => ({
  component: 'Input',
  fieldName: name,
  label: $t(`goods.${name}`),
  componentProps: { allowClear: true },
});
const schema = computed<VbenFormSchema[]>(() => [
  {
    component: markRaw(CustomerSelect),
    modelPropName: 'value',
    fieldName: 'entrusterId',
    label: $t('goods.entruster'),
    componentProps: { allowClear: true, customerType: 'ENTRUSTER' },
  },
  textFilter('skuCode'),
  textFilter('skuName'),
  textFilter('customerSkuCode'),
  textFilter('barcode'),
  getEnabledFilterSchema(),
  {
    component: markRaw(CountrySelect),
    modelPropName: 'value',
    fieldName: 'countryCode',
    label: $t('goods.countryCode'),
    componentProps: { allowClear: true },
  },
  textFilter('brandName'),
  textFilter('hsCode'),
  textFilter('skuCostType'),
  {
    component: 'JoeDictSelect',
    fieldName: 'expiryType',
    label: $t('goods.expiryType'),
    componentProps: { allowClear: true, dictCode: 'EXPIRY_TYPE' },
  },
  {
    component: 'RangePicker',
    formItemClass: '@[500px]:col-span-2',
    fieldName: 'created',
    label: $t('common.field.createTime'),
    componentProps: { valueFormat: 'YYYY-MM-DD', allowClear: true },
  },
  ...configs.value.filter((c) => c.queryVisible).map((c) => queryField(c)),
]);
const columns = computed<NonNullable<VxeTableGridOptions<SkuRow>['columns']>>(
  () => [
    {
      field: 'skuName',
      title: $t('goods.skuName'),
      minWidth: 205,
      align: 'left',
      slots: { default: 'name' },
    },
    {
      field: 'entrusterName',
      title: $t('goods.entruster'),
      minWidth: 155,
      align: 'left',
    },
    {
      field: 'customerSkuCode',
      title: $t('goods.customerSkuCode'),
      minWidth: 145,
    },
    { field: 'packName', title: $t('goods.defaultPack'), minWidth: 155 },
    { field: 'qtyUnit', title: $t('goods.mainUnit'), width: 105 },
    ...configs.value
      .filter((c) => c.listVisible)
      .map((c) => ({
        field: `skuExtJson.${c.fieldName}`,
        title: c.displayName,
        minWidth: 140,
        formatter: ({ row }: { row: SkuRow }) =>
          row.entrusterId === c.entrusterId
            ? propertyLabel(c, row.skuExtJson?.[c.fieldName])
            : '—',
      })),
    { field: 'skuSpec', title: $t('goods.skuSpec'), minWidth: 130 },
    {
      field: 'expiryType',
      title: $t('goods.expiryType'),
      width: 140,
      slots: { default: 'dict' },
      params: { dictCode: 'EXPIRY_TYPE' },
    },
  ],
);
function read(params: ProductQuery, signal: AbortSignal) {
  return getSkuPage(productFilters(params, configs.value), signal);
}
let changed = false;
function close(saved = false, again = false) {
  changed ||= saved;
  sequence.value++;
  editor.value = again ? { mode: 'create' } : undefined;
  if (!again) {
    void list.value?.refresh(changed);
    changed = false;
  }
}
</script>
<template>
  <Page auto-content-height>
    <div v-show="!editor" class="flex h-full min-h-0 flex-col">
      <Button v-if="failed" type="link" @click="retry">
        {{ $t('common.message.retryHint') }}
      </Button>
      <CatalogGrid
        ref="list"
        object-name="Sku"
        :title="$t('goods.skuTitle')"
        key-field="skuId"
        :label="(row) => row.skuName"
        :read="read"
        :remove="deleteSkuById"
        :change-enabled="setSkuEnabled"
        :columns="columns"
        :schema="schema"
        @open="(row, mode) => open(row.skuId, mode)"
        @create="open()"
        @entruster="(id) => (entrusterId = id)"
      >
        <template #name="{ row }">
          <div class="truncate font-medium">{{ row.skuName }}</div>
          <div class="truncate text-xs text-muted-foreground">
            {{ row.skuCode }}
          </div>
        </template>
      </CatalogGrid>
    </div>
    <SkuEditor
      v-if="editor"
      :key="sequence"
      v-bind="editor"
      :initial-client="entrusterId"
      @closed="close"
    />
  </Page>
</template>
