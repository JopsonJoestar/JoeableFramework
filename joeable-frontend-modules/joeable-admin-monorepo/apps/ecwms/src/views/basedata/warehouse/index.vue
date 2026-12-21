<script setup lang="ts">
import type { VxeTableGridOptions } from '@joeable/core/adapter/vxe-table';

import type { EditorData } from '../shared/location/warehouse-location-management';

import type { WarehouseRow } from '#/api/basedata/warehouse/model';

import { computed, nextTick, shallowRef, watch } from 'vue';

import { Page } from '@vben/common-ui';
import { Plus, RotateCw } from '@vben/icons';

import { getEnabledFilterSchema } from '@joeable/core/adapter/form';
import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { usePageQuery } from '@joeable/core/hooks/use-page-query';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { useTableActions } from '@joeable/core/hooks/use-table-actions';
import { $t } from '@joeable/core/locales';
import { JoeTableAction } from '@joeable/ui';
import { Button, Tag } from 'antdv-next';

import {
  deleteWarehouseById,
  getWarehouseById,
  getWarehousePage,
  setWarehouseEnabled,
} from '#/api/basedata/warehouse';
import { OrgSelect } from '#/components/basedata';

import Audit from '../shared/location/components/warehouse-location-audit.vue';
import {
  binPrefix,
  useLocationActions,
  warehousePrefix,
} from '../shared/location/warehouse-location-management';
import Editor from './components/warehouse-editor.vue';
import Locations from './components/warehouse-location-panel.vue';

