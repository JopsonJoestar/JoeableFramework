<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { SysRoleRow } from '#/api/rights/sys-role/model';
import type { TreeNode } from '#/utils/tree-util';

import { computed, onMounted, shallowRef, useTemplateRef, watch } from 'vue';

import { Page } from '@vben/common-ui';
import {
  ChevronsDown,
  LockKeyhole,
  Plus,
  RotateCw,
  UserRoundPen,
} from '@vben/icons';
import { usePreferences } from '@vben/preferences';

import { JoeTableAction } from '@joeable/ui';
import { Button, message, Modal, Tag } from 'antdv-next';

import {
  getEnabledFilterSchema,
  queryFormOptions,
  useVbenForm,
} from '#/adapter/form';
import { useVbenVxeGrid } from '#/adapter/vxe-table';
import {
  deleteSysRoleById,
  getSysRoleById,
  getSysRoleTree,
  setSysRoleEnabled,
} from '#/api/rights/sys-role';
import { useQueryLayout } from '#/hooks/use-query-layout';
import { useSysRights } from '#/hooks/use-sys-rights';
import { useTableActions } from '#/hooks/use-table-actions';
import { useTreeQuery } from '#/hooks/use-tree-query';
import { $t } from '#/locales';
import { ADMINISTRATOR_ROLE_CODE } from '#/utils/hierarchy';
import { buildTreeNodes } from '#/utils/tree-util';
import SysRoleAuthDrawer from '#/views/rights/sys-role-auth/components/drawer.vue';

import SysRoleEditor from './components/editor.vue';

defineOptions({ name: 'SysRole' });
const { currentRights, isAdmin, hasPermission } = useSysRights();
const { isMobile } = usePreferences();
const actionContainer = useTemplateRef<HTMLElement>('actionContainer');
const editor = shallowRef<{
  parent?: SysRoleRow;
  detail?: SysRoleRow;
  readonly?: boolean;
}>();
const grants = shallowRef<SysRoleRow>();
const permission = 'Admin:Rights:SysRole:';
const { actionWidth, maxVisible } = useTableActions(actionContainer, () =>
  hasPermission([
    `${permission}Create`,
    `${permission}UpdateById`,
    `${permission}DeleteById`,
    `${permission}Enabled`,
    'Admin:Rights:SysRoleAuth:Tree',
  ])
    ? 'standard'
    : 'view',
);

const [QueryForm, formApi] = useVbenForm({
  ...queryFormOptions,
  schema: [
    {
      component: 'Input',
      fieldName: 'sysRoleName',
      label: $t('admin.sysRole.name'),
      componentProps: {
        allowClear: true,
        placeholder: $t('admin.sysRole.nameSearch'),
      },
    },
    {
      component: 'Input',
      fieldName: 'sysRoleCode',
      label: $t('admin.sysRole.code'),
      componentProps: {
        allowClear: true,
        placeholder: $t('admin.sysRole.codeSearch'),
      },
    },
    getEnabledFilterSchema(),
  ],
  handleSubmit: search,
  async handleReset() {
    await formApi.reset();
    await search({});
  },
});

const cellConfig = computed(() => ({ height: isMobile.value ? 56 : 44 }));
const columns = computed<VxeTableGridOptions<TreeNode<SysRoleRow>>['columns']>(
  () => {
    const status = {
      title: $t('common.field.status'),
      field: 'row.enabled',
      width: isMobile.value ? '23%' : 96,
      slots: { default: 'status' },
    };
    return [
      {
        title: $t('admin.sysRole.name'),
        field: 'title',
        treeNode: true,
        align: 'left',
        minWidth: isMobile.value ? '54%' : 220,
        slots: { default: 'name' },
      },
      ...(isMobile.value ? [status] : []),
      {
        title: $t('admin.sysRole.code'),
        field: 'row.sysRoleCode',
        align: 'left',
        showOverflow: 'tooltip',
        width: 176,
        slots: { default: 'code' },
      },
      {
        title: $t('common.field.sort'),
        field: 'row.sortNo',
        width: 76,
        align: 'right',
        headerAlign: 'center',
      },
      ...(isMobile.value ? [] : [status]),
      {
        title: $t('common.field.operation'),
        field: 'operation',
        width: isMobile.value ? '23%' : actionWidth.value,
        fixed: 'right',
        slots: { default: 'actions' },
      },
    ];
  },
);

