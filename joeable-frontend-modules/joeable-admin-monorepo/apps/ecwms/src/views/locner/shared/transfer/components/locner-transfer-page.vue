<script setup lang="ts">
import type { VxeTableGridOptions } from '@joeable/core/adapter/vxe-table';
import type { JoeTableActionItem } from '@joeable/ui';

import type { PageResult } from '@vben/types';

import type {
  WorkAction,
  WorkEditor,
  WorkRecord,
  WorkType,
} from '../locner-transfer';

import type { MoveDetail } from '#/api/locner/move/model';

import {
  computed,
  markRaw,
  nextTick,
  onScopeDispose,
  shallowRef,
  watch,
} from 'vue';
import { useRoute, useRouter } from 'vue-router';

import { Page } from '@vben/common-ui';
import { Plus, RotateCw } from '@vben/icons';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { usePageQuery } from '@joeable/core/hooks/use-page-query';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { useTableActions } from '@joeable/core/hooks/use-table-actions';
import { $t } from '@joeable/core/locales';
import { formatDateTime } from '@joeable/core/utils/date-util';
import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { Button, message, Modal } from 'antdv-next';

import { frozenPage, getFrozen } from '#/api/locner/frozen';
import { getMove, movePage, processMove } from '#/api/locner/move';
import { WarehouseSelect } from '#/components/basedata';
import { pendingField } from '#/components/dashboard/pending-task-field';
import { submissionKey } from '#/utils/submission-key';

import { documentNo } from '../locner-transfer';
import TransferEditor from './locner-transfer-editor.vue';

