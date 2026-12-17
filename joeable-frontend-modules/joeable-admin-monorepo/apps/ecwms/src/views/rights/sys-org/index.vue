<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { SysOrgRow } from '#/api/rights/sys-org/model';
import type { TreeNode } from '#/utils/tree-util';

import { computed, h, onMounted, shallowRef, useTemplateRef, watch } from 'vue';

import { Page } from '@vben/common-ui';
import { ChevronsDown, LayoutGrid, List, RotateCw } from '@vben/icons';
import { usePreferences } from '@vben/preferences';

import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { Button, message, Modal, Tag } from 'antdv-next';

import {
  getEnabledFilterSchema,
  queryFormOptions,
  useVbenForm,
} from '#/adapter/form';
import { useVbenVxeGrid } from '#/adapter/vxe-table';
import { SysDictCode } from '#/api/basedata/sys-dict/model';
import {
  deleteSysOrgById,
  getSysOrgById,
  getSysOrgTree,
  setSysOrgEnabled,
} from '#/api/rights/sys-org';
import { OrgType } from '#/api/rights/sys-org/model';
import { useQueryLayout } from '#/hooks/use-query-layout';
import { useSysRights } from '#/hooks/use-sys-rights';
import { useTableActions } from '#/hooks/use-table-actions';
import { useTreeQuery } from '#/hooks/use-tree-query';
import { $t } from '#/locales';
import { ROOT_ORG_CODE } from '#/utils/hierarchy';
import { buildTreeNodes } from '#/utils/tree-util';

import SysOrgEditor from './components/editor.vue';

defineOptions({ name: 'SysOrg' });
const { currentRights, isAdmin, hasPermission } = useSysRights();
const { isMobile } = usePreferences();
const actionContainer = useTemplateRef<HTMLElement>('actionContainer');
const editor = shallowRef<{
  parent?: SysOrgRow;
  detail?: SysOrgRow;
  readonly?: boolean;
}>();

const permission = 'Admin:Rights:SysOrg:';
const { actionWidth, maxVisible } = useTableActions(actionContainer, () =>
  hasPermission([
    `${permission}Create`,
    `${permission}UpdateById`,
    `${permission}DeleteById`,
    `${permission}Enabled`,
  ])
    ? 'standard'
    : 'view',
);

