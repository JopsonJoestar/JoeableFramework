<script setup lang="ts" generic="T extends AuditResult & { enabled: boolean }">
import type { VbenFormSchema } from '@joeable/core/adapter/form';
import type { VxeTableGridOptions } from '@joeable/core/adapter/vxe-table';
import type { JoeTableActionItem } from '@joeable/ui';

import type { AuditResult, PageQuery, PageResult } from '@vben/types';

import { computed, nextTick, watch } from 'vue';

import { Plus, RotateCw } from '@vben/icons';
import { usePreferences } from '@vben/preferences';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { usePageQuery } from '@joeable/core/hooks/use-page-query';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { useTableActions } from '@joeable/core/hooks/use-table-actions';
import { $t } from '@joeable/core/locales';
import { formatDateTime } from '@joeable/core/utils/date-util';
import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { Button, message, Modal, Tag } from 'antdv-next';

const props = defineProps<{
  objectName: string;
  title: string;
  keyField: string;
  label: (row: T) => string;
  columns: NonNullable<VxeTableGridOptions<T>['columns']>;
  schema: VbenFormSchema[];
  read: (params: PageQuery, signal: AbortSignal) => Promise<PageResult<T>>;
  remove?: (row: T) => Promise<null>;
  changeEnabled: (row: T, enabled: boolean) => Promise<boolean>;
  extra?: (row: T) => JoeTableActionItem[];
}>();
const emit = defineEmits<{
  create: [];
  open: [row: T, mode: 'detail' | 'edit'];
  entruster: [id: string | undefined];
}>();
const prefix = `Ecwms:BaseData:${props.objectName}:`;
const { hasPermission } = useSysRights();
const { isMobile } = usePreferences();
const { actionWidth, maxVisible } = useTableActions(() => {
  if (
    props.extra ||
    hasPermission(`${prefix}Enabled`) ||
    (props.remove && hasPermission(`${prefix}DeleteById`))
  )
    return 'standard';
  return hasPermission(`${prefix}UpdateById`) ? 'compact' : 'view';
});
const columns = computed<VxeTableGridOptions<T>['columns']>(() => {
  const status = {
    field: 'enabled',
    title: $t('common.field.status'),
    width: isMobile.value ? 80 : 96,
    slots: { default: 'status' },
  };
  const details = [...props.columns];
  details.splice(isMobile.value ? 1 : details.length, 0, status);
  return [
    ...details,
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
  ];
});
interface Filters {
  enabled?: number;
}
const { gridClass, proxyConfig, failed, loadingRows } = usePageQuery(
  (page, filters: Filters, signal) => {
    const params = {
      ...filters,
      enabled:
        typeof filters.enabled === 'number' ? filters.enabled === 1 : undefined,
      page: page.currentPage,
      pageSize: page.pageSize,
    };
    return props.read(params, signal);
  },
);
const [Grid, grid] = useVbenVxeGrid<T>({
  gridClass,
  tableTitle: props.title,
  formOptions: {
    schema: props.schema,
    async handleReset() {
      await grid.formApi.reset();
      emit('entruster', undefined);
      await grid.formApi.validateAndSubmit();
    },
    handleValuesChange(values, fields) {
      if (fields.includes('entrusterId')) emit('entruster', values.entrusterId);
    },
  },
  gridOptions: {
    cellConfig: { height: 58 },
    height: 'auto',
    rowConfig: { isHover: true, keyField: props.keyField },
    pagerConfig: {
      enabled: true,
      pagerCount: 5,
      pageSize: 20,
      pageSizes: [10, 20, 50, 100],
    },
    toolbarConfig: { custom: true },
    columns: columns.value,
    proxyConfig: proxyConfig((): Filters =>
      grid.formApi.getLatestSubmissionValues(),
    ),
  },
});
watch(loadingRows, (value) => grid.setLoading(value));
watch(columns, (value) => grid.setGridOptions({ columns: value }));
watch(
  () => props.schema,
  (schema, previous) => {
    // 动态查询控件被移除时一起清掉它的旧值，切回同一委托人时不复用旧条件。
    const names = new Set(
      schema.flatMap((field) =>
        'fieldName' in field ? [field.fieldName] : [],
      ),
    );
    for (const field of previous) {
      if (
        'fieldName' in field &&
        field.fieldName &&
        !names.has(field.fieldName)
      )
        void grid.formApi.setFieldValue(field.fieldName, undefined);
    }
    grid.formApi.setState({ schema });
  },
);