defineOptions({ name: 'Warehouse' });
const { hasPermission } = useSysRights();
const location = shallowRef<WarehouseRow>();
let savedScroll: { scrollLeft: number; scrollTop: number };
async function backToList() {
  location.value = undefined;
  await nextTick();
  await grid.grid.scrollTo(savedScroll.scrollLeft, savedScroll.scrollTop);
}
const { actionWidth, maxVisible } = useTableActions();
const editor = shallowRef<EditorData<WarehouseRow>>();
let again = false;
const columns = computed<VxeTableGridOptions<WarehouseRow>['columns']>(() => [
  {
    field: 'warehouseName',
    title: $t('warehouse.warehouseName'),
    minWidth: 188,
    slots: { default: 'identity' },
  },
  {
    field: 'sysOrgName',
    title: $t('common.field.organization'),
    minWidth: 165,
  },
  { field: 'timeZone', title: $t('warehouse.timeZone'), minWidth: 144 },
  {
    field: 'enabled',
    title: $t('common.field.status'),
    width: 94,
    slots: { default: 'status' },
  },
  {
    field: 'recordCode',
    title: $t('warehouse.recordCode'),
    minWidth: 150,
    visible: false,
  },
  {
    field: 'customsEmsNo',
    title: $t('warehouse.customsEmsNo'),
    minWidth: 180,
    visible: false,
  },
  {
    field: 'createTime',
    title: $t('common.field.createTime'),
    width: 158,
    slots: { default: 'created' },
  },
  {
    field: 'updateTime',
    title: $t('common.field.updateTime'),
    width: 158,
    slots: { default: 'updated' },
  },
  {
    field: 'operation',
    title: $t('common.field.operation'),
    fixed: 'right',
    width: actionWidth.value,
    slots: { default: 'actions' },
  },
]);
interface Filters {
  warehouseCode?: string;
  warehouseName?: string;
  enabled?: number;
  sysOrgId?: string;
}
const { gridClass, loadingRows, proxyConfig, failed } = usePageQuery(
  (page, values: Filters, signal) =>
    getWarehousePage(
      {
        warehouseCode: values.warehouseCode || undefined,
        warehouseName: values.warehouseName || undefined,
        sysOrgId: values.sysOrgId || undefined,
        enabled:
          typeof values.enabled === 'number' ? values.enabled === 1 : undefined,
        page: page.currentPage,
        pageSize: page.pageSize,
      },
      signal,
    ),
);
const [Grid, grid] = useVbenVxeGrid<WarehouseRow>({
  gridClass,
  tableTitle: $t('warehouse.warehouse'),
  formOptions: {
    handleReset: reset,
    schema: [
      {
        fieldName: 'warehouseCode',
        component: 'Input',
        label: $t('warehouse.warehouseCode'),
        componentProps: { allowClear: true, maxlength: 50 },
      },
      {
        fieldName: 'warehouseName',
        component: 'Input',
        label: $t('warehouse.warehouseName'),
        componentProps: { allowClear: true, maxlength: 100 },
      },
      getEnabledFilterSchema(),
      {
        fieldName: 'sysOrgId',
        component: OrgSelect,
        label: $t('common.field.organization'),
        componentProps: { allowClear: true },
      },
    ],
  },
  gridOptions: {
    cellConfig: { height: 60 },
    height: 'auto',
    rowConfig: { isHover: true, keyField: 'warehouseId' },
    pagerConfig: {
      enabled: true,
      pagerCount: 5,
      pageSize: 20,
      pageSizes: [10, 20, 50, 100],
    },
    proxyConfig: proxyConfig((): Filters =>
      grid.formApi.getLatestSubmissionValues(),
    ),
    columns: columns.value,
  },
});
watch(loadingRows, (value) => grid.setLoading(value));
watch(columns, (value) => grid.setGridOptions({ columns: value }));
async function reset(): Promise<void> {
  await grid.formApi.reset();
  await grid.formApi.validateAndSubmit();
}
const rowActions = useLocationActions<WarehouseRow>(
  warehousePrefix,
  (row) => row.warehouseName,
  async (row, mode) => {
    editor.value = { mode, row: await getWarehouseById(row.warehouseId) };
  },
  deleteWarehouseById,
  setWarehouseEnabled,
  () => void grid.query(),
);
function actionsFor(row: WarehouseRow) {
  return rowActions(row, [
    {
      key: 'bins',
      text: $t('warehouse.wareBin'),
      auth: `${binPrefix}Page`,
      onClick: () => {
        savedScroll = grid.grid.getScroll();
        location.value = row;
      },
    },
  ]);
}
function saved(continueAdding: boolean) {
  again = continueAdding;
  void grid.query();
}
async function closed() {
  editor.value = undefined;
  await nextTick();
  if (again) editor.value = { mode: 'create' };
  again = false;
}
</script>
<template>
  <Page auto-content-height>
    <Locations v-if="location" :warehouse="location" @back="backToList" />
    <div v-show="!location" class="@container h-full min-h-0 min-w-0">
      <Grid>
        <template #empty>
          <Button v-if="failed" type="link" @click="grid.query()">
            {{ $t('common.message.retryHint') }}
          </Button>
          <span v-else-if="!loadingRows">{{
            $t('common.message.noMatches')
          }}</span>
        </template>
        <template #toolbar-tools>
          <Button
            v-if="hasPermission(`${warehousePrefix}Create`)"
            type="primary"
            @click="editor = { mode: 'create' }"
          >
            <template #icon>
              <Plus class="size-4" />
            </template>
            {{ $t('warehouse.newWarehouse') }}
          </Button>
          <Button
            type="text"
            :title="$t('common.action.refresh')"
            @click="grid.query()"
          >
            <template #icon>
              <RotateCw class="size-4" />
            </template>
          </Button>
        </template>
        <template #identity="{ row }">
          <div class="text-start">
            <div class="truncate font-medium">
              {{ row.warehouseName }}
            </div>
            <div class="truncate text-xs text-muted-foreground">
              {{ row.warehouseCode }}
            </div>
          </div>
        </template>
        <template #status="{ row }">
          <Tag :color="row.enabled ? 'green' : undefined">
            {{
              $t(
                row.enabled
                  ? 'common.status.enabled'
                  : 'common.status.disabled',
              )
            }}
          </Tag>
        </template>
        <template #created="{ row }">
          <Audit :row="row" />
        </template>
        <template #updated="{ row }">
          <Audit :row="row" updated />
        </template>
        <template #actions="{ row }">
          <JoeTableAction
            :has-permission="hasPermission"
            :actions="actionsFor(row)"
            :max-visible="maxVisible"
            align="center"
            :more-text="$t('common.action.more')"
          />
        </template>
      </Grid>
    </div>
    <Editor v-if="editor" v-bind="editor" @closed="closed" @saved="saved" />
  </Page>
</template>
