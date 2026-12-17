<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import type { SysUserEditorProps } from './components/editor.vue';

import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { SysUserRow, SysUserSummary } from '#/api/rights/sys-user/model';

import { computed, shallowRef, useTemplateRef, watch } from 'vue';

import { Page } from '@vben/common-ui';
import { Plus, RotateCw } from '@vben/icons';
import { usePreferences } from '@vben/preferences';

import { JoeTableAction } from '@joeable/ui';
import { Button, message, Modal, Tag } from 'antdv-next';

import { getEnabledFilterSchema } from '#/adapter/form';
import { useVbenVxeGrid } from '#/adapter/vxe-table';
import {
  deleteSysUserById,
  getSysUserById,
  getSysUserPage,
  setSysUserEnabled,
} from '#/api/rights/sys-user';
import { usePageQuery } from '#/hooks/use-page-query';
import { useQueryLayout } from '#/hooks/use-query-layout';
import { useSysRights } from '#/hooks/use-sys-rights';
import { useTableActions } from '#/hooks/use-table-actions';
import { $t } from '#/locales';
import { formatDateTime } from '#/utils/date-util';
import SysRightsDrawer from '#/views/rights/sys-rights/components/drawer.vue';

import SysUserEditor from './components/editor.vue';
import UserAvatar from './components/user-avatar.vue';

defineOptions({ name: 'SysUser' });
const { isMobile } = usePreferences();
const { canManageAccounts, canModifyAccount, currentRights, hasPermission } =
  useSysRights();
const actionContainer = useTemplateRef<HTMLElement>('actionContainer');
const prefix = 'Admin:Rights:SysUser:';
const identityPermission = 'Admin:Rights:SysRights:';
const { actionWidth, maxVisible } = useTableActions(actionContainer, () => {
  if (canManageAccounts.value) return 'user';
  return hasPermission(`${identityPermission}List`) ? 'compact' : 'view';
});
const editor = shallowRef<SysUserEditorProps>();
const identity = shallowRef<{ user: SysUserSummary; assignOnOpen?: boolean }>();
const columns = computed<VxeTableGridOptions<SysUserRow>['columns']>(() => {
  const status = {
    field: 'enabled',
    title: $t('common.field.status'),
    width: isMobile.value ? '23%' : 88,
    slots: { default: 'status' },
  };
  return [
    {
      field: 'sysUserName',
      title: $t('admin.sysUser.name'),
      align: 'left',
      minWidth: isMobile.value ? '54%' : 200,
      fixed: isMobile.value ? undefined : 'left',
      slots: { default: 'name' },
    },
    ...(isMobile.value ? [status] : []),
    {
      field: 'sysUserCode',
      title: $t('admin.sysUser.account'),
      align: 'left',
      minWidth: 140,
      showOverflow: 'tooltip',
    },
    ...(isMobile.value ? [] : [status]),
    {
      field: 'sysUserMobile',
      visible: canManageAccounts.value,
      title: $t('admin.sysUser.phone'),
      align: 'left',
      width: 140,
      showOverflow: 'tooltip',
    },
    {
      field: 'sysUserEmail',
      visible: canManageAccounts.value,
      title: $t('admin.sysUser.email'),
      align: 'left',
      minWidth: 200,
      showOverflow: 'tooltip',
    },
    {
      field: 'lastLoginTime',
      visible: canManageAccounts.value,
      title: $t('admin.sysUser.lastLogin'),
      width: 176,
      slots: { default: 'lastLogin' },
    },
    {
      field: 'createTime',
      title: $t('common.field.createTime'),
      width: 176,
      slots: { default: 'created' },
    },
    {
      field: 'operation',
      title: $t('common.field.operation'),
      width: isMobile.value ? '23%' : actionWidth.value,
      fixed: 'right',
      slots: { default: 'actions' },
    },
  ];
});
interface UserFilters {
  sysUserCode?: string;
  sysUserName?: string;
  enabled?: number;
}
const { appliedFilters, gridClass, proxyConfig, failed, loadingRows } =
  usePageQuery((page, values: UserFilters, signal) =>
    getSysUserPage(
      {
        sysUserCode: values.sysUserCode || undefined,
        sysUserName: values.sysUserName || undefined,
        enabled:
          typeof values.enabled === 'number' ? values.enabled === 1 : undefined,
        page: page.currentPage,
        pageSize: page.pageSize,
      },
      signal,
    ),
  );
