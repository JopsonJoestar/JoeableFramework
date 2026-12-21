<script setup lang="ts">
import type { VxeTableGridOptions } from '@joeable/core/adapter/vxe-table';
import type { JoeTableActionItem } from '@joeable/ui';

import type { LocinTotals } from '#/api/locin/shared/document/model';
import type { Change } from '#/api/shared/document/model';
import type { EditorMode } from '#/components/basedata/use-catalog-editor';
import type {
  DocumentRow,
  DocumentType,
} from '#/views/locin/shared/document/locin-document';

import {
  computed,
  nextTick,
  onScopeDispose,
  ref,
  shallowRef,
  watch,
} from 'vue';
import { useRoute, useRouter } from 'vue-router';

import { Page } from '@vben/common-ui';
import { Plus, RotateCw } from '@vben/icons';
import { usePreferences } from '@vben/preferences';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { usePageQuery } from '@joeable/core/hooks/use-page-query';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { useTableActions } from '@joeable/core/hooks/use-table-actions';
import { $t } from '@joeable/core/locales';
import { formatDateTime } from '@joeable/core/utils/date-util';
import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { Button, message, Modal } from 'antdv-next';

import { locinJobApi } from '#/api/locin/job';
import { availableItems, locinOrderApi } from '#/api/locin/order';
import { pendingField } from '#/components/dashboard/pending-task-field';

import { useLocinOrderPrint } from '../../../order/use-locin-order-print';
import { byUnit } from '../locin-document-draft';
import { filters, label, queryFilters } from '../locin-document-fields';
import DocumentEditor from './locin-document-editor.vue';

const props = defineProps<{ type: DocumentType }>();
const { canPrintOrder, printing, printOrder } = useLocinOrderPrint();
const job = props.type === 'job';
const api = job ? locinJobApi : locinOrderApi;
const name = job ? 'LocinJob' : 'LocinOrder';
const prefix = job ? 'Ecwms:Locin:Job:' : 'Ecwms:Locin:Order:';
const { hasPermission } = useSysRights();
const { isMobile } = usePreferences();
const route = useRoute();
const router = useRouter();
const editor = shallowRef<{
  mode: EditorMode;
  row?: DocumentRow;
  copy?: boolean;
}>();
const { actionWidth, maxVisible } = useTableActions();
const noKey = job ? 'locinJobNo' : 'locinOrderNo';
const idKey = job ? 'locinJobId' : 'locinOrderId';
const title = label(props.type);
const orderId = ref<string>();
let pending: AbortController | undefined;
let savedScroll: undefined | { scrollLeft: number; scrollTop: number };
let reload = false;
const { gridClass, proxyConfig, failed, loadingRows } = usePageQuery<
  Record<string, unknown>,
  DocumentRow
>((page, params, signal) =>
  api.page(
    {
      ...queryFilters(params),
      ...(orderId.value ? { locinOrderId: orderId.value } : {}),
      page: page.currentPage,
      pageSize: page.pageSize,
    },
    signal,
  ),
);
const metrics: (keyof LocinTotals)[] = job
  ? ['taskQty', 'actQty', 'putQty', 'pendingQty', 'pendingPutQty']
  : ['orderQty', 'taskQty', 'availableQty', 'actQty', 'putQty'];
