<script setup lang="ts">
import type { VxeTableGridOptions } from '@joeable/core/adapter/vxe-table';

import type { SysLogRow } from '../../../api/logging/sys-log/model';
import type { LogFilters } from './sys-log-query';

import { computed, ref, watch } from 'vue';

import { Page } from '@vben/common-ui';
import { RotateCw } from '@vben/icons';
import { usePreferences } from '@vben/preferences';
import { useTimezoneStore } from '@vben/stores';

import { rangeQueryClass } from '@joeable/core/adapter/form';
import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { usePageQuery } from '@joeable/core/hooks/use-page-query';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { useTableActions } from '@joeable/core/hooks/use-table-actions';
import { $t } from '@joeable/core/locales';
import { JoeTableAction } from '@joeable/ui';
import { Button, Tag } from 'antdv-next';

import { getSysLogPage } from '../../../api/logging/sys-log';
import { formatLogTime, recentLogDates } from '../shared/detail/log-time';
import SysLogDetailDrawer from './components/sys-log-detail-drawer.vue';
import { buildLogQuery, formatDuration, logResult } from './sys-log-query';

defineOptions({ name: 'SysLog' });

const { hasPermission } = useSysRights();
const detailPermission = 'Admin:Logging:SysLog:GetById';
const selectedId = ref<string>();
const zone = useTimezoneStore();
const { isMobile: mobile } = usePreferences();
const { actionWidth } = useTableActions('view');
const { gridClass, proxyConfig, failed, loadingRows } = usePageQuery(
  (page, filters: LogFilters, signal) =>
    getSysLogPage(buildLogQuery(page, filters, zone.timezone), signal),
);
const tableLayout = computed<
  Pick<VxeTableGridOptions<SysLogRow>, 'cellConfig' | 'columns' | 'pagerConfig'>
>(() => ({
  cellConfig: { height: mobile.value ? 88 : 56 },
  pagerConfig: {
    enabled: true,
    pagerCount: mobile.value ? 5 : 7,
    pageSize: 20,
    pageSizes: [10, 20, 50, 100],
  },
  columns: [
    {
      field: 'operationTime',
      visible: !mobile.value,
      title: $t('admin.sysLog.time'),
      width: 176,
      className: 'whitespace-nowrap tabular-nums',
      formatter: ({ row }: { row: SysLogRow }) =>
        formatLogTime(row.operationTime, zone.timezone),
    },
    {
      field: 'moduleName',
      visible: !mobile.value,
      title: $t('admin.sysLog.module'),
      minWidth: 125,
      align: 'left',
    },
    {
      field: 'operationName',
      title: $t('admin.sysLog.operation'),
      minWidth: mobile.value ? 148 : 155,
      align: 'left',
      slots: { default: 'operationName' },
    },
    {
      field: 'operatorName',
      visible: !mobile.value,
      title: $t('admin.sysLog.operator'),
      minWidth: 155,
      align: 'left',
      slots: { default: 'operator' },
    },
    {
      field: 'success',
      title: $t('admin.sysLog.result'),
      width: mobile.value ? 84 : 110,
      slots: { default: 'result' },
    },
    {
      field: 'durationMs',
      visible: !mobile.value,
      title: $t('admin.sysLog.duration'),
      width: 110,
      headerAlign: 'center',
      align: 'right',
      formatter: ({ row }: { row: SysLogRow }) =>
        formatDuration(row.durationMs),
    },
    {
      field: 'operation',
      title: $t('common.field.operation'),
      fixed: 'right',
      width: actionWidth.value,
      visible: hasPermission(detailPermission),
      slots: { default: 'actions' },
    },
  ],
}));
const [GridTable, grid] = useVbenVxeGrid<SysLogRow>({
  gridClass,
  tableTitle: $t('admin.sysLog.title'),
  formOptions: {
    wrapperClass: rangeQueryClass,
    commonConfig: { labelWidth: 'max-content' },
    schema: [
      {
        fieldName: 'operationName',
        label: $t('admin.sysLog.operation'),
        component: 'Input',
        componentProps: { allowClear: true },
      },
      {
        fieldName: 'success',
        label: $t('admin.sysLog.result'),
        component: 'Select',
        componentProps: {
          allowClear: true,
          placeholder: $t('admin.sysLog.all'),
          options: [
            { label: $t('admin.sysLog.ok'), value: 1 },
            { label: $t('admin.sysLog.fail'), value: 0 },
          ],
        },
      },
      {
        fieldName: 'operationDates',
        label: $t('admin.sysLog.time'),
        component: 'RangePicker',
        formItemClass: '@[500px]:col-span-2',
        defaultValue: recentLogDates(zone.timezone),
        componentProps: { allowClear: true, valueFormat: 'YYYY-MM-DD' },
      },
      {
        fieldName: 'moduleName',
        label: $t('admin.sysLog.module'),
        component: 'Input',
        componentProps: { allowClear: true },
      },
      {
        fieldName: 'businessId',
        label: $t('admin.sysLog.businessId'),
        component: 'Input',
        componentProps: { allowClear: true },
      },
      {
        fieldName: 'traceId',
        label: $t('admin.sysLog.traceId'),
        component: 'Input',
        componentProps: { allowClear: true },
      },
    ],
  },
  gridOptions: {
    ...tableLayout.value,
    height: 'auto',
    rowConfig: { isHover: true, keyField: 'sysLogId' },
    proxyConfig: proxyConfig((): LogFilters =>
      grid.formApi.getLatestSubmissionValues(),
    ),
  },
});
watch(tableLayout, (value) => grid.setGridOptions(value));
watch(loadingRows, (value) => grid.setLoading(value));

