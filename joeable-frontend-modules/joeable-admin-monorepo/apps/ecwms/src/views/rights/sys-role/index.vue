<script setup lang="ts">
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { SysRoleRow } from '#/api/rights/sys-role/model';
import type { TreeNode } from '#/utils/tree-util';

import { computed, onMounted, ref, shallowRef, watch } from 'vue';

import { Page, VbenTableAction } from '@vben/common-ui';
import {
  ChevronsDown,
  LockKeyhole,
  Plus,
  RotateCw,
  UserRoundPen,
} from '@vben/icons';
import { usePreferences } from '@vben/preferences';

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
import { useSysRights } from '#/hooks/use-sys-rights';
import { $t } from '#/locales';
import { buildTreeNodes } from '#/utils/tree-util';
import SysRoleAuthDrawer from '#/views/rights/sys-role-auth/components/drawer.vue';

import SysRoleEditor from './components/editor.vue';

defineOptions({ name: 'SysRole' });
const { currentRights, isAdmin, hasPermission } = useSysRights();
const { isMobile } = usePreferences();
const rows = shallowRef<SysRoleRow[]>([]);
const editor = shallowRef<{
  parent?: SysRoleRow;
  detail?: SysRoleRow;
  readonly?: boolean;
}>();
const grants = shallowRef<SysRoleRow>();
const failed = ref(false);
const loading = ref(false);
const permission = 'Admin:Rights:SysRole:';

