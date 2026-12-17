<script setup lang="ts">
import type { LoginLogFilters } from './utils/log-util';

import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { SysLoginLogRow } from '#/api/logging/sys-login-log/model';

import { computed, ref, useTemplateRef, watch } from 'vue';

import { Page } from '@vben/common-ui';
import { RotateCw } from '@vben/icons';
import { usePreferences } from '@vben/preferences';
import { useTimezoneStore } from '@vben/stores';

import { JoeTableAction } from '@joeable/ui';
import { Button, Tag } from 'antdv-next';

import { useVbenVxeGrid } from '#/adapter/vxe-table';
import { getSysLoginLogPage } from '#/api/logging/sys-login-log';
import { usePageQuery } from '#/hooks/use-page-query';
import { useQueryLayout } from '#/hooks/use-query-layout';
import { useSysRights } from '#/hooks/use-sys-rights';
import { $t } from '#/locales';

import { formatLogTime, recentLogDates } from '../utils/log-util';
import SysLoginLogDetailDrawer from './components/detail-drawer.vue';
import { buildLoginLogQuery, eventColors } from './utils/log-util';

defineOptions({ name: 'SysLoginLog' });

function eventColor(event: NonNullable<SysLoginLogRow['loginEventType']>) {
  return eventColors[event];
}

const { hasPermission } = useSysRights();
const detailPermission = 'Admin:Logging:SysLoginLog:GetById';
const selectedId = ref<string>();
const zone = useTimezoneStore();
const { isMobile: mobile } = usePreferences();
const container = useTemplateRef<HTMLElement>('container');
const { appliedFilters, gridClass, proxyConfig, failed, loadingRows } =
  usePageQuery((page, filters: LoginLogFilters, signal) =>
    getSysLoginLogPage(
      buildLoginLogQuery(page, filters, zone.timezone),
      signal,
    ),
  );
const tableLayout = computed<
  Pick<
    VxeTableGridOptions<SysLoginLogRow>,
    'cellConfig' | 'columns' | 'pagerConfig'
  >