watch(
  () => zone.timezone,
  () => grid.reload(),
);
</script>

<template>
  <Page auto-content-height>
    <div class="@container h-full min-h-0 min-w-0">
      <GridTable>
        <template #empty>
          <Button v-if="failed" type="link" @click="grid.query()">
            {{ $t('common.message.retryHint') }}
          </Button>
          <span v-else-if="!loadingRows">{{
            $t('common.message.noMatches')
          }}</span>
        </template>
        <template #toolbar-tools>
          <span class="mr-2 text-xs text-muted-foreground">{{
            zone.timezone
          }}</span>
          <Button
            type="text"
            :title="$t('common.action.refresh')"
            @click="grid.query()"
          >
            <template #icon><RotateCw class="size-4" /></template>
          </Button>
        </template>
        <template #operationName="{ row }">
          <div
            v-if="row.operationName"
            class="truncate"
            :title="row.operationName"
          >
            {{ row.operationName }}
          </div>
          <div v-if="mobile" class="text-xs leading-5 text-muted-foreground">
            <div class="truncate">
              {{
                [
                  row.moduleName,
                  row.operatorName || row.operatorCode || row.operatorId,
                ]
                  .filter(Boolean)
                  .join(' · ')
              }}
            </div>
            <div class="whitespace-nowrap text-[11px] tabular-nums">
              {{ formatLogTime(row.operationTime, zone.timezone) }}
            </div>
          </div>
        </template>
        <template #operator="{ row }">
          <div class="truncate" :title="row.operatorId || undefined">
            {{ row.operatorName || row.operatorCode || row.operatorId }}
          </div>
          <div
            v-if="row.operatorName && row.operatorCode"
            class="truncate text-xs text-muted-foreground"
          >
            {{ row.operatorCode }}
          </div>
        </template>
        <template #result="{ row }">
          <Tag
            v-if="typeof row.success === 'boolean'"
            :color="logResult(row.success).color"
          >
            {{ $t(logResult(row.success).label) }}
          </Tag>
          <div
            v-if="mobile && typeof row.durationMs === 'number'"
            class="text-xs text-muted-foreground"
            :class="{ 'mt-1': typeof row.success === 'boolean' }"
          >
            {{ formatDuration(row.durationMs) }}
          </div>
        </template>
        <template #actions="{ row }">
          <JoeTableAction
            :has-permission="hasPermission"
            :more-text="$t('common.action.more')"
            :actions="[
              {
                key: 'view',
                type: 'view',
                text: $t('common.action.detail'),
                auth: detailPermission,
                onClick: () => {
                  selectedId = row.sysLogId;
                },
              },
            ]"
            align="center"
          />
        </template>
      </GridTable>
    </div>
    <SysLogDetailDrawer
      v-if="selectedId"
      :sys-log-id="selectedId"
      @closed="selectedId = undefined"
    />
  </Page>
</template>
