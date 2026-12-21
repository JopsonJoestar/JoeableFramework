<script setup lang="ts">
import type { VxeTableGridOptions } from '@joeable/core/adapter/vxe-table';
import type { JoeTableActionItem } from '@joeable/ui';

import type { LocoutTotals } from '#/api/locout/shared/document/model';
import type { Change } from '#/api/shared/document/model';
import type { EditorMode } from '#/components/basedata/use-catalog-editor';
import type {
  DocumentRow,
  DocumentType,
} from '#/views/locout/shared/document/locout-document';

import {
  computed,
  nextTick,
  onScopeDispose,
  reactive,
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
import { Button, Checkbox, message, Modal, Tabs } from 'antdv-next';

import {
  batchAuditJobs,
  batchCreateJobs,
  locoutJobApi,
} from '#/api/locout/job';
import { autoReview } from '#/api/locout/job-review';
import {
  availableItems,
  batchAuditOrders,
  locoutOrderApi,
} from '#/api/locout/order';
import { pendingField } from '#/components/dashboard/pending-task-field';
import { submissionKey } from '#/utils/submission-key';

import PickGrid from '../../../job-pick/components/locout-job-pick-grid.vue';
import TaskGrid from '../../../job-task/components/locout-job-task-grid.vue';
import { byUnit } from '../locout-document-draft';
import { filters, label, queryFilters } from '../locout-document-fields';
import DocumentEditor from './locout-document-editor.vue';

const props = defineProps<{ type: DocumentType }>();
const job = props.type === 'job';
const api = job ? locoutJobApi : locoutOrderApi;
const name = job ? 'LocoutJob' : 'LocoutOrder';
const prefix = job ? 'Ecwms:Locout:Job:' : 'Ecwms:Locout:Order:';
const { hasPermission } = useSysRights();
const tab = ref('job');
const tabs = computed(() =>
  [
    'job',
    ...(hasPermission('Ecwms:Locout:JobTask:Page') ? ['tasks'] : []),
    ...(hasPermission('Ecwms:Locout:JobPick:Page') ? ['picks'] : []),
  ].map((key) => ({ key, label: label(key === 'job' ? 'jobView' : key) })),
);
const selected = reactive(new Map<string, DocumentRow>());
const current = shallowRef<DocumentRow[]>([]);
const onPage = computed(
  () => current.value.filter((row) => selected.has(idOf(row))).length,
);
const assignment = ref<{ jobId: string; warehouseId: string }>();
const keyFor = submissionKey();
const { isMobile } = usePreferences();
const route = useRoute();
const router = useRouter();
const editor = shallowRef<{
  mode: EditorMode;
  row?: DocumentRow;
  copy?: boolean;
}>();
const { actionWidth, maxVisible } = useTableActions();
const noKey = job ? 'locoutJobNo' : 'locoutOrderNo';
const idKey = job ? 'locoutJobId' : 'locoutOrderId';
const title = label(props.type);
const orderId = ref<string>();
let pending: AbortController | undefined;
let savedScroll: undefined | { scrollLeft: number; scrollTop: number };
let reload = false;
const { appliedFilters, gridClass, proxyConfig, failed, loadingRows } =
  usePageQuery<Record<string, unknown>, DocumentRow>(
    async (page, params, signal) => {
      const data = await api.page(
        {
          ...queryFilters(params),
          ...(orderId.value ? { locoutOrderId: orderId.value } : {}),
          page: page.currentPage,
          pageSize: page.pageSize,
        },
        signal,
      );
      if (!signal.aborted) current.value = data.items ?? [];
      return data;
    },
  );
const metrics: (keyof LocoutTotals)[] = job
  ? ['taskQty', 'planQty', 'pickQty', 'reviewQty', 'loadQty']
  : ['orderQty', 'taskQty', 'availableQty', 'pickQty', 'loadQty'];
const columns = computed<VxeTableGridOptions<DocumentRow>['columns']>(() => [
  {
    field: 'selection',
    width: 44,
    fixed: 'left',
    slots: { header: 'selectAll', default: 'select' },
  },
  {
    field: noKey,
    title: label(noKey),
    minWidth: 240,
    align: 'left',
    slots: { default: 'number' },
  },
  {
    field: 'locoutStatus',
    title: label('locoutStatus'),
    width: 112,
    slots: { default: 'status' },
  },
  { field: 'warehouseName', title: label('warehouseId'), minWidth: 150 },
  { field: 'entrusterName', title: label('entrusterId'), minWidth: 155 },
  {
    field: 'locoutType',
    title: label('locoutType'),
    width: 126,
    slots: { default: 'type' },
  },
  ...metrics.map((field) => ({
    field,
    title: label(!job && field === 'taskQty' ? 'assignedQty' : field),
    minWidth: 130,
    formatter: ({ row }: { row: DocumentRow }) => byUnit(row.totals, field),
  })),
  ...(job
    ? [{ field: 'locoutOrderNo', title: label('locoutOrderNo'), minWidth: 220 }]
    : []),
  ...(job
    ? [
        {
          field: 'taskCount',
          title: label('progress'),
          minWidth: 176,
          slots: { default: 'progress' },
        },
      ]
    : []),
  { field: 'expressNo', title: label('expressNo'), minWidth: 170 },
  { field: 'platformOrderNo', title: label('platformOrderNo'), minWidth: 176 },
  { field: 'vehicleNo', title: label('vehicleNo'), width: 130 },
  { field: 'sendingTime', title: label('sendingTime'), minWidth: 180 },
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
function select(rows: DocumentRow[], checked: boolean) {
  for (const row of rows) {
    const id = idOf(row);
    if (checked) selected.set(id, row);
    else selected.delete(id);
  }
}
function batch(assign: boolean) {
  const entries = [...selected.values()];
  const allowed = assign ? [10, 15] : [0];
  if (
    entries.length === 0 ||
    entries.some((row) => !allowed.includes(row.locoutStatus))
  ) {
    message.warning(label(assign ? 'selectAudited' : 'selectDraft'));
    return;
  }
  Modal.confirm({
    title: label(assign ? 'batchAssign' : 'batchAudit'),
    content: $t('warehouse.selected', { count: entries.length }),
    async onOk() {
      if (job) {
        await batchAuditJobs(
          entries.map((row) => ({
            locoutJobId: idOf(row),
            version: row.version,
          })),
        );
      } else {
        const submit = assign ? batchCreateJobs : batchAuditOrders;
        await submit(
          entries.map((row) => ({
            locoutOrderId: idOf(row),
            version: row.version,
          })),
        );
      }
      selected.clear();
      message.success($t('common.message.saved'));
      await grid.query();
    },
  });
}
const [Grid, grid] = useVbenVxeGrid<DocumentRow>({
  gridClass,
  tableTitle: title,
  formOptions: {
    handleValuesChange(_values, changed) {
      if (changed.includes('warehouseId')) selected.clear();
    },
    schema: [
      ...filters(job),
      ...(job ? [pendingField(['ALLOCATE', 'PICK', 'REVIEW', 'LOAD'])] : []),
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
watch(loadingRows, (v) => {
  if (v) current.value = [];
  grid.setLoading(v);
});
watch(
  () => appliedFilters.value?.warehouseId,
  () => selected.clear(),
);
watch(tab, (value) => {
  if (value === 'job') void grid.query();
});
watch(columns, (v) => grid.setGridOptions({ columns: v }));
function idOf(row: DocumentRow) {
  return 'locoutJobId' in row ? row.locoutJobId : row.locoutOrderId;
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
  }
  await nextTick();
  if (saved || reload) {
    selected.clear();
    await grid.query();
  }
  if (savedScroll)
    await grid.grid.scrollTo(savedScroll.scrollLeft, savedScroll.scrollTop);
  reload = false;
}
function change(row: DocumentRow, action: Change) {
  const text = label(action);
  Modal.confirm({
    title: $t('common.message.confirmAction', {
      action: text,
      name: 'locoutJobId' in row ? row.locoutJobNo : row.locoutOrderNo,
    }),
    okText: text,
    okType: ['delete-by-id', 'void'].includes(action) ? 'danger' : 'primary',
    async onOk() {
      await api.change(idOf(row), row.version, action);
      selected.delete(idOf(row));
      message.success($t('common.message.saved'));
      await grid.query();
    },
  });
}
function actions(row: DocumentRow): JoeTableActionItem[] {
  const draft = row.locoutStatus === 0;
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
      ifShow: row.locoutStatus === 10,
      onClick: () => change(row, 'withdraw'),
    },
    {
      key: 'assign',
      text: label('assign'),
      auth: 'Ecwms:Locout:Job:CreateFromOrder',
      ifShow:
        !job &&
        [10, 15].includes(row.locoutStatus) &&
        hasPermission(`${prefix}AvailableItems`) &&
        hasPermission('Ecwms:Locout:Job:Page'),
      onClick: () => {
        void router.push({ name: 'LocoutJob', query: { assignOrderId: id } });
      },
    },
    {
      key: 'jobs',
      text: label('jobs'),
      auth: 'Ecwms:Locout:Job:Page',
      ifShow: !job,
      onClick: () => {
        void router.push({ name: 'LocoutJob', query: { orderId: id } });
      },
    },
    {
      key: 'task',
      text: label('tasks'),
      auth: 'Ecwms:Locout:JobTask:Page',
      ifShow: job,
      onClick: () => {
        assignment.value = { jobId: id, warehouseId: row.warehouseId };
        tab.value = 'tasks';
      },
    },
    {
      key: 'autoReview',
      text: label('autoReview'),
      auth: 'Ecwms:Locout:JobReview:Auto',
      ifShow: job && row.locoutStatus === 30,
      onClick: () => {
        if (!('locoutJobId' in row)) return;
        const wave = !!row.locoutJobWaveId;
        Modal.confirm({
          title: label('autoReview'),
          content: wave ? label('sortedConfirm') : row.locoutJobNo,
          async onOk() {
            const data = {
              locoutJobId: row.locoutJobId,
              warehouseId: row.warehouseId,
              version: row.version,
              sorted: wave,
            };
            await autoReview({ ...data, eventKey: keyFor(data) });
            await grid.query();
          },
        });
      },
    },
    {
      key: 'packing',
      text: label('packing'),
      auth: 'Ecwms:Locout:JobReview:Page',
      ifShow: job && [30, 45].includes(row.locoutStatus),
      onClick: () => {
        if ('locoutJobId' in row)
          void router.push({
            path: '/locout/review',
            query: { jobNo: row.locoutJobNo, warehouseId: row.warehouseId },
          });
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
      ifShow: draft || (!job && row.locoutStatus === 10),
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
      assignment.value = undefined;
      if (
        job &&
        query.pending === 'ALLOCATE' &&
        hasPermission('Ecwms:Locout:JobTask:Page')
      ) {
        tab.value = 'tasks';
        return;
      }
      if (
        job &&
        query.pending === 'EXCEPTION' &&
        hasPermission('Ecwms:Locout:JobPick:Page')
      ) {
        tab.value = 'picks';
        return;
      }
      tab.value = 'job';
      await nextTick();
      await grid.formApi.resetForm();
      await grid.formApi.setValues({
        warehouseId: query.warehouseId,
        ...(job ? { pending: query.pending } : {}),
      });
      await grid.formApi.submitForm();
      return;
    }
    if (job && typeof query.orderId !== 'string' && orderId.value) {
      orderId.value = undefined;
      await grid.query();
    }
    tab.value = 'job';
    if (job && typeof query.orderId === 'string') {
      orderId.value = query.orderId;
      await nextTick();
      await grid.query();
    } else if (
      job &&
      typeof query.assignOrderId === 'string' &&
      hasPermission(`${prefix}CreateFromOrder`) &&
      hasPermission('Ecwms:Locout:Order:AvailableItems')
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
    <div class="flex h-full min-h-0 flex-col">
      <div
        v-if="!editor && job"
        class="card-box mb-2 shrink-0 px-4 [&_.ant-tabs-nav]:mb-0"
      >
        <Tabs v-model:active-key="tab" :items="tabs" />
      </div>
      <div
        v-if="!editor && tab === 'tasks'"
        class="flex min-h-0 flex-1 flex-col"
      >
        <div v-if="assignment" class="mb-2">
          <Button type="link" @click="assignment = undefined">
            {{ label('allJobs') }}
          </Button>
        </div>
        <div class="min-h-0 flex-1">
          <TaskGrid
            :key="assignment?.jobId ?? route.fullPath"
            v-bind="assignment"
          />
        </div>
      </div>
      <PickGrid :key="route.fullPath" v-if="!editor && tab === 'picks'" />
      <div
        v-show="!editor && tab === 'job'"
        class="@container min-h-0 min-w-0 flex-1"
      >
        <Grid>
          <template #selectAll>
            <Checkbox
              :aria-label="label('selectPage')"
              :checked="!!current.length && onPage === current.length"
              :indeterminate="onPage > 0 && onPage < current.length"
              :disabled="loadingRows || !current.length"
              @update:checked="(v) => select(current, v)"
            />
          </template>
          <template #select="{ row }">
            <Checkbox
              :aria-label="idOf(row)"
              :checked="selected.has(idOf(row))"
              @update:checked="(v) => select([row], v)"
            />
          </template>
          <template #progress="{ row }">
            <template v-if="'locoutJobId' in row">
              <div>
                {{ label('planned') }} {{ row.plannedCount }} /
                {{ row.taskCount }}
              </div>
              <div class="text-xs text-muted-foreground">
                {{ label('picked') }} {{ row.pickedCount }} /
                {{ row.taskCount }}
              </div>
            </template>
          </template>
          <template #toolbar-tools>
            <Button
              v-if="hasPermission(`${prefix}BatchAudit`)"
              :disabled="!selected.size"
              @click="batch(false)"
            >
              {{ label('batchAudit') }}
            </Button>
            <Button
              v-if="!job && hasPermission('Ecwms:Locout:Job:BatchCreate')"
              :disabled="!selected.size"
              @click="batch(true)"
            >
              {{ label('batchAssign') }}
            </Button>
            <Button v-if="selected.size" type="link" @click="selected.clear()">
              {{ $t('common.action.clear') }} ({{ selected.size }})
            </Button>
            <Button
              v-if="orderId"
              type="link"
              @click="clearSourceOrder().then(() => grid.query())"
            >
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
              {{ 'locoutJobId' in row ? row.locoutJobNo : row.locoutOrderNo }}
            </div>
            <div class="text-xs text-muted-foreground truncate">
              {{ row.customerOrderNo || '—' }}
            </div>
          </template>
          <template #status="{ row }">
            <JoeDictTag
              :dict-code="job ? 'LOCOUT_STATUS' : 'LOCOUT_ORDER_STATUS'"
              :code="row.locoutStatus"
            />
          </template>
          <template #type="{ row }">
            <JoeDictTag dict-code="LOCOUT_TYPE" :code="row.locoutType" />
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
    </div>
  </Page>
</template>
