<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';
import type { VxeTableGridOptions } from '@joeable/core/adapter/vxe-table';

import type {
  CustomerDetail,
  CustomerQuery,
  CustomerRow,
} from '#/api/basedata/customer/model';
import type {
  CatalogList,
  EditorMode,
} from '#/components/basedata/use-catalog-editor';

import { markRaw, onScopeDispose, ref, shallowRef } from 'vue';

import { Page } from '@vben/common-ui';

import { getEnabledFilterSchema } from '@joeable/core/adapter/form';
import { $t } from '@joeable/core/locales';
import { JoeDictTag } from '@joeable/ui';

import {
  deleteCustomerById,
  getCustomerById,
  getCustomerPage,
  setCustomerEnabled,
} from '#/api/basedata/customer';
import {
  CountrySelect,
  CustomerSelect,
  OrgSelect,
} from '#/components/basedata';
import CatalogGrid from '#/components/basedata/catalog-grid.vue';

import CustomerEditor from './components/customer-editor.vue';

defineOptions({ name: 'Customer' });
const list = ref<CatalogList>();
const editor = shallowRef<{ mode: EditorMode; row?: CustomerDetail }>();
const sequence = ref(0);
let pending: AbortController | undefined;
onScopeDispose(() => pending?.abort());

const schema: VbenFormSchema[] = [
  {
    fieldName: 'customerCode',
    label: $t('partner.customerCode'),
    component: 'Input',
    componentProps: { allowClear: true },
  },
  {
    fieldName: 'customerName',
    label: $t('partner.customerName'),
    component: 'Input',
    componentProps: { allowClear: true },
  },
  {
    fieldName: 'customerType',
    label: $t('partner.customerType'),
    component: 'JoeDictSelect',
    componentProps: { allowClear: true, dictCode: 'CUSTOMER_TYPE' },
  },
  getEnabledFilterSchema(),
  {
    fieldName: 'sysOrgId',
    label: $t('partner.sysOrgId'),
    component: markRaw(OrgSelect),
    modelPropName: 'value',
    componentProps: { allowClear: true },
  },
  {
    fieldName: 'parentCustomerId',
    label: $t('partner.parentCustomerId'),
    component: markRaw(CustomerSelect),
    modelPropName: 'value',
    componentProps: { allowClear: true },
  },
  {
    fieldName: 'countryCode',
    label: $t('partner.countryCode'),
    component: markRaw(CountrySelect),
    modelPropName: 'value',
    componentProps: { allowClear: true },
  },
  {
    fieldName: 'internal',
    label: $t('partner.internal'),
    component: 'Select',
    componentProps: {
      allowClear: true,
      options: [
        { label: $t('common.status.yes'), value: 1 },
        { label: $t('common.status.no'), value: 0 },
      ],
    },
  },
  {
    fieldName: 'helpCode',
    label: $t('partner.helpCode'),
    component: 'Input',
    componentProps: { allowClear: true },
  },
  {
    component: 'RangePicker',
    formItemClass: '@[500px]:col-span-2',
    fieldName: 'created',
    label: $t('common.field.createTime'),
    componentProps: { allowClear: true, valueFormat: 'YYYY-MM-DD' },
  },
];
const columns: NonNullable<VxeTableGridOptions<CustomerRow>['columns']> = [
  {
    field: 'customerName',
    title: $t('partner.sameCode'),
    minWidth: 215,
    align: 'left',
    slots: { default: 'name' },
  },
  {
    field: 'customerTypes',
    title: $t('partner.customerTypes'),
    minWidth: 252,
    align: 'left',
    slots: { default: 'roles' },
  },
  { field: 'countryCode', title: $t('partner.countryCode'), width: 104 },
  {
    field: 'internal',
    title: $t('partner.internal'),
    width: 124,
    formatter: ({ row }) =>
      $t(row.internal ? 'common.status.yes' : 'common.status.no'),
  },
  { field: 'helpCode', title: $t('partner.helpCode'), minWidth: 122 },
];
type Filters = Omit<CustomerQuery, 'internal'> & {
  created?: string[];
  internal?: number;
};
function read({ created, internal, ...params }: Filters, signal: AbortSignal) {
  return getCustomerPage(
    {
      ...params,
      internal: typeof internal === 'number' ? internal === 1 : undefined,
      createStart: created?.[0],
      createEnd: created?.[1],
    },
    signal,
  );
}
async function open(row: CustomerRow, mode: EditorMode) {
  pending?.abort();
  const request = new AbortController();
  pending = request;
  try {
    const detail = await getCustomerById(row.customerId, request.signal);
    if (request.signal.aborted) return;
    list.value?.remember();
    editor.value = { mode, row: detail };
  } catch (error) {
    if (!request.signal.aborted) throw error;
  }
}
function create() {
  pending?.abort();
  list.value?.remember();
  editor.value = { mode: 'create' };
}
let changes = false;
function close(saved: boolean, again = false) {
  changes ||= saved;
  sequence.value++;
  editor.value = again ? { mode: 'create' } : undefined;
  if (!again) {
    void list.value?.refresh(changes);
    changes = false;
  }
}
</script>
<template>
  <Page auto-content-height>
    <CatalogGrid
      v-show="!editor"
      ref="list"
      object-name="Customer"
      :title="$t('partner.customer')"
      key-field="customerId"
      :label="(row) => row.customerName"
      :read="read"
      :columns="columns"
      :schema="schema"
      :change-enabled="setCustomerEnabled"
      :remove="deleteCustomerById"
      @create="create"
      @open="open"
    >
      <template #name="{ row }">
        <div class="flex min-w-0 flex-col items-start gap-0.5 leading-5">
          <span
            class="max-w-full truncate font-medium"
            :title="row.customerName"
          >
            {{ row.customerName }}
          </span>
          <span
            class="max-w-full truncate text-xs text-muted-foreground"
            :title="row.customerCode"
          >
            {{ row.customerCode }}
          </span>
        </div>
      </template>
      <template #roles="{ row }">
        <div class="flex flex-wrap gap-y-1">
          <JoeDictTag
            v-for="role in row.customerTypes"
            :key="role"
            dict-code="CUSTOMER_TYPE"
            :code="role"
          />
        </div>
      </template>
    </CatalogGrid>
    <CustomerEditor
      v-if="editor"
      :key="sequence"
      v-bind="editor"
      @closed="close"
    />
  </Page>
</template>
