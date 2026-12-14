<script setup lang="ts">
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { SysOrgRow } from '#/api/rights/sys-org/model';
import type { TreeNode } from '#/utils/tree-util';

import { computed, onMounted, ref, shallowRef, watch } from 'vue';

import { Page, VbenTableAction } from '@vben/common-ui';
import { ChevronsDown, LayoutGrid, List, Plus, RotateCw } from '@vben/icons';
import { usePreferences } from '@vben/preferences';

import { JoeDictTag } from '@joeable/ui';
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
import { useSysRights } from '#/hooks/use-sys-rights';
import { $t } from '#/locales';
import { buildTreeNodes } from '#/utils/tree-util';

import SysOrgEditor from './components/editor.vue';

defineOptions({ name: 'SysOrg' });
const { currentRights, isAdmin, hasPermission } = useSysRights();
const { isMobile } = usePreferences();
const rows = shallowRef<SysOrgRow[]>([]);
const editor = shallowRef<{
  parent?: SysOrgRow;
  detail?: SysOrgRow;
  readonly?: boolean;
}>();

const failed = ref(false);
const loading = ref(false);
const permission = 'Admin:Rights:SysOrg:';

const [QueryForm, formApi] = useVbenForm({
  ...queryFormOptions,
  schema: [
    {
      component: 'Input',
      fieldName: 'keyword',
      label: $t('business.keyword'),
      componentProps: {
        allowClear: true,
        placeholder: $t('rights.orgSearch'),
      },
    },
    {
      component: 'JoeDictSelect',
      fieldName: 'sysOrgType',
      label: $t('rights.orgType'),
      componentProps: {
        dictCode: SysDictCode.SYS_ORG_TYPE,
        allowClear: true,
        placeholder: $t('rights.typeFilter'),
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

const columns = computed<VxeTableGridOptions<TreeNode<SysOrgRow>>['columns']>(
  () => [
    {
      title: $t('rights.orgName'),
      field: 'title',
      treeNode: true,
      align: 'left',
      minWidth: 220,
      slots: { default: 'name' },
    },
    {
      title: $t('rights.orgCode'),
      field: 'row.sysOrgCode',
      align: 'left',
      minWidth: 170,
      slots: { default: 'code' },
    },
    {
      title: $t('rights.orgType'),
      field: 'row.sysOrgType',
      width: 115,
      slots: { default: 'type' },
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

const [Grid, gridApi] = useVbenVxeGrid<TreeNode<SysOrgRow>>({
  tableTitle: $t('rights.orgs'),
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

let filters: {
  enabled?: number;
  keyword?: string;
  sysOrgType?: SysOrgRow['sysOrgType'];
} = {};
async function search(values: typeof filters) {
  filters = values;
  const keyword = values.keyword?.toLowerCase();
  const nodes = buildTreeNodes(rows.value, {
    getId: (row) => row.sysOrgId,
    getTitle: (row) => row.sysOrgName,
    matches: (row) =>
      (values.enabled === undefined ||
        Number(row.enabled) === values.enabled) &&
      (!values.sysOrgType || row.sysOrgType === values.sysOrgType) &&
      (!keyword ||
        [row.sysOrgName, row.sysOrgCode].some((value) =>
          value.toLowerCase().includes(keyword),
        )),
  });
  await gridApi.grid.loadData(nodes);
  await gridApi.grid.setAllTreeExpand(true);
}

async function loadSysOrgTree() {
  failed.value = false;
  loading.value = true;
  try {
    rows.value = await getSysOrgTree();
    await search(filters);
  } catch {
    failed.value = true;
  } finally {
    loading.value = false;
  }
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
  const actionText = $t(`resource.${action}`);
  const disablingCurrent =
    action === 'disable' && item.sysOrgId === currentRights.value?.sysOrgId;
  Modal.confirm({
    title: $t('rights.confirm', { action: actionText, name: item.sysOrgName }),
    content: remove
      ? undefined
      : $t(
          disablingCurrent ? 'rights.currentOrgWarning' : 'rights.independent',
        ),
    okText: actionText,
    okType: remove ? 'danger' : 'primary',
    async onOk() {
      await (remove
        ? deleteSysOrgById(item.sysOrgId)
        : setSysOrgEnabled(item.sysOrgId, action === 'enable'));
      message.success($t(remove ? 'resource.deleted' : 'resource.saved'));
      await loadSysOrgTree();
    },
  });
}
function actionsFor(item: SysOrgRow) {
  const toggleAction = item.enabled ? 'disable' : 'enable';
  const current = item.sysOrgId === currentRights.value?.sysOrgId;
  const changeable = isAdmin.value || !current;
  const actions = [
    {
      text: $t('rights.addChild'),
      auth: `${permission}Create`,
      onClick: () => {
        editor.value = { parent: item };
      },
    },
    {
      text: $t('resource.edit'),
      auth: `${permission}UpdateById`,
      ifShow: hasPermission(`${permission}GetById`),
      onClick: () => edit(item),
    },
  ];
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
                v-if="isAdmin && hasPermission(`${permission}Create`)"
                type="primary"
                @click="editor = {}"
              >
                <template #icon><Plus class="size-4" /></template>
                {{ $t('rights.addCompany') }}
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
              <span class="truncate" :title="node.title">{{ node.title }}</span>
              <Tag v-if="node.key === currentRights?.sysOrgId" color="blue">{{
                $t('business.current')
              }}</Tag>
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
            <Button v-if="failed" type="link" @click="loadSysOrgTree">
              {{ $t('business.retry') }}
            </Button>
            <span v-else>{{
              $t(rows.length ? 'business.noMatches' : 'rights.noItems')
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