>(() => ({
  cellConfig: { height: mobile.value ? 88 : 44 },
  pagerConfig: {
    enabled: true,
    pagerCount: mobile.value ? 5 : 7,
    pageSize: 20,
    pageSizes: [10, 20, 50, 100],
  },
  columns: [
    {
      field: 'loginTime',
      visible: !mobile.value,
      title: $t('admin.sysLoginLog.time'),
      width: 176,
      className: 'whitespace-nowrap tabular-nums',
      formatter: ({ row }: { row: SysLoginLogRow }) =>
        formatLogTime(row.loginTime, zone.timezone),
    },
    {
      field: 'sysUserCode',
      title: $t('admin.sysUser.account'),
      minWidth: mobile.value ? 136 : 145,
      align: 'left',
      slots: { default: 'account' },
    },
    {
      field: 'sysUserName',
      visible: !mobile.value,
      title: $t('admin.sysUser.name'),
      minWidth: 110,
      align: 'left',
    },
    {
      field: 'sysOrgName',
      visible: !mobile.value,
      title: $t('admin.sysLoginLog.org'),
      minWidth: 132,
      align: 'left',
    },
    {
      field: 'sysRoleName',
      visible: !mobile.value,
      title: $t('common.field.role'),
      minWidth: 120,
      align: 'left',
    },
    {
      field: 'loginIp',
      visible: !mobile.value,
      title: $t('admin.sysLoginLog.ip'),
      minWidth: 145,
      align: 'left',
    },
    {
      field: 'loginEventType',
      title: $t('admin.sysLoginLog.event'),
      width: mobile.value ? 104 : 146,
      slots: { default: 'event' },
    },
    {
      field: 'operation',
      title: $t('common.field.operation'),
      fixed: 'right',
      width: mobile.value ? 80 : 96,
      visible: hasPermission(detailPermission),
      slots: { default: 'actions' },
    },
  ],
}));
const [GridTable, grid] = useVbenVxeGrid<SysLoginLogRow>({
  gridClass,
  tableTitle: $t('admin.sysLoginLog.title'),
  formOptions: {
    schema: [
      {
        fieldName: 'userKeyword',
        label: $t('admin.sysLoginLog.user'),
        component: 'Input',
        componentProps: {
          allowClear: true,
          placeholder: $t('admin.sysLoginLog.userHint'),
        },
      },
      {
        fieldName: 'eventType',
        label: $t('admin.sysLoginLog.event'),
        component: 'Select',
        componentProps: {
          allowClear: true,
          placeholder: $t('admin.sysLoginLog.allEvents'),
          options: Object.keys(eventColors).map((value) => ({
            label: $t(`admin.sysLoginLog.events.${value}`),
            value,
          })),
        },
      },
      {
        fieldName: 'loginDates',
        label: $t('admin.sysLoginLog.time'),
        component: 'RangePicker',
        defaultValue: recentLogDates(zone.timezone),
        componentProps: { allowClear: true, valueFormat: 'YYYY-MM-DD' },
      },
      {
        fieldName: 'loginIp',
        label: $t('admin.sysLoginLog.ip'),
        component: 'Input',
        componentProps: { allowClear: true },
      },
      {
        fieldName: 'sysOrgName',
        label: $t('admin.sysLoginLog.org'),
        component: 'Input',
        componentProps: { allowClear: true },
      },
      {
        fieldName: 'sysRoleName',
        label: $t('common.field.role'),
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
    rowConfig: { isHover: true, keyField: 'sysLoginLogId' },
    proxyConfig: proxyConfig((): LoginLogFilters =>
      grid.formApi.getLatestSubmissionValues(),
    ),
  },
});
const hiddenCount = useQueryLayout(
  container,
  () => grid.formApi,
  appliedFilters,
);
watch(tableLayout, (value) => grid.setGridOptions(value));
watch(loadingRows, (value) => grid.setLoading(value));

watch(
  () => zone.timezone,
  () => grid.reload(),
);
</script>

<template>
  <Page auto-content-height>
    <div ref="container" class="@container h-full min-h-0 min-w-0">
      <GridTable>
        <template #expand-after>
          <span
            v-if="hiddenCount"
            class="-ms-2 text-xs font-medium tabular-nums text-primary"
          >
            {{ `(${hiddenCount})` }}
          </span>
        </template>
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
        <template #account="{ row }">
          <div v-if="row.sysUserCode" class="truncate">
            {{ row.sysUserCode }}
          </div>
          <div v-if="mobile" class="text-xs leading-5 text-muted-foreground">
            <div
              class="truncate"
              :title="
                [row.sysUserName, row.loginIp].filter(Boolean).join(' · ')
              "
            >
              {{ [row.sysUserName, row.loginIp].filter(Boolean).join(' · ') }}
            </div>
            <div class="whitespace-nowrap text-[11px] tabular-nums">
              {{ formatLogTime(row.loginTime, zone.timezone) }}
            </div>
          </div>
        </template>
        <template #event="{ row }">
          <Tag
            v-if="row.loginEventType"
            :color="eventColor(row.loginEventType)"
          >
            {{ $t(`admin.sysLoginLog.events.${row.loginEventType}`) }}
          </Tag>
        </template>
        <template #actions="{ row }">
          <JoeTableAction
            :has-permission="hasPermission"
            :actions="[
              {
                key: 'view',
                type: 'view',
                text: $t('common.action.detail'),
                auth: detailPermission,
                onClick: () => {
                  selectedId = row.sysLoginLogId;
                },
              },
            ]"
            align="center"
          />
        </template>
      </GridTable>
    </div>
    <SysLoginLogDetailDrawer
      v-if="selectedId"
      :sys-login-log-id="selectedId"
      @closed="selectedId = undefined"
    />
  </Page>
</template>