const [Grid, gridApi] = useVbenVxeGrid<TreeNode<SysRoleRow>>({
  tableTitle: $t('admin.sysRole.title'),
  gridOptions: {
    height: 'auto',
    cellConfig: cellConfig.value,
    pagerConfig: { enabled: false },
    rowConfig: { keyField: 'key', isHover: true },
    treeConfig: { childrenField: 'children', expandAll: true },
    columns: columns.value,
  },
});
watch(columns, (value) =>
  gridApi.setGridOptions({ columns: value, cellConfig: cellConfig.value }),
);
interface Filters {
  enabled?: number;
  sysRoleCode?: string;
  sysRoleName?: string;
}
const filters = shallowRef<Filters>({});
const hiddenCount = useQueryLayout(actionContainer, () => formApi, filters);
const {
  rows,
  failed,
  loading,
  reload: loadSysRoleTree,
  render,
} = useTreeQuery(
  () => gridApi.grid,
  getSysRoleTree,
  (items) => {
    const { enabled, sysRoleName, sysRoleCode } = filters.value;
    const name = sysRoleName?.toLowerCase();
    const code = sysRoleCode?.toLowerCase();
    return buildTreeNodes(items, {
      getId: (row) => row.sysRoleId,
      getTitle: (row) => row.sysRoleName,
      matches: (row) =>
        (enabled === undefined || Number(row.enabled) === enabled) &&
        (!name || row.sysRoleName.toLowerCase().includes(name)) &&
        (!code || row.sysRoleCode.toLowerCase().includes(code)),
    });
  },
);
watch(loading, (value) => gridApi.setLoading(value));

function search(values: Filters) {
  filters.value = values;
  return render();
}
onMounted(loadSysRoleTree);

