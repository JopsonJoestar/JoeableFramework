<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';
import type { VxeTableGridOptions } from '@joeable/core/adapter/vxe-table';

import type { VehicleQuery, VehicleRow } from '#/api/basedata/vehicle/model';
import type {
  CatalogList,
  EditorMode,
} from '#/components/basedata/use-catalog-editor';

import { onScopeDispose, ref, shallowRef } from 'vue';

import { Page } from '@vben/common-ui';

import { getEnabledFilterSchema } from '@joeable/core/adapter/form';
import { $t } from '@joeable/core/locales';
import { JoeDictTag } from '@joeable/ui';

import {
  deleteVehicleById,
  getVehicleById,
  getVehiclePage,
  setVehicleEnabled,
} from '#/api/basedata/vehicle';
import CatalogGrid from '#/components/basedata/catalog-grid.vue';

import VehicleEditor from './components/vehicle-editor.vue';

defineOptions({ name: 'Vehicle' });
const list = ref<CatalogList>();
const editor = shallowRef<{ mode: EditorMode; row?: VehicleRow }>();
const sequence = ref(0);
let pending: AbortController | undefined;
onScopeDispose(() => pending?.abort());

const schema: VbenFormSchema[] = [
  {
    fieldName: 'vehicleNo',
    label: $t('partner.vehicleNo'),
    component: 'Input',
    componentProps: { allowClear: true },
  },
  {
    fieldName: 'vehicleType',
    label: $t('partner.vehicleType'),
    component: 'JoeDictSelect',
    componentProps: { allowClear: true, dictCode: 'VEHICLE_TYPE' },
  },
  getEnabledFilterSchema(),
  {
    fieldName: 'companyName',
    label: $t('partner.companyName'),
    component: 'Input',
    componentProps: { allowClear: true },
  },
  {
    fieldName: 'driverName',
    label: $t('partner.driverName'),
    component: 'Input',
    componentProps: { allowClear: true },
  },
  {
    fieldName: 'driverPhone',
    label: $t('partner.driverPhone'),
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
const columns: NonNullable<VxeTableGridOptions<VehicleRow>['columns']> = [
  {
    field: 'vehicleNo',
    title: $t('partner.plateAndType'),
    minWidth: 188,
    align: 'left',
    slots: { default: 'name' },
  },
  {
    field: 'companyName',
    title: $t('partner.companyName'),
    minWidth: 190,
    align: 'left',
  },
  { field: 'driverName', title: $t('partner.driverName'), minWidth: 122 },
  { field: 'driverPhone', title: $t('partner.driverPhone'), minWidth: 144 },
  { field: 'driverIdCard', title: $t('partner.driverIdCard'), minWidth: 142 },
  {
    field: 'vehicleWeight',
    title: $t('partner.vehicleWeight'),
    minWidth: 135,
    formatter: ({ row }) =>
      row.vehicleWeight === null || row.vehicleWeight === undefined
        ? '—'
        : `${row.vehicleWeight} ${row.weightUnit ?? ''}`,
  },
];
type Filters = VehicleQuery & { created?: string[] };
function read({ created, ...params }: Filters, signal: AbortSignal) {
  return getVehiclePage(
    { ...params, createStart: created?.[0], createEnd: created?.[1] },
    signal,
  );
}
async function open(row: VehicleRow, mode: EditorMode) {
  pending?.abort();
  const request = new AbortController();
  pending = request;
  try {
    const detail = await getVehicleById(row.vehicleId, request.signal);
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
function close(again: boolean) {
  sequence.value++;
  editor.value = again ? { mode: 'create' } : undefined;
}
</script>
<template>
  <Page auto-content-height>
    <CatalogGrid
      ref="list"
      object-name="Vehicle"
      :title="$t('partner.vehicle')"
      key-field="vehicleId"
      :label="(row) => row.vehicleNo"
      :read="read"
      :columns="columns"
      :schema="schema"
      :change-enabled="setVehicleEnabled"
      :remove="deleteVehicleById"
      @create="create"
      @open="open"
    >
      <template #name="{ row }">
        <div class="flex min-w-0 flex-col items-start gap-0.5 leading-5">
          <span class="max-w-full truncate font-medium" :title="row.vehicleNo">
            {{ row.vehicleNo }}
          </span>
          <JoeDictTag dict-code="VEHICLE_TYPE" :code="row.vehicleType" />
        </div>
      </template>
    </CatalogGrid>
    <VehicleEditor
      v-if="editor"
      :key="sequence"
      v-bind="editor"
      @closed="close"
      @saved="list?.refresh()"
    />
  </Page>
</template>