const [QueryForm, formApi] = useVbenForm({
  ...queryFormOptions,
  schema: [
    {
      component: 'Input',
      fieldName: 'keyword',
      label: $t('business.keyword'),
      componentProps: {
        allowClear: true,
        placeholder: $t('rights.roleSearch'),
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

const columns = computed<VxeTableGridOptions<TreeNode<SysRoleRow>>['columns']>(
  () => [
    {
      title: $t('rights.roleName'),
      field: 'title',
      treeNode: true,
      align: 'left',
      minWidth: 220,
      slots: { default: 'name' },
    },
    {
      title: $t('rights.roleCode'),
      field: 'row.sysRoleCode',
      align: 'left',
      minWidth: 170,
      slots: { default: 'code' },
    },
    { title: $t('resource.sort'), field: 'row.sortNo', width: 94 },
    {
      title: $t('resource.status'),
      field: 'row.enabled',
      width: 106,
      slots: { default: 'status' },
    },
    {
      title: $t('resource.operation'),
      field: 'operation',
      width: isMobile.value ? 82 : 235,
      fixed: 'right',
      slots: { default: 'actions' },
    },
  ],
);

const [Grid, gridApi] = useVbenVxeGrid<TreeNode<SysRoleRow>>({
  tableTitle: $t('rights.roles'),
  gridOptions: {
    height: 'auto',
    pagerConfig: { enabled: false },
    rowConfig: { keyField: 'key', isHover: true },
    treeConfig: { childrenField: 'children', expandAll: true },
    columns: columns.value,
  },
});
watch(columns, (value) => gridApi.setGridOptions({ columns: value }));
watch(loading, (value) => gridApi.setLoading(value));

let filters: { enabled?: number; keyword?: string } = {};
async function search(values: typeof filters) {
  filters = values;
  const keyword = values.keyword?.toLowerCase();
  const nodes = buildTreeNodes(rows.value, {
    getId: (row) => row.sysRoleId,
    getTitle: (row) => row.sysRoleName,
    matches: (row) =>
      (values.enabled === undefined ||
        Number(row.enabled) === values.enabled) &&
      (!keyword ||
        [row.sysRoleName, row.sysRoleCode].some((value) =>
          value.toLowerCase().includes(keyword),
        )),
  });
  await gridApi.grid.loadData(nodes);
  await gridApi.grid.setAllTreeExpand(true);
}

async function loadSysRoleTree() {
  failed.value = false;
  loading.value = true;
  try {
    rows.value = await getSysRoleTree();
    await search(filters);
  } catch {
    failed.value = true;
  } finally {
    loading.value = false;
  }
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
  const actionText = $t(`resource.${action}`);
  Modal.confirm({
    title: $t('rights.confirm', { action: actionText, name: item.sysRoleName }),
    content: remove ? undefined : $t('rights.independent'),
    okText: actionText,
    okType: remove ? 'danger' : 'primary',
    async onOk() {
      await (remove
        ? deleteSysRoleById(item.sysRoleId)
        : setSysRoleEnabled(item.sysRoleId, action === 'enable'));
      message.success($t(remove ? 'resource.deleted' : 'resource.saved'));
      await loadSysRoleTree();
    },
  });
}
function actionsFor(item: SysRoleRow) {
  const toggleAction = item.enabled ? 'disable' : 'enable';
  const current = item.sysRoleId === currentRights.value?.sysRoleId;
  const changeable =
    item.sysRoleCode !== 'ADMINISTRATOR' &&
    (isAdmin.value || item.parentId === currentRights.value?.sysRoleId);
  const actions = [
    {
      text: $t('resource.edit'),
      auth: `${permission}UpdateById`,
      ifShow: changeable && hasPermission(`${permission}GetById`),
      onClick: () => edit(item),
    },
    {
      text: $t('rights.auth'),
      auth: 'Admin:Rights:SysRoleAuth:Tree',
      ifShow: item.parentId === currentRights.value?.sysRoleId,
      onClick: () => {
        grants.value = item;
      },
    },
  ];
  const addChild = {
    text: $t('rights.addChild'),
    auth: `${permission}Create`,
    ifShow: isAdmin.value || current,
    onClick: () => {
      editor.value = { parent: item };
    },
  };
  const dropdownActions = [
    {
      text: $t('rights.detail'),
      auth: `${permission}GetById`,
      onClick: () => edit(item, true),
    },
    {
      text: $t(`resource.${toggleAction}`),
      auth: `${permission}Enabled`,
      ifShow: changeable,
      onClick: () => confirmChange(item, toggleAction),
    },
    {
      text: $t('resource.delete'),
      auth: `${permission}DeleteById`,
      danger: true,
      ifShow: changeable,
      onClick: () => confirmChange(item, 'delete'),
    },
  ];
  if (actions.every((a) => a.ifShow && hasPermission(a.auth)))
    dropdownActions.unshift(addChild);
  else actions.push(addChild);
  return isMobile.value
    ? { dropdownActions: [...actions, ...dropdownActions] }
    : { actions, dropdownActions };
}
</script>
<template>
  <Page auto-content-height>
    <div class="flex h-full min-h-0 flex-col gap-3">
      <section class="card-box @container p-3"><QueryForm /></section>
      <div class="min-h-0 flex-1">
        <Grid>
          <template #toolbar-tools>
            <div class="flex flex-wrap gap-2">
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
                {{ $t('rights.addRole') }}
              </Button>
              <Button
                :title="$t('resource.expand')"
                @click="gridApi.grid.setAllTreeExpand(true)"
              >
                <ChevronsDown v-if="isMobile" class="size-4" />
                <span v-else>{{ $t('resource.expand') }}</span>
              </Button>
              <Button
                :title="$t('resource.collapse')"
                @click="gridApi.grid.setAllTreeExpand(false)"
              >
                <ChevronsDown v-if="isMobile" class="size-4 rotate-180" />
                <span v-else>{{ $t('resource.collapse') }}</span>
              </Button>
            </div>
            <Button
              type="text"
              :loading="loading"
              :title="$t('resource.refresh')"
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
                  node.row.sysRoleCode === 'ADMINISTRATOR'
                    ? LockKeyhole
                    : UserRoundPen
                "
                class="size-4 text-primary shrink-0"
              />
              <span class="truncate" :title="node.title">{{ node.title }}</span>
              <Tag v-if="node.key === currentRights?.sysRoleId" color="blue">{{
                $t('business.current')
              }}</Tag>
              <Tag
                v-if="node.row.sysRoleCode === 'ADMINISTRATOR'"
                color="purple"
              >
                {{ $t('business.builtIn') }}
              </Tag>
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
                $t(node.row.enabled ? 'resource.enabled' : 'resource.disabled')
              }}
            </Tag>
          </template>
          <template #actions="{ row: node }">
            <VbenTableAction
              align="center"
              :has-permission="hasPermission"
              :more-text="$t('resource.more')"
              v-bind="actionsFor(node.row)"
            />
          </template>
          <template #empty>
            <Button v-if="failed" type="link" @click="loadSysRoleTree">
              {{ $t('business.retry') }}
            </Button>
            <span v-else>{{
              $t(rows.length ? 'business.noMatches' : 'rights.noItems')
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
