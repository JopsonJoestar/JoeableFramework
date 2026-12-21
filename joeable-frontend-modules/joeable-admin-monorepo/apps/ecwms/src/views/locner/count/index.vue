<script setup lang="ts">
import type { VxeTableGridOptions } from '@joeable/core/adapter/vxe-table';
import type { JoeTableActionItem } from '@joeable/ui';

import type { CountRow, CountScope } from '#/api/locner/count/model';

import { computed, nextTick, onScopeDispose, shallowRef, watch } from 'vue';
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

import { countAction, countDetail, countPage } from '#/api/locner/count';
import { pendingField } from '#/components/dashboard/pending-task-field';

import CountForm from './components/locner-count-form.vue';
import CountSheet from './components/locner-count-sheet.vue';
import { filters, permission, title } from './locner-count-fields';

defineOptions({ name: 'LocnerCount' });
const { hasPermission } = useSysRights();
const { isMobile } = usePreferences();
const route = useRoute();
const router = useRouter();
const { actionWidth, maxVisible } = useTableActions();
const detail = shallowRef<CountRow>();
const editor = shallowRef<{ initial?: Partial<CountScope>; row?: CountRow }>();
const { gridClass, proxyConfig, failed, loadingRows } = usePageQuery(
  (page, params: Record<string, unknown>, signal) =>
    countPage(
      { ...params, page: page.currentPage, pageSize: page.pageSize },
      signal,
    ),
);
const columns = computed<VxeTableGridOptions<CountRow>['columns']>(() => [
  {
    field: 'locnerCountNo',
    title: title('locnerCountNo'),
    minWidth: 230,
    align: 'left',
  },
  {
    field: 'locnerCountStatus',
    title: title('locnerCountStatus'),
    slots: { default: 'status' },
    width: 116,
  },
  { field: 'warehouseName', title: title('warehouseId'), minWidth: 160 },
  {
    field: 'locnerCountType',
    title: title('locnerCountType'),
    slots: { default: 'type' },
    width: 116,
  },
  {
    field: 'locnerCountMethod',
    title: title('locnerCountMethod'),
    slots: { default: 'method' },
    width: 110,
  },
  {
    field: 'freezeScope',
    title: title('freezeScope'),
    slots: { default: 'scope' },
    width: 125,
  },
  {
    field: 'claimed',
    title: title('crew'),
    slots: { default: 'claim' },
    width: 130,
  },
  { field: 'plannedTime', title: title('plannedTime'), width: 174 },
  { field: 'auditTime', title: title('auditTime'), width: 174 },
  { field: 'createName', title: $t('goods.createName'), width: 120 },
  {
    field: 'createTime',
    title: $t('common.field.createTime'),
    slots: { default: 'created' },
    width: 172,
  },
  { field: 'updateName', title: $t('goods.updateName'), width: 120 },
  {
    field: 'updateTime',
    title: $t('common.field.updateTime'),
    slots: { default: 'updated' },
    width: 172,
  },
  {
    field: 'actions',
    title: $t('common.field.operation'),
    fixed: 'right',
    width: isMobile.value ? 76 : actionWidth.value,
    slots: { default: 'actions' },
  },
]);
const [Grid, grid] = useVbenVxeGrid<CountRow>({
  gridClass,
  tableTitle: title('title'),
  formOptions: {
    schema: [...filters(), pendingField(['FIRST', 'RECOUNT', 'DIFFERENCE'])],
  },
  gridOptions: {
    height: 'auto',
    cellConfig: { height: 52 },
    columns: columns.value,
    rowConfig: { isHover: true, keyField: 'locnerCountId' },
    pagerConfig: {
      enabled: true,
      pageSize: 20,
      pagerCount: 5,
      pageSizes: [10, 20, 50, 100],
    },
    toolbarConfig: { custom: true },
    proxyConfig: {
      ...proxyConfig((): Record<string, unknown> =>
        grid.formApi.getLatestSubmissionValues(),
      ),
      autoLoad:
        typeof route.query.warehouseId !== 'string' ||
        (!route.query.pending && !route.query.fromWorkspace),
    },
  },
});
watch(columns, (v) => grid.setGridOptions({ columns: v }));
watch(loadingRows, (v) => grid.setLoading(v));
let scroll: undefined | { scrollLeft: number; scrollTop: number };
let pending: AbortController | undefined;
onScopeDispose(() => pending?.abort());
async function open(row: CountRow, edit = false) {
  pending?.abort();
  pending = new AbortController();
  const { signal } = pending;
  const selected = await countDetail(row.locnerCountId, signal);
  if (signal.aborted) return;
  scroll = grid.grid.getScroll();
  if (edit) editor.value = { row: selected };
  else detail.value = selected;
}
function create(initial?: Partial<CountScope>) {
  pending?.abort();
  scroll = grid.grid?.getScroll();
  editor.value = { initial };
}
async function close(reload = true) {
  editor.value = undefined;
  detail.value = undefined;
  if (route.query.warehouseId || route.query.locnerCountId)
    await router.replace({ name: 'LocnerCount', query: {} });
  await nextTick();
  if (reload) await grid.query();
  if (scroll) await grid.grid.scrollTo(scroll.scrollLeft, scroll.scrollTop);
}
watch(
  () => route.fullPath,
  async () => {
    if (route.name !== 'LocnerCount' || editor.value || detail.value) return;
    if (
      typeof route.query.locnerCountId === 'string' &&
      hasPermission(permission('GetById'))
    ) {
      detail.value = await countDetail(route.query.locnerCountId);
    } else if (
      typeof route.query.warehouseId === 'string' &&
      (route.query.pending || route.query.fromWorkspace)
    ) {
      await nextTick();
      await grid.formApi.resetForm();
      await grid.formApi.setValues({
        warehouseId: route.query.warehouseId,
        pending: route.query.pending,
      });
      await grid.formApi.submitForm();
    } else if (
      typeof route.query.warehouseId === 'string' &&
      hasPermission(permission('Create'))
    ) {
      const initial: Record<string, string> = {};
      for (const name of [
        'warehouseId',
        'wareBinId',
        'entrusterId',
        'shipperId',
        'skuId',
        'batchNo',
        'palletNo',
        'qcStatus',
      ]) {
        const value = route.query[name];
        if (typeof value === 'string' && value) initial[name] = value;
      }
      editor.value = { initial };
    }
  },
  { immediate: true },
);
function change(row: CountRow, action: 'cancel' | 'claim' | 'plan') {
  Modal.confirm({
    title: $t('common.message.confirmAction', {
      action: title(action),
      name: row.locnerCountNo,
    }),
    content:
      action === 'plan'
        ? title(row.freezeScope ? 'freezeTip' : 'liveTip')
        : undefined,
    okText: title(action),
    okType: action === 'cancel' ? 'danger' : 'primary',
    async onOk() {
      await countAction(action, row);
      message.success($t('common.message.saved'));
      await grid.query();
      if (action === 'claim' && hasPermission(permission('GetById')))
        await open(row);
    },
  });
}
function actions(row: CountRow): JoeTableActionItem[] {
  const draft = row.locnerCountStatus === 0;
  const planned = row.locnerCountStatus === 10;
  return [
    {
      key: 'view',
      type: 'view',
      auth: permission('GetById'),
      text: $t('common.action.detail'),
      onClick: () => open(row),
    },
    {
      key: 'edit',
      type: 'edit',
      auth: permission('UpdateById'),
      text: $t('common.action.edit'),
      ifShow: draft && hasPermission(permission('GetById')),
      onClick: () => open(row, true),
    },
    {
      key: 'plan',
      auth: permission('Plan'),
      text: title('plan'),
      ifShow: draft,
      onClick: () => change(row, 'plan'),
    },
    {
      key: 'claim',
      auth: permission('Claim'),
      text: title('claim'),
      ifShow: planned && !row.occupied && !row.claimed,
      onClick: () => change(row, 'claim'),
    },
    {
      key: 'record',
      auth: permission('Record'),
      text: title('method'),
      ifShow: planned && row.claimed && hasPermission(permission('GetById')),
      onClick: () => open(row),
    },
    {
      key: 'settle',
      auth: permission('Settle'),
      text: title('approval'),
      ifShow:
        row.locnerCountStatus === 50 &&
        (!row.claimed || row.locnerCountMethod !== 'BLIND') &&
        hasPermission(permission('GetById')),
      onClick: () => open(row),
    },
    {
      key: 'cancel',
      auth: permission('Cancel'),
      text: title('cancel'),
      ifShow: [0, 10, 50].includes(row.locnerCountStatus),
      onClick: () => change(row, 'cancel'),
    },
  ];
}
</script>
<template>
  <Page auto-content-height>
    <div v-show="!editor && !detail" class="@container h-full min-h-0 min-w-0">
      <Grid>
        <template #toolbar-tools>
          <Button
            v-if="hasPermission(permission('Create'))"
            type="primary"
            @click="create()"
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
        <template #status="{ row }">
          <JoeDictTag
            dict-code="LOCNER_COUNT_STATUS"
            :code="row.locnerCountStatus"
          />
        </template>
        <template #type="{ row }">
          <JoeDictTag
            dict-code="LOCNER_COUNT_TYPE"
            :code="row.locnerCountType"
          />
        </template>
        <template #method="{ row }">
          <JoeDictTag
            dict-code="LOCNER_COUNT_METHOD"
            :code="row.locnerCountMethod"
          />
        </template>
        <template #scope="{ row }">
          {{ title(row.freezeScope ? 'locked' : 'live') }}
        </template>
        <template #claim="{ row }">
          <template v-if="row.claimed">{{ title('claimed') }}</template>
          <template v-else-if="row.occupied">{{ title('occupied') }}</template>
          <template v-else-if="row.locnerCountStatus === 10">
            {{ title('available') }}
          </template>
          <template v-else>—</template>
        </template>
        <template #created="{ row }">
          {{ formatDateTime(row.createTime) }}
        </template>
        <template #updated="{ row }">
          {{ formatDateTime(row.updateTime) }}
        </template>
        <template #actions="{ row }">
          <JoeTableAction
            :has-permission="hasPermission"
            :actions="actions(row)"
            :max-visible="maxVisible"
            :more-text="$t('common.action.more')"
          />
        </template>
        <template #empty>
          <Button v-if="failed" type="link" @click="grid.query()">
            {{ $t('common.message.retryHint') }}
          </Button>
          <template v-else-if="!loadingRows">
            {{ $t('common.message.noMatches') }}
          </template>
        </template>
      </Grid>
    </div>
    <CountForm v-if="editor" v-bind="editor" @close="close" />
    <CountSheet v-if="detail" :initial="detail" @close="close()" />
  </Page>
</template>