function confirmAction(row: T, action: 'delete' | 'disable' | 'enable') {
  const remove = action === 'delete';
  const label = $t(`common.action.${action}`);
  Modal.confirm({
    title: $t('common.message.confirmAction', {
      action: label,
      name: props.label(row),
    }),
    okText: label,
    okType: remove ? 'danger' : 'primary',
    async onOk() {
      await (remove
        ? props.remove?.(row)
        : props.changeEnabled(row, action === 'enable'));
      message.success(
        $t(remove ? 'common.message.deleted' : `common.message.${action}`),
      );
      await grid.query();
    },
  });
}
function actionsFor(row: T): JoeTableActionItem[] {
  const toggle = row.enabled ? 'disable' : 'enable';
  return [
    {
      key: 'view',
      type: 'view',
      text: $t('common.action.detail'),
      auth: `${prefix}GetById`,
      onClick: () => emit('open', row, 'detail'),
    },
    {
      key: 'edit',
      type: 'edit',
      text: $t('common.action.edit'),
      auth: `${prefix}UpdateById`,
      ifShow: hasPermission(`${prefix}GetById`),
      onClick: () => emit('open', row, 'edit'),
    },
    ...(props.extra?.(row) ?? []),
    {
      key: toggle,
      type: toggle,
      text: $t(`common.action.${toggle}`),
      auth: `${prefix}Enabled`,
      onClick: () => confirmAction(row, toggle),
    },
    {
      key: 'delete',
      type: 'delete',
      text: $t('common.action.delete'),
      auth: `${prefix}DeleteById`,
      ifShow: !!props.remove,
      onClick: () => confirmAction(row, 'delete'),
    },
  ];
}
function dictValue(row: T, field: string) {
  const value: unknown = Reflect.get(row, field);
  if (typeof value === 'string' || typeof value === 'number') return value;
  return undefined;
}
let savedScroll: undefined | { scrollLeft: number; scrollTop: number };
function remember() {
  savedScroll = grid.grid.getScroll();
}
async function refresh(reload = true) {
  await nextTick();
  if (reload) await grid.query();
  if (savedScroll) {
    await grid.grid.scrollTo(savedScroll.scrollLeft, savedScroll.scrollTop);
    savedScroll = undefined;
  }
}
defineExpose({ refresh, remember });
</script>
<template>
  <div class="@container h-full min-h-0 min-w-0">
    <Grid>
      <template #toolbar-tools>
        <slot name="tools"></slot>
        <Button
          v-if="hasPermission(`${prefix}Create`)"
          type="primary"
          @click="emit('create')"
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
      <template #name="{ row }"><slot name="name" :row="row"></slot> </template>
      <template #roles="{ row }">
        <slot name="roles" :row="row"></slot>
      </template>
      <template #dict="{ row, column }">
        <JoeDictTag
          v-if="dictValue(row, column.field) !== undefined"
          :dict-code="column.params.dictCode"
          :code="dictValue(row, column.field)"
        />
      </template>
      <template #status="{ row }">
        <Tag :color="row.enabled ? 'green' : undefined">
          {{
            $t(row.enabled ? 'common.status.enabled' : 'common.status.disabled')
          }}
        </Tag>
      </template>
      <template #created="{ row }">
        {{ formatDateTime(row.createTime) }}
      </template>
      <template #updated="{ row }">
        {{ formatDateTime(row.updateTime) }}
      </template>
      <template #actions="{ row }">
        <JoeTableAction
          :actions="actionsFor(row)"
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
</template>