async function edit(item: SysRoleRow, readonly = false) {
  const detail = await getSysRoleById(item.sysRoleId);
  editor.value = {
    detail,
    readonly,
    parent: rows.value.find((row) => row.sysRoleId === detail.parentId),
  };
}
function confirmChange(
  item: SysRoleRow,
  action: 'delete' | 'disable' | 'enable',
) {
  const remove = action === 'delete';
  const actionText = $t(`common.action.${action}`);
  Modal.confirm({
    title: $t('common.message.confirmAction', {
      action: actionText,
      name: item.sysRoleName,
    }),
    content: remove ? undefined : $t('common.message.independent'),
    okText: actionText,
    okType: remove ? 'danger' : 'primary',
    async onOk() {
      await (remove
        ? deleteSysRoleById(item.sysRoleId)
        : setSysRoleEnabled(item.sysRoleId, action === 'enable'));
      message.success(
        $t(remove ? 'common.message.deleted' : `common.message.${action}`),
      );
      await loadSysRoleTree();
    },
  });
}
function actionsFor(item: SysRoleRow) {
  const toggleAction = item.enabled ? 'disable' : 'enable';
  const current = item.sysRoleId === currentRights.value?.sysRoleId;
  const changeable =
    item.sysRoleCode !== ADMINISTRATOR_ROLE_CODE &&
    (isAdmin.value || item.parentId === currentRights.value?.sysRoleId);
  const actions: JoeTableActionItem[] = [
    {
      key: 'view',
      type: 'view',
      text: $t('common.action.detail'),
      auth: `${permission}GetById`,
      onClick: () => edit(item, true),
    },
    {
      key: 'addChild',
      type: 'addChild',
      text: $t('common.action.addChild'),
      auth: `${permission}Create`,
      ifShow: isAdmin.value || current,
      onClick: () => {
        editor.value = { parent: item };
      },
    },
    {
      key: 'edit',
      type: 'edit',
      text: $t('common.action.edit'),
      auth: `${permission}UpdateById`,
      ifShow: changeable && hasPermission(`${permission}GetById`),
      onClick: () => edit(item),
    },
    {
      key: 'grant',
      type: 'grant',
      text: $t('admin.sysRoleAuth.title'),
      auth: 'Admin:Rights:SysRoleAuth:Tree',
      ifShow: item.parentId === currentRights.value?.sysRoleId,
      onClick: () => {
        grants.value = item;
      },
    },
    {
      key: 'delete',
      type: 'delete',
      text: $t('common.action.delete'),
      auth: `${permission}DeleteById`,
      ifShow: changeable,
      onClick: () => confirmChange(item, 'delete'),
    },
  ];
  const dropdownActions: JoeTableActionItem[] = [
    {
      key: toggleAction,
      type: toggleAction,
      text: $t(`common.action.${toggleAction}`),
      auth: `${permission}Enabled`,
      ifShow: changeable,
      onClick: () => confirmChange(item, toggleAction),
    },
  ];
  return { actions, dropdownActions };
}
</script>
<template>
  <Page auto-content-height>
    <div class="flex h-full min-h-0 min-w-0 flex-col gap-2">
      <section class="@container shrink-0 rounded-md bg-card p-2">
        <QueryForm
          class="[--vben-form-compact-padding:0px] [--vben-form-compact-row-gap:0.5rem]"
        >
          <template #expand-after>
            <span
              v-if="hiddenCount"
              class="-ms-2 text-xs font-medium tabular-nums text-primary"
            >
              {{ `(${hiddenCount})` }}
            </span>
          </template>
        </QueryForm>
      </section>
      <div ref="actionContainer" class="min-h-0 min-w-0 flex-1">
        <Grid>
          <template #toolbar-tools>
            <div class="flex flex-wrap gap-1 md:gap-2">
              <Button
                v-if="hasPermission(`${permission}Create`)"
                type="primary"
                @click="
                  editor = {
                    parent: rows.find(
                      (row) => row.sysRoleId === currentRights?.sysRoleId,
                    ),
                  }
                "
              >
                <template #icon><Plus class="size-4" /></template>
                {{ $t('admin.sysRole.add') }}
              </Button>
              <Button
                type="text"
                :title="$t('common.action.expand')"
                @click="gridApi.grid.setAllTreeExpand(true)"
              >
                <ChevronsDown v-if="isMobile" class="size-4" />
                <span v-else>{{ $t('common.action.expand') }}</span>
              </Button>
              <Button
                type="text"
                :title="$t('common.action.collapse')"
                @click="gridApi.grid.setAllTreeExpand(false)"
              >
                <ChevronsDown v-if="isMobile" class="size-4 rotate-180" />
                <span v-else>{{ $t('common.action.collapse') }}</span>
              </Button>
            </div>
            <Button
              type="text"
              :loading="loading"
              :title="$t('common.action.refresh')"
              @click="loadSysRoleTree"
            >
              <template #icon>
                <RotateCw class="size-4" />
              </template>
            </Button>
          </template>
          <template #name="{ row: node }">
            <span
              class="inline-flex max-w-full items-center gap-2 align-middle font-medium"
            >
              <component
                :is="
                  node.row.sysRoleCode === ADMINISTRATOR_ROLE_CODE
                    ? LockKeyhole
                    : UserRoundPen
                "
                class="size-4 text-primary shrink-0"
              />
              <span
                class="flex min-w-0 flex-col items-start md:flex-row md:items-center md:gap-2"
              >
                <span class="max-w-full truncate" :title="node.title">{{
                  node.title
                }}</span>
                <span class="flex gap-1 empty:hidden">
                  <Tag
                    v-if="node.key === currentRights?.sysRoleId"
                    color="blue"
                  >
                    {{ $t('common.status.current') }}
                  </Tag>
                  <Tag
                    v-if="node.row.sysRoleCode === ADMINISTRATOR_ROLE_CODE"
                    color="purple"
                  >
                    {{ $t('common.status.builtIn') }}
                  </Tag>
                </span>
              </span>
            </span>
          </template>
          <template #code="{ row: node }">
            <span class="font-mono text-xs" :title="node.row.sysRoleCode">{{
              node.row.sysRoleCode
            }}</span>
          </template>
          <template #status="{ row: node }">
            <Tag :color="node.row.enabled ? 'green' : undefined">
              {{
                $t(
                  node.row.enabled
                    ? 'common.status.enabled'
                    : 'common.status.disabled',
                )
              }}
            </Tag>
          </template>
          <template #actions="{ row: node }">
            <JoeTableAction
              align="center"
              :has-permission="hasPermission"
              :more-text="$t('common.action.more')"
              v-bind="actionsFor(node.row)"
              :max-visible="maxVisible"
            />
          </template>
          <template #empty>
            <Button v-if="failed" type="link" @click="loadSysRoleTree">
              {{ $t('common.message.retryHint') }}
            </Button>
            <span v-else>{{
              $t(
                rows.length
                  ? 'common.message.noMatches'
                  : 'common.message.noItems',
              )
            }}</span>
          </template>
        </Grid>
      </div>
    </div>
    <SysRoleEditor
      v-if="editor"
      v-bind="editor"
      :rows="rows"
      @closed="editor = undefined"
      @saved="loadSysRoleTree"
    />
    <SysRoleAuthDrawer
      v-if="grants"
      :role="grants"
      @closed="grants = undefined"
    />
  </Page>
</template>