const [QueryForm, formApi] = useVbenForm({
  ...queryFormOptions,
  schema: [
    {
      component: 'Input',
      fieldName: 'sysOrgName',
      label: $t('admin.sysOrg.name'),
      componentProps: {
        allowClear: true,
        placeholder: $t('admin.sysOrg.nameSearch'),
      },
    },
    {
      component: 'Input',
      fieldName: 'sysOrgCode',
      label: $t('admin.sysOrg.code'),
      componentProps: {
        allowClear: true,
        placeholder: $t('admin.sysOrg.codeSearch'),
      },
    },
    {
      component: 'JoeDictSelect',
      fieldName: 'sysOrgType',
      label: $t('admin.sysOrg.type'),
      componentProps: {
        dictCode: SysDictCode.SYS_ORG_TYPE,
        allowClear: true,
        placeholder: $t('admin.sysOrg.typeFilter'),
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
const columns = computed<VxeTableGridOptions<TreeNode<SysOrgRow>>['columns']>(
  () => {
    const status = {
      title: $t('common.field.status'),
      field: 'row.enabled',
      width: isMobile.value ? '23%' : 96,
      slots: { default: 'status' },
    };
    return [
      {
        title: $t('admin.sysOrg.name'),
        field: 'title',
        treeNode: true,
        align: 'left',
        minWidth: isMobile.value ? '54%' : 220,
        slots: { default: 'name' },
      },
      ...(isMobile.value ? [status] : []),
      {
        title: $t('admin.sysOrg.code'),
        field: 'row.sysOrgCode',
        align: 'left',
        showOverflow: 'tooltip',
        width: 152,
        slots: { default: 'code' },
      },
      {
        title: $t('admin.sysOrg.type'),
        field: 'row.sysOrgType',
        width: 115,
        slots: { default: 'type' },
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

const [Grid, gridApi] = useVbenVxeGrid<TreeNode<SysOrgRow>>({
  tableTitle: $t('admin.sysOrg.title'),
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
  sysOrgCode?: string;
  sysOrgName?: string;
  sysOrgType?: SysOrgRow['sysOrgType'];
}
const filters = shallowRef<Filters>({});
const hiddenCount = useQueryLayout(actionContainer, () => formApi, filters);
const {
  rows,
  failed,
  loading,
  reload: loadSysOrgTree,
  render,
} = useTreeQuery(
  () => gridApi.grid,
  getSysOrgTree,
  (items) => {
    const { enabled, sysOrgName, sysOrgCode, sysOrgType } = filters.value;
    const name = sysOrgName?.toLowerCase();
    const code = sysOrgCode?.toLowerCase();
    return buildTreeNodes(items, {
      getId: (row) => row.sysOrgId,
      getTitle: (row) => row.sysOrgName,
      matches: (row) =>
        (enabled === undefined || Number(row.enabled) === enabled) &&
        (!sysOrgType || row.sysOrgType === sysOrgType) &&
        (!name || row.sysOrgName.toLowerCase().includes(name)) &&
        (!code || row.sysOrgCode.toLowerCase().includes(code)),
    });
  },
);
watch(loading, (value) => gridApi.setLoading(value));

function search(values: Filters) {
  filters.value = values;
  return render();
}
onMounted(loadSysOrgTree);

async function edit(item: SysOrgRow, readonly = false) {
  const detail = await getSysOrgById(item.sysOrgId);
  editor.value = {
    detail,
    readonly,
    parent: rows.value.find((row) => row.sysOrgId === detail.parentId),
  };
}
function confirmChange(
  item: SysOrgRow,
  action: 'delete' | 'disable' | 'enable',
) {
  const remove = action === 'delete';
  const actionText = $t(`common.action.${action}`);
  let content;
  if (action === 'disable') {
    const warning =
      item.sysOrgId === currentRights.value?.sysOrgId
        ? 'admin.sysOrg.currentOrgWarning'
        : 'admin.sysOrg.disableWarning';
    content = h('div', [
      h('p', $t(warning)),
      h('p', { class: 'mt-2 font-medium' }, $t('admin.sysOrg.revokeWarning')),
    ]);
  } else if (action === 'enable') {
    content = $t('common.message.independent');
  }
  Modal.confirm({
    title: $t('common.message.confirmAction', {
      action: actionText,
      name: item.sysOrgName,
    }),
    content,
    okText: actionText,
    okButtonProps: { danger: action !== 'enable' },
    async onOk() {
      await (remove
        ? deleteSysOrgById(item.sysOrgId)
        : setSysOrgEnabled(item.sysOrgId, action === 'enable'));
      message.success(
        $t(remove ? 'common.message.deleted' : `common.message.${action}`),
      );
      await loadSysOrgTree();
    },
  });
}
function actionsFor(item: SysOrgRow) {
  const toggleAction = item.enabled ? 'disable' : 'enable';
  const current = item.sysOrgId === currentRights.value?.sysOrgId;
  const changeable =
    item.sysOrgCode !== ROOT_ORG_CODE && (isAdmin.value || !current);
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
      onClick: () => {
        editor.value = { parent: item };
      },
    },
    {
      key: 'edit',
      type: 'edit',
      text: $t('common.action.edit'),
      auth: `${permission}UpdateById`,
      ifShow: hasPermission(`${permission}GetById`),
      onClick: () => edit(item),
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
              @click="loadSysOrgTree"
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
                  node.row.sysOrgType === OrgType.COMPANY ? LayoutGrid : List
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
                  <Tag v-if="node.key === currentRights?.sysOrgId" color="blue">
                    {{ $t('common.status.current') }}
                  </Tag>
                </span>
              </span>
            </span>
          </template>
          <template #code="{ row: node }">
            <span class="font-mono text-xs" :title="node.row.sysOrgCode">{{
              node.row.sysOrgCode
            }}</span>
          </template>
          <template #type="{ row: node }">
            <JoeDictTag
              :dict-code="SysDictCode.SYS_ORG_TYPE"
              :code="node.row.sysOrgType"
            />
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
            <Button v-if="failed" type="link" @click="loadSysOrgTree">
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
    <SysOrgEditor
      v-if="editor"
      v-bind="editor"
      @closed="editor = undefined"
      @saved="loadSysOrgTree"
    />
  </Page>
</template>