const [Grid, grid] = useVbenVxeGrid<SysUserRow>({
  gridClass,
  tableTitle: $t('admin.sysUser.title'),
  formOptions: {
    handleReset: reset,
    schema: [
      {
        fieldName: 'sysUserCode',
        label: $t('admin.sysUser.account'),
        component: 'Input',
        componentProps: {
          allowClear: true,
          placeholder: $t('admin.sysUser.accountSearch'),
        },
      },
      {
        fieldName: 'sysUserName',
        label: $t('admin.sysUser.name'),
        component: 'Input',
        componentProps: {
          allowClear: true,
          placeholder: $t('admin.sysUser.nameSearch'),
        },
      },
      getEnabledFilterSchema(),
    ],
  },
  gridOptions: {
    cellConfig: { height: 58 },
    height: 'auto',
    rowConfig: { isHover: true, keyField: 'sysUserId' },
    pagerConfig: {
      enabled: true,
      pagerCount: 5,
      pageSize: 20,
      pageSizes: [10, 20, 50, 100],
    },
    proxyConfig: proxyConfig((): UserFilters =>
      grid.formApi.getLatestSubmissionValues(),
    ),
    columns: columns.value,
  },
});
const hiddenCount = useQueryLayout(
  actionContainer,
  () => grid.formApi,
  appliedFilters,
);
watch(loadingRows, (value) => grid.setLoading(value));
watch(columns, (value) => grid.setGridOptions({ columns: value }));
async function reset(): Promise<void> {
  await grid.formApi.reset();
  await grid.formApi.validateAndSubmit();
}
async function open(row: SysUserRow, mode: 'detail' | 'edit') {
  editor.value = { mode, user: await getSysUserById(row.sysUserId) };
}
function confirmChange(
  row: SysUserRow,
  action: 'delete' | 'disable' | 'enable',
) {
  const remove = action === 'delete';
  const actionText = $t(`common.action.${action}`);
  const disableWarning =
    action === 'disable' ? $t('admin.sysUser.reloginHint') : undefined;
  Modal.confirm({
    title: $t('common.message.confirmAction', {
      action: actionText,
      name: row.sysUserName,
    }),
    content: remove ? $t('admin.sysUser.removeWarning') : disableWarning,
    okText: actionText,
    okType: remove ? 'danger' : 'primary',
    async onOk() {
      await (remove
        ? deleteSysUserById(row.sysUserId)
        : setSysUserEnabled(row.sysUserId, action === 'enable'));
      message.success(
        $t(remove ? 'common.message.deleted' : `common.message.${action}`),
      );
      await grid.query();
    },
  });
}
function actionsFor(row: SysUserRow) {
  const writable = canModifyAccount(row.sysUserId);
  const toggleAction = row.enabled ? 'disable' : 'enable';
  const canEdit =
    writable &&
    hasPermission(`${prefix}GetById`) &&
    hasPermission(`${prefix}UpdateById`);
  const detail: JoeTableActionItem = {
    key: 'view',
    type: 'view',
    text: $t('common.action.detail'),
    auth: `${prefix}GetById`,
    onClick: () => open(row, 'detail'),
  };
  const actions: JoeTableActionItem[] = [
    canEdit
      ? {
          key: 'edit',
          type: 'edit',
          text: $t('common.action.edit'),
          onClick: () => open(row, 'edit'),
        }
      : detail,
    {
      key: 'identity',
      type: 'identity',
      text: $t('admin.sysRights.title'),
      auth: `${identityPermission}List`,
      onClick: () => {
        identity.value = { user: row };
      },
    },
  ];
  const dropdownActions: JoeTableActionItem[] = [
    ...(canEdit ? [detail] : []),
    {
      key: toggleAction,
      type: toggleAction,
      text: $t(`common.action.${toggleAction}`),
      auth: `${prefix}Enabled`,
      ifShow: writable,
      onClick: () => confirmChange(row, toggleAction),
    },
    {
      key: 'resetPassword',
      type: 'resetPassword',
      text: $t('admin.sysUser.resetPwd'),
      auth: `${prefix}ResetPwd`,
      ifShow: writable,
      onClick: () => {
        editor.value = { mode: 'reset', user: row };
      },
    },
    {
      key: 'delete',
      type: 'delete',
      text: $t('common.action.delete'),
      auth: `${prefix}DeleteById`,
      ifShow: writable,
      onClick: () => confirmChange(row, 'delete'),
    },
  ];
  return { actions, dropdownActions };
}
function saved(created?: SysUserSummary) {
  if (!created) {
    void grid.query();
    return;
  }
  void reset();
  if (
    !hasPermission(`${identityPermission}List`) ||
    !hasPermission(`${identityPermission}Create`)
  ) {
    message.success($t('admin.sysUser.assignLater'));
    return;
  }
  Modal.confirm({
    title: $t('admin.sysUser.assignNow'),
    content: $t('admin.sysUser.assignHint'),
    okText: $t('admin.sysRights.title'),
    cancelText: $t('admin.sysUser.later'),
    onOk() {
      identity.value = { user: created, assignOnOpen: true };
    },
  });
}
</script>
<template>
  <Page auto-content-height>
    <div ref="actionContainer" class="@container h-full min-h-0 min-w-0">
      <Grid>
        <template #expand-after>
          <span
            v-if="hiddenCount"
            class="-ms-2 text-xs font-medium tabular-nums text-primary"
          >
            {{ `(${hiddenCount})` }}
          </span>
        </template>
        <template #toolbar-tools>
          <Button
            v-if="canManageAccounts && hasPermission(`${prefix}Create`)"
            type="primary"
            @click="editor = { mode: 'create' }"
          >
            <template #icon><Plus class="size-4" /></template>
            {{ $t('admin.sysUser.add') }}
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
        <template #name="{ row }">
          <div class="flex min-w-0 items-center gap-2">
            <UserAvatar
              v-if="!loadingRows"
              :key="row.sysUserId"
              :user="row"
              class="shrink-0"
            />
            <span class="truncate font-medium" :title="row.sysUserName">
              {{ row.sysUserName }}
            </span>
            <Tag
              v-if="row.sysUserId === currentRights?.sysUserId"
              class="shrink-0"
              color="blue"
            >
              {{ $t('common.status.current') }}
            </Tag>
          </div>
        </template>
        <template #created="{ row }">
          <span class="whitespace-nowrap tabular-nums">{{
            formatDateTime(row.createTime)
          }}</span>
        </template>
        <template #lastLogin="{ row }">
          <span v-if="!row.lastLoginTime" class="text-muted-foreground">{{
            $t('admin.sysUser.never')
          }}</span>
          <span v-else class="whitespace-nowrap tabular-nums">{{
            formatDateTime(row.lastLoginTime)
          }}</span>
        </template>
        <template #empty>
          <Button v-if="failed" type="link" @click="grid.query()">
            {{ $t('common.message.retryHint') }}
          </Button>
          <span v-else-if="!loadingRows">{{
            $t('common.message.noMatches')
          }}</span>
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
        <template #actions="{ row }">
          <JoeTableAction
            :has-permission="hasPermission"
            v-bind="actionsFor(row)"
            :max-visible="maxVisible"
            align="center"
            :more-text="$t('common.action.more')"
          />
        </template>
      </Grid>
    </div>
    <SysUserEditor
      v-if="editor"
      v-bind="editor"
      @closed="editor = undefined"
      @saved="saved"
    />
    <SysRightsDrawer
      v-if="identity"
      v-bind="identity"
      @closed="identity = undefined"
      @changed="grid.query()"
    />
  </Page>
</template>
