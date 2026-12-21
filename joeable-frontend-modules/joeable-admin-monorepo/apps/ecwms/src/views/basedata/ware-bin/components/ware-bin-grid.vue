<script setup lang="ts">
import type { VxeTableGridOptions } from '@joeable/core/adapter/vxe-table';

import type { EditorData } from '../../shared/location/warehouse-location-management';

import type {
  WareBinRow,
  WareBinSelection,
} from '#/api/basedata/ware-bin/model';

import { computed, nextTick, reactive, ref, shallowRef, watch } from 'vue';

import { Plus, RotateCw } from '@vben/icons';

import { getEnabledFilterSchema } from '@joeable/core/adapter/form';
import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { usePageQuery } from '@joeable/core/hooks/use-page-query';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { useTableActions } from '@joeable/core/hooks/use-table-actions';
import { $t } from '@joeable/core/locales';
import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { Button, Checkbox, message, Tag } from 'antdv-next';

import {
  deleteWareBinById,
  getWareBinById,
  getWareBinPage,
  setWareBinEnabled,
} from '#/api/basedata/ware-bin';

import Audit from '../../shared/location/components/warehouse-location-audit.vue';
import {
  binPrefix,
  useLocationActions,
} from '../../shared/location/warehouse-location-management';
import { toggleSelection } from '../ware-bin-batch';
import BatchCreate from './ware-bin-batch-create-drawer.vue';
import BatchUpdate from './ware-bin-batch-update-drawer.vue';
import Editor from './ware-bin-editor.vue';