const columns = computed<VxeTableGridOptions<DocumentRow>['columns']>(() => [
  {
    field: noKey,
    title: label(noKey),
    minWidth: 240,
    align: 'left',
    slots: { default: 'number' },
  },
  {
    field: 'locinStatus',
    title: label('locinStatus'),
    width: 112,
    slots: { default: 'status' },
  },
  { field: 'warehouseName', title: label('warehouseId'), minWidth: 150 },
  { field: 'entrusterName', title: label('entrusterId'), minWidth: 155 },
  {
    field: 'locinType',
    title: label('locinType'),
    width: 126,
    slots: { default: 'type' },
  },
  ...metrics.map((field) => ({
    field,
    title: label(field),
    minWidth: 130,
    formatter: ({ row }: { row: DocumentRow }) => byUnit(row.totals, field),
  })),
  ...(job
    ? [{ field: 'locinOrderNo', title: label('locinOrderNo'), minWidth: 220 }]
    : []),
  { field: 'vehicleNo', title: label('vehicleNo'), width: 130 },
  { field: 'arrivingTime', title: label('arrivingTime'), minWidth: 180 },
  { field: 'createName', title: $t('goods.createName'), width: 120 },
  {
    field: 'createTime',
    title: $t('common.field.createTime'),
    width: 176,
    slots: { default: 'created' },
  },
  { field: 'updateName', title: $t('goods.updateName'), width: 120 },
  {
    field: 'updateTime',
    title: $t('common.field.updateTime'),
    width: 176,
    slots: { default: 'updated' },
  },
  {
    field: 'operation',
    title: $t('common.field.operation'),
    width: isMobile.value ? 76 : actionWidth.value,
    fixed: 'right',
    slots: { default: 'actions' },
  },
]);
const [Grid, grid] = useVbenVxeGrid<DocumentRow>({
  gridClass,
  tableTitle: title,
  formOptions: {
    schema: [
      ...filters(job),
      ...(job ? [pendingField(['RECEIVE', 'PUTAWAY'])] : []),
    ],
    async handleReset() {
      await clearSourceOrder();
      await grid.formApi.reset();
      await grid.formApi.validateAndSubmit();
    },
  },
  gridOptions: {
    columns: columns.value,
    height: 'auto',
    cellConfig: { height: 58 },
    rowConfig: { isHover: true, keyField: idKey },
    pagerConfig: {
      enabled: true,
      pagerCount: 5,
      pageSize: 20,
      pageSizes: [10, 20, 50, 100],
    },
    toolbarConfig: { custom: true },
    proxyConfig: {
      ...proxyConfig((): Record<string, unknown> =>
        grid.formApi.getLatestSubmissionValues(),
      ),
      autoLoad: typeof route.query.warehouseId !== 'string',
    },
  },
});
watch(loadingRows, (v) => grid.setLoading(v));
watch(columns, (v) => grid.setGridOptions({ columns: v }));
function idOf(row: DocumentRow) {
  return 'locinJobId' in row ? row.locinJobId : row.locinOrderId;
}
async function open(mode: EditorMode, id?: string, assign = false) {
  pending?.abort();
  pending = new AbortController();
  const { signal } = pending;
  const row = id
    ? await (assign
        ? availableItems(id, signal)
        : api.detail(id, mode !== 'detail', signal))
    : undefined;
  if (signal.aborted) return;
  savedScroll = grid.grid.getScroll();
  editor.value = { mode, row, copy: mode === 'create' && !!id && !assign };
}
async function refresh() {
  reload = true;
  const current = editor.value?.row;
  if (!current) return;
  const row = await api.detail(idOf(current));
  if (current === editor.value?.row) editor.value = { mode: 'detail', row };
}
async function clearSourceOrder() {
  orderId.value = undefined;
  if (route.query.orderId) await router.replace({ name, query: {} });
}
async function close(saved: boolean) {
  editor.value = undefined;
  if (route.query[idKey] || route.query.assignOrderId) {
    await router.replace({ name, query: {} });
    return;
  }
  await nextTick();
  if (saved || reload) await grid.query();
  if (savedScroll)
    await grid.grid.scrollTo(savedScroll.scrollLeft, savedScroll.scrollTop);
  reload = false;
}
function change(row: DocumentRow, action: Change) {
  const text = label(action);
  Modal.confirm({
    title: $t('common.message.confirmAction', {
      action: text,
      name: 'locinJobId' in row ? row.locinJobNo : row.locinOrderNo,
    }),
    okText: text,
    okType: ['delete-by-id', 'void'].includes(action) ? 'danger' : 'primary',
    async onOk() {
      await api.change(idOf(row), row.version, action);
      message.success($t('common.message.saved'));
      await grid.query();
    },
  });
}
function actions(row: DocumentRow): JoeTableActionItem[] {
  const draft = row.locinStatus === 0;
  const id = idOf(row);
  const read = hasPermission(`${prefix}GetById`);
  return [
    {
      key: 'detail',
      type: 'view',
      text: $t('common.action.detail'),
      auth: `${prefix}GetById`,
      onClick: () => open('detail', id),
    },
    {
      key: 'print',
      text: $t('designer.print'),
      ifShow: !job && canPrintOrder(row),
      disabled: printing.value,
      onClick: () => printOrder(row),
    },
    {
      key: 'edit',
      type: 'edit',
      text: $t('common.action.edit'),
      auth: `${prefix}UpdateById`,
      ifShow: draft && read,
      onClick: () => open('edit', id),
    },
    {
      key: 'audit',
      text: label('audit'),
      auth: `${prefix}Audit`,
      ifShow: draft,
      onClick: () => change(row, 'audit'),
    },
    {
      key: 'withdraw',
      text: label('withdraw'),
      auth: `${prefix}Audit`,
      ifShow: row.locinStatus === 10,
      onClick: () => change(row, 'withdraw'),
    },
    {
      key: 'assign',
      text: label('assign'),
      auth: 'Ecwms:Locin:Job:Create',
      ifShow:
        !job &&
        [10, 15].includes(row.locinStatus) &&
        hasPermission(`${prefix}AvailableItems`) &&
        hasPermission('Ecwms:Locin:Job:Page'),
      onClick: () => {
        void router.push({ name: 'LocinJob', query: { assignOrderId: id } });
      },
    },
    {
      key: 'jobs',
      text: label('jobs'),
      auth: 'Ecwms:Locin:Job:Page',
      ifShow: !job,
      onClick: () => {
        void router.push({ name: 'LocinJob', query: { orderId: id } });
      },
    },
    {
      key: 'copy',
      text: label('copy'),
      auth: `${prefix}Create`,
      ifShow: !job && read,
      onClick: () => open('create', id),
    },
    {
      key: 'void',
      text: label('void'),
      auth: `${prefix}Void`,
      ifShow: draft || (!job && row.locinStatus === 10),
      onClick: () => change(row, 'void'),
    },
    {
      key: 'delete',
      type: 'delete',
      text: label('delete-by-id'),
      auth: `${prefix}DeleteById`,
      ifShow: draft,
      onClick: () => change(row, 'delete-by-id'),
    },
  ];
}
watch(
  () => route.fullPath,
  async () => {
    if (route.name !== name || editor.value) return;
    const { query } = route;
    if (
      typeof query.warehouseId === 'string' &&
      !query[idKey] &&
      !query.assignOrderId
    ) {
      orderId.value = undefined;

      await nextTick();
      await grid.formApi.resetForm();
      await grid.formApi.setValues({
        warehouseId: query.warehouseId,
        ...(job ? { pending: query.pending } : {}),
      });
      await grid.formApi.submitForm();
      return;
    }
    if (job && typeof query.orderId === 'string') {
      orderId.value = query.orderId;
      await nextTick();
      await grid.query();
    } else if (
      job &&
      typeof query.assignOrderId === 'string' &&
      hasPermission(`${prefix}Create`) &&
      hasPermission('Ecwms:Locin:Order:AvailableItems')
    ) {
      await nextTick();
      await open('create', query.assignOrderId, true);
    } else if (
      typeof query[idKey] === 'string' &&
      hasPermission(`${prefix}GetById`)
    ) {
      await nextTick();
      await open('detail', String(query[idKey]));
    }
  },
  { immediate: true },
);
onScopeDispose(() => pending?.abort());
</script>
<template>
  <Page auto-content-height>
    <div v-show="!editor" class="@container h-full min-h-0 min-w-0">
      <Grid>
        <template #toolbar-tools>
          <Button v-if="orderId" type="link" @click="clearSourceOrder()">
            {{ label('allJobs') }}
          </Button>
          <Button
            v-if="hasPermission(`${prefix}Create`)"
            type="primary"
            @click="open('create')"
          >
            <template #icon><Plus class="size-4" /></template>
            {{ $t('common.action.add') }}
          </Button>
          <Button
            type="text"
            :title="$t('common.action.refresh')"
            @click="grid.query()"
          >
            <template #icon><RotateCw class="size-4" /></template>
          </Button>
        </template>
        <template #number="{ row }">
          <div class="font-medium truncate">
            {{ 'locinJobId' in row ? row.locinJobNo : row.locinOrderNo }}
          </div>
          <div class="text-xs text-muted-foreground truncate">
            {{ row.customerOrderNo || '—' }}
          </div>
        </template>
        <template #status="{ row }">
          <JoeDictTag dict-code="LOCIN_STATUS" :code="row.locinStatus" />
        </template>
        <template #type="{ row }">
          <JoeDictTag dict-code="LOCIN_TYPE" :code="row.locinType" />
        </template>
        <template #created="{ row }">
          {{ formatDateTime(row.createTime) }}
        </template>
        <template #updated="{ row }">
          {{ formatDateTime(row.updateTime) }}
        </template>
        <template #actions="{ row }">
          <JoeTableAction
            :actions="actions(row)"
            :has-permission="hasPermission"
            :max-visible="maxVisible"
            :more-text="$t('common.action.more')"
            align="center"
          />
        </template>
        <template #empty>
          <Button v-if="failed" type="link" @click="grid.query()">
            {{ $t('common.message.retryHint') }}
          </Button>
          <span v-else-if="!loadingRows">{{
            $t('common.message.noMatches')
          }}</span>
        </template>
      </Grid>
    </div>
    <DocumentEditor
      v-if="editor"
      v-bind="editor"
      :type="type"
      @closed="close"
      @refresh="refresh"
    />
  </Page>
</template>