const props = defineProps<{ type: WorkType }>();
const move = props.type === 'move';
const prefix = move ? 'Ecwms:Locner:Move:' : 'Ecwms:Locner:Frozen:';
const dict = move ? 'LOCNER_MOVE' : 'LOCNER_FROZEN';
const id = move ? 'locnerMoveId' : 'locnerFrozenId';
const status = move ? 'locnerMoveStatus' : 'locnerFrozenStatus';
const label = (key: string) => $t(`${props.type}.${key}`);
const { hasPermission } = useSysRights();
const route = useRoute();
const router = useRouter();
const { actionWidth, maxVisible } = useTableActions();
const editor = shallowRef<WorkEditor>();
const canCreate = computed(
  () =>
    hasPermission(`${prefix}${move ? 'Create' : 'Freeze'}`) &&
    hasPermission('Ecwms:Stock:Item:Details'),
);
const { gridClass, proxyConfig, failed, loadingRows } = usePageQuery(
  (
    page,
    filters: Record<string, unknown>,
    signal,
  ): Promise<PageResult<WorkRecord>> => {
    const params = {
      ...filters,
      page: page.currentPage,
      pageSize: page.pageSize,
    };
    return move ? movePage(params, signal) : frozenPage(params, signal);
  },
);
const columns = computed<VxeTableGridOptions<WorkRecord>['columns']>(() => [
  {
    field: move ? 'locnerMoveNo' : 'locnerFrozenNo',
    title: label('no'),
    minWidth: 246,
    align: 'left',
    slots: { default: 'number' },
  },
  {
    field: status,
    title: label('status'),
    width: 130,
    slots: { default: 'status' },
  },
  { field: 'warehouseName', title: $t('move.warehouse'), minWidth: 172 },
  {
    field: move ? 'locnerMoveType' : 'locnerFrozenType',
    title: label('type'),
    width: 150,
    slots: { default: 'type' },
  },
  { field: 'remark', title: label('remark'), minWidth: 195 },
  { field: 'createName', title: $t('goods.createName'), width: 118 },
  {
    field: 'createTime',
    title: $t('common.field.createTime'),
    width: 176,
    slots: { default: 'created' },
  },
  { field: 'updateName', title: $t('goods.updateName'), width: 118 },
  {
    field: 'updateTime',
    title: $t('common.field.updateTime'),
    width: 176,
    slots: { default: 'updated' },
  },
  {
    field: 'operation',
    title: $t('common.field.operation'),
    width: move ? actionWidth.value : Math.min(206, actionWidth.value),
    fixed: 'right',
    slots: { default: 'actions' },
  },
]);
const [Grid, grid] = useVbenVxeGrid<WorkRecord>({
  gridClass,
  tableTitle: label('title'),
  formOptions: {
    showCollapseButton: false,
    schema: [
      ...(move ? [pendingField(['MOVE'])] : []),
      {
        fieldName: 'warehouseId',
        label: $t('move.warehouse'),
        component: markRaw(WarehouseSelect),
        modelPropName: 'value',
      },
      {
        fieldName: 'keyword',
        label: label('no'),
        component: 'Input',
        componentProps: { allowClear: true, maxlength: 80 },
      },
      {
        fieldName: status,
        label: label('status'),
        component: 'JoeDictSelect',
        componentProps: { dictCode: `${dict}_STATUS`, allowClear: true },
      },
    ],
  },
  gridOptions: {
    height: 'auto',
    columns: columns.value,
    rowConfig: { keyField: id, isHover: true },
    cellConfig: { height: 56 },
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
      autoLoad:
        typeof route.query.warehouseId !== 'string' ||
        !!route.query.stockItemId,
    },
  },
});
watch(loadingRows, (v) => grid.setLoading(v));
watch(columns, (next) => grid.setGridOptions({ columns: next }));
let request: AbortController | undefined;
let scroll: undefined | { scrollLeft: number; scrollTop: number };
async function open(
  action: WorkAction,
  row?: WorkRecord,
  warehouseId?: string,
  stockItemId?: string,
) {
  request?.abort();
  request = new AbortController();
  const { signal } = request;
  let record: undefined | WorkRecord;
  if (row) {
    try {
      record =
        'locnerMoveId' in row
          ? await getMove(row.warehouseId, row.locnerMoveId, signal)
          : await getFrozen(row.warehouseId, row.locnerFrozenId, signal);
    } catch {
      return;
    }
    if (signal.aborted) return;
    if (
      action === 'reverse' &&
      'locnerMoveId' in record &&
      !record.reverseItems?.length
    ) {
      message.warning($t('move.reverseEmpty'));
      return;
    }
  }
  scroll = grid.grid?.getScroll();
  editor.value = { action, record, warehouseId, stockItemId };
}
async function close(saved: boolean) {
  editor.value = undefined;
  if (route.query.stockItemId)
    await router.replace({ path: route.path, query: {} });
  await nextTick();
  if (saved) await grid.query();
  if (scroll) await grid.grid.scrollTo(scroll.scrollLeft, scroll.scrollTop);
}
const retryKey = submissionKey();
function audit(row: MoveDetail) {
  const data = {
    warehouseId: row.warehouseId,
    locnerMoveId: row.locnerMoveId,
    version: row.version,
  };
  Modal.confirm({
    title: $t('common.message.confirmAction', {
      action: label('audit'),
      name: documentNo(row),
    }),
    content: label('auditHint'),
    okText: label('audit'),
    async onOk() {
      await processMove({ ...data, action: 'audit', eventKey: retryKey(data) });
      message.success($t('common.message.saved'));
      await grid.query();
    },
  });
}
function actions(row: WorkRecord): JoeTableActionItem[] {
  const read = hasPermission(`${prefix}GetById`);
  const items: JoeTableActionItem[] = [
    {
      key: 'view',
      type: 'view',
      auth: `${prefix}GetById`,
      text: $t('common.action.detail'),
      onClick: () => open('detail', row),
    },
  ];
  if ('locnerMoveId' in row) {
    const draft = row.locnerMoveStatus === 0;
    const active = [10, 50].includes(row.locnerMoveStatus);
    items.push(
      {
        key: 'edit',
        type: 'edit',
        text: $t('common.action.edit'),
        auth: `${prefix}UpdateById`,
        ifShow: read && draft,
        onClick: () => open('edit', row),
      },
      {
        key: 'audit',
        text: label('audit'),
        auth: `${prefix}Audit`,
        ifShow: draft,
        onClick: () => audit(row),
      },
      {
        key: 'execute',
        text: label('execute'),
        auth: `${prefix}Execute`,
        ifShow: read && active,
        onClick: () => open('execute', row),
      },
      {
        key: 'cancel',
        text: label(draft ? 'discard' : 'cancel'),
        auth: `${prefix}Cancel`,
        ifShow: read && (active || draft),
        onClick: () => open('cancel', row),
      },
      {
        key: 'reverse',
        text: label('reverse'),
        auth: `${prefix}Create`,
        ifShow: read && row.locnerMoveStatus === 100,
        onClick: () => open('reverse', row),
      },
    );
  } else if (
    read &&
    row.locnerFrozenType !== 'COUNT' &&
    [50, 80].includes(row.locnerFrozenStatus)
  ) {
    items.push({
      key: 'unfreeze',
      text: label('unfreeze'),
      auth: `${prefix}Unfreeze`,
      onClick: () => open('unfreeze', row),
    });
  }
  return items;
}
watch(
  () => route.fullPath,
  async () => {
    const { stockItemId, warehouseId } = route.query;
    if (
      route.path === `/locner/${props.type}` &&
      !stockItemId &&
      typeof warehouseId === 'string'
    ) {
      await nextTick();
      await grid.formApi.resetForm();
      await grid.formApi.setValues({
        warehouseId,
        ...(move
          ? { pending: route.query.pending === 'MOVE' ? true : undefined }
          : {}),
      });
      await grid.formApi.submitForm();
      return;
    }
    if (
      route.path !== `/locner/${props.type}` ||
      !canCreate.value ||
      typeof stockItemId !== 'string' ||
      typeof warehouseId !== 'string'
    )
      return;
    await nextTick();
    await open('create', undefined, warehouseId, stockItemId);
  },
  { immediate: true },
);
onScopeDispose(() => request?.abort());
</script>
<template>
  <Page auto-content-height>
    <div v-show="!editor" class="@container h-full min-h-0 min-w-0">
      <Grid>
        <template #toolbar-tools>
          <Button v-if="canCreate" type="primary" @click="open('create')">
            <template #icon><Plus class="size-4" /></template>
            <span>{{ label('create') }}</span>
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
          <div class="truncate font-medium">{{ documentNo(row) }}</div>
          <div v-if="'instant' in row" class="text-muted-foreground text-xs">
            {{ label(row.instant ? 'instant' : 'planned') }}
          </div>
        </template>
        <template #status="{ row }">
          <JoeDictTag
            :dict-code="`${dict}_STATUS`"
            :code="
              'locnerMoveStatus' in row
                ? row.locnerMoveStatus
                : row.locnerFrozenStatus
            "
          />
        </template>
        <template #type="{ row }">
          <JoeDictTag
            :dict-code="`${dict}_TYPE`"
            :code="
              'locnerMoveType' in row
                ? row.locnerMoveType
                : row.locnerFrozenType
            "
          />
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
    <TransferEditor
      v-if="editor"
      :type="type"
      v-bind="editor"
      @closed="close"
    />
  </Page>
</template>