const props = defineProps<{ warehouseId: string; wareZoneId?: string }>();
const { hasPermission } = useSysRights();
const batchAllowed = hasPermission(`${binPrefix}BatchUpdate`);
const { actionWidth, maxVisible } = useTableActions('compact');
const editor = shallowRef<EditorData<WareBinRow>>();
const creatingBatch = ref(false);
const updating = shallowRef<WareBinSelection[]>();
let nextZone: string | undefined;
const editorZone = ref<string>();
// 仓库切换时上层以仓库 ID 重建实例，库区和分页切换则保留勾选。
const selection = reactive(new Map<string, WareBinSelection>());
const currentRows = shallowRef<WareBinRow[]>([]);
const selectedHere = computed(
  () => currentRows.value.filter((row) => selection.has(row.wareBinId)).length,
);
function toggle(items: WareBinSelection[], checked: boolean) {
  if (!toggleSelection(selection, items, checked))
    message.warning($t('warehouse.limit'));
}
const columns = computed<VxeTableGridOptions<WareBinRow>['columns']>(() => [
  {
    field: 'selection',
    visible: batchAllowed,
    width: 48,
    slots: { header: 'selectAll', default: 'select' },
  },
  {
    field: 'wareBinName',
    title: $t('warehouse.wareBinName'),
    minWidth: 175,
    slots: { default: 'identity' },
  },
  { field: 'wareZoneName', title: $t('warehouse.wareZoneId'), minWidth: 120 },
  {
    field: 'wareBinType',
    title: $t('warehouse.wareBinType'),
    minWidth: 124,
    slots: { default: 'type' },
  },
  {
    field: 'wareBinBarcode',
    title: $t('warehouse.wareBinBarcode'),
    minWidth: 152,
  },
  {
    field: 'enabled',
    title: $t('common.field.status'),
    width: 90,
    slots: { default: 'status' },
  },
  ...[
    'putOrder',
    'pickOrder',
    'wareBinRow',
    'wareBinColumn',
    'wareBinLayer',
    'maxQty',
    'maxWeight',
    'maxArea',
    'maxVolume',
    'maxPalletQty',
  ].map((field) => ({
    field,
    title: $t(`warehouse.${field}`),
    minWidth: 114,
    visible: false,
  })),
  {
    field: 'createTime',
    title: $t('common.field.createTime'),
    width: 156,
    slots: { default: 'created' },
  },
  {
    field: 'updateTime',
    title: $t('common.field.updateTime'),
    width: 156,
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
  wareBinCode?: string;
  wareBinName?: string;
  wareBinBarcode?: string;
  wareBinType?: string;
  enabled?: number;
}
const { gridClass, loadingRows, proxyConfig, failed } = usePageQuery(
  async (page, values: Filters, signal) => {
    const result = await getWareBinPage(
      {
        warehouseId: props.warehouseId,
        wareZoneId: props.wareZoneId,
        wareBinCode: values.wareBinCode || undefined,
        wareBinName: values.wareBinName || undefined,
        wareBinBarcode: values.wareBinBarcode || undefined,
        wareBinType: values.wareBinType || undefined,
        enabled:
          typeof values.enabled === 'number' ? values.enabled === 1 : undefined,
        page: page.currentPage,
        pageSize: page.pageSize,
      },
      signal,
    );
    if (!signal.aborted) currentRows.value = result.items ?? [];
    return result;
  },
);
const [Grid, grid] = useVbenVxeGrid<WareBinRow>({
  gridClass,
  tableTitle: $t('warehouse.bins'),
  formOptions: {
    handleReset: reset,
    schema: [
      {
        fieldName: 'wareBinCode',
        component: 'Input',
        label: $t('warehouse.wareBinCode'),
        componentProps: { allowClear: true, maxlength: 50 },
      },
      {
        fieldName: 'wareBinName',
        component: 'Input',
        label: $t('warehouse.wareBinName'),
        componentProps: { allowClear: true, maxlength: 100 },
      },
      {
        fieldName: 'wareBinBarcode',
        component: 'Input',
        label: $t('warehouse.wareBinBarcode'),
        componentProps: { allowClear: true, maxlength: 100 },
      },
      {
        fieldName: 'wareBinType',
        component: 'JoeDictSelect',
        label: $t('warehouse.wareBinType'),
        componentProps: { dictCode: 'WARE_BIN_TYPE', allowClear: true },
      },
      getEnabledFilterSchema(),
    ],
  },
  gridOptions: {
    cellConfig: { height: 60 },
    height: 'auto',
    rowConfig: { isHover: true, keyField: 'wareBinId' },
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
watch(failed, (value) => {
  if (value) currentRows.value = [];
});
watch(columns, (value) => grid.setGridOptions({ columns: value }));
watch(
  () => props.wareZoneId,
  () => {
    void grid.reload();
  },
);
async function reset(): Promise<void> {
  await grid.formApi.reset();
  await grid.formApi.validateAndSubmit();
}
const actions = useLocationActions<WareBinRow>(
  binPrefix,
  (row) => row.wareBinName,
  async (row, mode) => {
    editor.value = { mode, row: await getWareBinById(row.wareBinId) };
  },
  deleteWareBinById,
  setWareBinEnabled,
  (row) => {
    selection.delete(row.wareBinId);
    void grid.query();
  },
);
function saved(again: boolean, zoneId: string) {
  if (editor.value?.row) selection.delete(editor.value.row.wareBinId);
  nextZone = again ? zoneId : undefined;
  void grid.query();
}
async function closed() {
  editor.value = undefined;
  await nextTick();
  editorZone.value = nextZone;
  if (nextZone) editor.value = { mode: 'create' };
  nextZone = undefined;
}
function batchSaved() {
  selection.clear();
  void grid.query();
}
</script>
<template>
  <div class="@container flex min-h-[600px] min-w-0 flex-1 flex-col lg:min-h-0">
    <div
      class="mb-2 flex shrink-0 flex-wrap items-center gap-2 rounded-lg border bg-card p-2"
    >
      <Button
        v-if="hasPermission(`${binPrefix}Create`)"
        type="primary"
        @click="editor = { mode: 'create' }"
      >
        <template #icon>
          <Plus class="size-4" />
        </template>
        {{ $t('warehouse.newBin') }}
      </Button>
      <Button
        v-if="hasPermission(`${binPrefix}BatchCreate`)"
        @click="creatingBatch = true"
      >
        {{ $t('warehouse.batchCreate') }}
      </Button>
      <template v-if="batchAllowed">
        <Button
          :disabled="selection.size === 0"
          @click="updating = [...selection.values()]"
        >
          {{ $t('warehouse.batchUpdate') }}
        </Button>
        <span class="text-xs tabular-nums text-muted-foreground">
          {{ $t('warehouse.selected', { count: selection.size }) }}
        </span>
        <Button
          v-if="selection.size"
          type="link"
          size="small"
          @click="selection.clear()"
        >
          {{ $t('common.action.clear') }}
        </Button>
      </template>
    </div>
    <div class="min-h-0 min-w-0 flex-1">
      <Grid>
        <template #toolbar-tools>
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
        <template #selectAll>
          <Checkbox
            :disabled="loadingRows || !currentRows.length"
            :aria-label="$t('warehouse.selection')"
            :checked="
              !!currentRows.length && selectedHere === currentRows.length
            "
            :indeterminate="
              selectedHere > 0 && selectedHere < currentRows.length
            "
            @update:checked="(checked) => toggle(currentRows, checked)"
          />
        </template>
        <template #select="{ row }">
          <Checkbox
            :aria-label="row.wareBinCode"
            :checked="selection.has(row.wareBinId)"
            @update:checked="(checked) => toggle([row], checked)"
          />
        </template>
        <template #identity="{ row }">
          <div class="text-start">
            <div class="truncate font-medium">
              {{ row.wareBinName }}
            </div>
            <div class="truncate text-xs text-muted-foreground">
              {{ row.wareBinCode }}
            </div>
          </div>
        </template>
        <template #type="{ row }">
          <JoeDictTag dict-code="WARE_BIN_TYPE" :code="row.wareBinType" />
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
            :actions="actions(row)"
            :max-visible="maxVisible ?? 2"
            align="center"
            :more-text="$t('common.action.more')"
          />
        </template>
      </Grid>
    </div>
    <Editor
      v-if="editor"
      v-bind="editor"
      :warehouse-id="warehouseId"
      :ware-zone-id="editorZone || wareZoneId"
      @closed="closed"
      @saved="saved"
    />
    <BatchCreate
      v-if="creatingBatch"
      :warehouse-id="warehouseId"
      :ware-zone-id="wareZoneId"
      @closed="creatingBatch = false"
      @saved="grid.query()"
    />
    <BatchUpdate
      v-if="updating"
      :warehouse-id="warehouseId"
      :items="updating"
      @closed="updating = undefined"
      @saved="batchSaved"
    />
  </div>
</template>
