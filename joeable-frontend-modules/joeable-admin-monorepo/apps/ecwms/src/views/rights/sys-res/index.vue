<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import type { SysResTreeFilter, SysResTreeRow } from './utils/tree-util';

import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type {
  SysResDetail,
  SysResNode,
  SysResTree,
} from '#/api/rights/sys-res/model';

import {
  computed,
  onMounted,
  onScopeDispose,
  ref,
  shallowRef,
  useTemplateRef,
  watch,
} from 'vue';
import { useRoute, useRouter } from 'vue-router';

import { Page } from '@vben/common-ui';
import {
  ArrowUpToLine,
  ChevronsDown,
  CircleAlert,
  Copy,
  IconifyIcon,
  LayoutGrid,
  Plus,
  RotateCw,
} from '@vben/icons';
import { usePreferences } from '@vben/preferences';
import { useAccessStore } from '@vben/stores';

import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { useClipboard } from '@vueuse/core';
import { Button, message, Modal, Segmented, Select, Tag } from 'antdv-next';

import { getEnabledFilterSchema } from '#/adapter/form';
import { useVbenVxeGrid } from '#/adapter/vxe-table';
import { SysDictCode } from '#/api/basedata/sys-dict/model';
import {
  deleteSysResById,
  getSysResById,
  getSysResTree,
  setSysResEnabled,
} from '#/api/rights/sys-res';
import { ResourceType } from '#/api/rights/sys-res/model';
import { useQueryLayout } from '#/hooks/use-query-layout';
import { useSysResTrees } from '#/hooks/use-sys-res-trees';
import { useTableActions } from '#/hooks/use-table-actions';
import { $t } from '#/locales';
import { businessViews } from '#/router/access';
import { useAuthStore } from '#/store';
import { formatDateTime } from '#/utils/date-util';
import { loadTreeRows } from '#/utils/tree-util';

import SysResEditor from './components/editor.vue';
import SysResImportModal from './components/import-modal.vue';
import { filterSysResTree } from './utils/tree-util';

defineOptions({ name: 'SysRes' });
const importing = ref(false);

const auth = useAuthStore();
const access = useAccessStore();
const { isMobile } = usePreferences();
const actionContainer = useTemplateRef<HTMLElement>('actionContainer');
const { actionWidth, maxVisible } = useTableActions(
  actionContainer,
  'resource',
);
const route = useRoute();
const router = useRouter();
const { treeOptions, defaultTreeOption, loadTreeOptions } = useSysResTrees();
const activeTree = computed(
  () =>
    treeOptions.value.find((option) => option.value === route.query.treeCode) ??
    defaultTreeOption.value,
);
const treeCode = computed(() => activeTree.value?.value);
const tree = shallowRef<SysResTree>();
const editor = shallowRef<{
  detail?: SysResDetail;
  parent?: SysResNode;
  readonly?: boolean;
}>();
const loading = ref(false);
const failed = ref<'context' | 'tree'>();
let loadSequence = 0;
onScopeDispose(() => {
  loadSequence++;
});
const { copy } = useClipboard({ legacy: true });
async function copyValue(code: string) {
  try {
    await copy(code);
    message.success($t('common.message.copied'));
  } catch {
    message.error($t('common.message.copyFailed'));
  }
}
const filters = shallowRef<SysResTreeFilter>({ keyword: '' });
const filtered = computed(
  () =>
    !!filters.value.keyword ||
    !!filters.value.type ||
    filters.value.enabled !== undefined,
);

const technicalFields = [
  'routeName',
  'routePath',
  'component',
  'permission',
] as const;
const columns = computed<VxeTableGridOptions<SysResTreeRow>['columns']>(() => [
  {
    title: $t('admin.sysRes.name'),
    field: 'sysResName',
    treeNode: true,
    slots: { default: 'name' },
    align: 'left',
    minWidth: isMobile.value ? 126 : 210,
    fixed: isMobile.value ? undefined : 'left',
  },
  {
    title: isMobile.value
      ? $t('admin.sysRes.shortType')
      : $t('admin.sysRes.type'),
    field: 'sysResType',
    width: isMobile.value ? 56 : 98,
    slots: { default: 'type' },
  },
  {
    title: $t('common.field.sort'),
    field: 'sortNo',
    width: 72,
    align: 'right',
    headerAlign: 'center',
    visible: !isMobile.value,
  },
  {
    title: $t('common.field.status'),
    field: 'enabled',
    width: isMobile.value ? 78 : 124,
    slots: { default: 'status' },
  },
  ...technicalFields.map((field) => ({
    field,
    title: $t(`admin.sysRes.${field}`),
    minWidth: {
      routeName: 160,
      routePath: 196,
      component: 228,
      permission: 268,
    }[field],
    visible: !isMobile.value,
    align: 'left' as const,
    slots: { default: field },
  })),
  {
    title: $t('admin.sysRes.display'),
    field: 'routeMeta',
    visible: !isMobile.value,
    width: 180,
    slots: { default: 'display' },
  },
  {
    title: $t('common.field.updateTime'),
    field: 'updateTime',
    width: 188,
    visible: !isMobile.value,
    formatter: ({ row }) => formatDateTime(row.updateTime),
  },
  {
    title: $t('common.field.operation'),
    field: 'operation',
    width: actionWidth.value,
    fixed: 'right',
    slots: { default: 'actions' },
  },
]);

const [Grid, gridApi] = useVbenVxeGrid<SysResTreeRow>({
  formOptions: {
    schema: [
      {
        component: 'Input',
        fieldName: 'keyword',
        label: $t('common.field.keyword'),
        componentProps: {
          allowClear: true,
          placeholder: $t('admin.sysRes.keyword'),
        },
      },
      {
        component: 'JoeDictSelect',
        fieldName: 'type',
        label: $t('admin.sysRes.type'),
        componentProps: {
          dictCode: SysDictCode.SYS_RES_TYPE,
          allowClear: true,
          placeholder: $t('admin.sysRes.allTypes'),
        },
      },
      getEnabledFilterSchema(),
    ],
    handleSubmit(values) {
      filters.value = {
        keyword: values.keyword || '',
        type: values.type,
        enabled:
          typeof values.enabled === 'number' ? values.enabled === 1 : undefined,
      };
      return renderTree(true);
    },

    handleReset: reset,
  },
  gridOptions: {
    height: 'auto',
    cellConfig: { height: 44 },
    columnConfig: { resizable: true },
    toolbarConfig: { custom: !isMobile.value },
    customConfig: {
      checkMethod: ({ column }: { column: { field: string } }) =>
        !['operation', 'sysResName'].includes(column.field),
    },
    pagerConfig: { enabled: false },
    rowConfig: { keyField: 'sysResId', isHover: true },
    treeConfig: { childrenField: 'children', indent: 14 },
    columns: columns.value,
  },
});
const hiddenCount = useQueryLayout(
  actionContainer,
  () => gridApi.formApi,
  filters,
);
watch(columns, (value) =>
  gridApi.setGridOptions({
    columns: value,
    toolbarConfig: { custom: !isMobile.value },
  }),
);
watch(loading, (value) => gridApi.setLoading(value));

async function renderTree(expand = false) {
  const grid = gridApi.grid;
  const expanded = expand
    ? undefined
    : grid.getTreeExpandRecords().map((row) => row.sysResId);
  const rows = filterSysResTree(tree.value?.children ?? [], filters.value);
  await loadTreeRows(grid, rows, expanded);
}

async function loadSysResTree(refreshContext = failed.value === 'context') {
  const id = ++loadSequence;
  const revision = auth.permissionRevision;
  const token = access.accessToken;
  const path = route.fullPath;
  // 权限变化时布局会重新挂载，由新页面读取资源。
  const active = () =>
    id === loadSequence &&
    route.name === 'SysRes' &&
    path === route.fullPath &&
    token === access.accessToken &&
    revision === auth.permissionRevision;
  loading.value = true;
  let stage: 'context' | 'tree' = refreshContext ? 'context' : 'tree';
  try {
    if (refreshContext) {
      const ready = await auth.initialize();
      if (!active()) return;
      if (!ready) {
        await showLoadFailure('context');
        return;
      }
    }
    stage = 'tree';
    failed.value = undefined;
    if (!treeCode.value) {
      await loadTreeOptions();
      if (!active()) return;
    }
    const selected = treeCode.value;
    if (!selected) {
      await showLoadFailure('tree');
      return;
    }
    const result = await getSysResTree(selected);
    if (!active() || treeCode.value !== selected) return;
    const firstLoad = !tree.value;
    tree.value = result;
    await renderTree(firstLoad);
  } catch {
    if (active()) await showLoadFailure(stage);
  } finally {
    if (id === loadSequence) loading.value = false;
  }
}

async function showLoadFailure(stage: 'context' | 'tree') {
  failed.value = stage;
  tree.value = undefined;
  await gridApi.grid.loadData([]);
}

async function reset(): Promise<void> {
  await gridApi.formApi.reset();
  filters.value = { keyword: '' };
  await renderTree(true);
}

function switchTree(value: number | string) {
  const option = treeOptions.value.find((item) => item.value === value);
  if (!option || option === activeTree.value) return;
  return router.replace({
    query: {
      ...route.query,
      treeCode: option.website ? undefined : option.value,
    },
  });
}

watch(
  () => route.query.treeCode,
  async () => {
    if (route.name !== 'SysRes') return;
    tree.value = undefined;
    editor.value = undefined;
    importing.value = false;
    await reset();
    await loadSysResTree();
  },
);

async function openResource(row: SysResTreeRow, readonly = false) {
  const selected = treeCode.value;
  loading.value = true;
  try {
    const detail = await getSysResById(row.sysResId);
    if (treeCode.value !== selected) return;
    editor.value = {
      detail,
      readonly,
      parent: gridApi.grid.getRowById(detail.parentId) ?? undefined,
    };
  } catch {
    // 详情读取失败时不打开空白表单。
  } finally {
    if (treeCode.value === selected) loading.value = false;
  }
}

async function refreshAfterSave(action?: 'delete' | 'disable' | 'enable') {
  const key = action === 'delete' ? 'deleted' : (action ?? 'saved');
  message.success($t(`common.message.${key}`));
  await loadSysResTree(true);
}

function confirmChange(
  row: SysResTreeRow,
  action: 'delete' | 'disable' | 'enable',
) {
  const remove = action === 'delete';
  const question = $t(`admin.sysRes.${action}Ask`, { name: row.sysResName });
  Modal.confirm({
    title: remove ? $t('common.action.delete') : question,
    content: remove ? question : $t(`admin.sysRes.${action}Hint`),
    okText: remove
      ? $t('common.action.delete')
      : $t(`admin.sysRes.${action}Confirm`),
    okButtonProps: { danger: action !== 'enable' },
    async onOk() {
      try {
        await (remove
          ? deleteSysResById(row.sysResId)
          : setSysResEnabled(row.sysResId, action === 'enable'));
      } catch {
        // 请求客户端已提示失败原因，保留原有树和登录上下文。
        return;
      }
      await refreshAfterSave(action);
    },
  });
}

function rowActions(row: SysResTreeRow) {
  const button = row.sysResType === ResourceType.BUTTON;
  const toggleAction = row.enabled ? 'disable' : 'enable';
  const addChild: JoeTableActionItem = {
    key: 'addChild',
    type: 'addChild',
    ifShow: !button,
    text: $t('common.action.addChild'),
    onClick: () => {
      editor.value = { parent: row };
    },
  };
  const edit: JoeTableActionItem = {
    key: 'edit',
    type: 'edit',
    text: $t('common.action.edit'),
    onClick: () => openResource(row),
  };
  const actions: JoeTableActionItem[] = [
    {
      key: 'view',
      type: 'view',
      text: $t('common.action.detail'),
      onClick: () => openResource(row, true),
    },
    ...(maxVisible.value === 2 ? [edit, addChild] : [addChild, edit]),
    {
      key: 'delete',
      type: 'delete',
      text: $t('common.action.delete'),
      disabled: row.hasChildren,
      tooltip: row.hasChildren ? $t('admin.sysRes.hasChildren') : undefined,
      onClick: () => confirmChange(row, 'delete'),
    },
  ];
  const dropdownActions: JoeTableActionItem[] = [
    {
      key: toggleAction,
      type: toggleAction,
      text: $t(`common.action.${toggleAction}`),
      onClick: () => confirmChange(row, toggleAction),
    },
  ];
  return { actions, dropdownActions };
}

onMounted(loadSysResTree);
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
        <template #toolbar-actions>
          <Select
            v-if="isMobile"
            class="w-36"
            :value="treeCode"
            :options="treeOptions"
            :disabled="loading || failed === 'context'"
            @change="switchTree"
          />
          <Segmented
            v-else-if="treeCode"
            :value="treeCode"
            :options="treeOptions"
            :disabled="loading || failed === 'context'"
            @change="switchTree"
          />
        </template>
        <template #toolbar-tools>
          <div class="flex items-center gap-1 md:gap-2">
            <Button
              type="primary"
              :title="$t('admin.sysRes.addResource')"
              :aria-label="$t('admin.sysRes.addResource')"
              :disabled="!tree || loading"
              @click="editor = {}"
            >
              <template #icon><Plus class="size-4" /></template>
              <span class="hidden md:inline">{{
                $t('admin.sysRes.addResource')
              }}</span>
            </Button>
            <Button
              :title="$t('admin.sysRes.importJson')"
              :aria-label="$t('admin.sysRes.importJson')"
              :disabled="loading || !tree"
              @click="importing = true"
            >
              <template #icon><ArrowUpToLine class="size-4" /></template>
              <span class="hidden md:inline">{{
                $t('admin.sysRes.importJson')
              }}</span>
            </Button>
            <Button
              v-for="action in ['expand', 'collapse']"
              :key="action"
              type="text"
              :title="$t(`common.action.${action}`)"
              :aria-label="$t(`common.action.${action}`)"
              @click="gridApi.grid.setAllTreeExpand(action === 'expand')"
            >
              <template #icon>
                <ChevronsDown
                  class="size-4"
                  :class="{ 'rotate-180': action === 'collapse' }"
                />
              </template>
              <span class="hidden lg:inline">{{
                $t(`common.action.${action}`)
              }}</span>
            </Button>
            <Button
              type="text"
              :title="$t('common.action.refresh')"
              :aria-label="$t('common.action.refresh')"
              :loading="loading"
              @click="loadSysResTree()"
            >
              <template #icon><RotateCw class="size-4" /></template>
            </Button>
          </div>
        </template>
        <template #name="{ row }">
          <button
            type="button"
            class="inline-flex max-w-full items-center gap-2 align-middle hover:text-primary hover:underline"
            :title="row.sysResName"
            @click.stop="openResource(row, true)"
          >
            <IconifyIcon
              v-if="row.icon"
              :icon="row.icon"
              class="size-4 shrink-0 text-primary"
            />
            <span
              class="truncate"
              :class="{ 'font-medium': row.sysResType !== ResourceType.BUTTON }"
            >
              {{ row.sysResName }}
            </span>
          </button>
        </template>
        <template
          v-for="field in technicalFields"
          :key="field"
          #[field]="{ row, column }"
        >
          <div v-if="row[field]" class="group relative flex items-center gap-1">
            <span
              v-if="
                field === 'component' &&
                row.component &&
                activeTree?.website &&
                !businessViews.includes(row.component)
              "
              class="shrink-0 text-orange-500"
              :title="$t('admin.sysRes.componentHint')"
              :aria-label="$t('admin.sysRes.componentHint')"
            >
              <CircleAlert class="size-4" />
            </span>
            <span
              class="truncate font-mono text-xs"
              :title="row[field] || undefined"
            >
              {{ row[field] }}
            </span>
            <button
              type="button"
              class="absolute end-0 inline-flex rounded bg-card p-1 text-muted-foreground opacity-0 group-hover:opacity-100 hover:text-primary focus-visible:opacity-100"
              :title="$t('common.action.copy', { field: column.title })"
              :aria-label="$t('common.action.copy', { field: column.title })"
              @click.stop="copyValue(row[field]!)"
            >
              <Copy class="size-3.5" />
            </button>
          </div>
        </template>
        <template #display="{ row }">
          <div
            v-if="row.routeMeta?.hideInMenu || row.routeMeta?.keepAlive"
            class="inline-flex items-center gap-1"
          >
            <Tag v-if="row.routeMeta.hideInMenu">
              {{ $t('admin.sysRes.hidden') }}
            </Tag>
            <Tag v-if="row.routeMeta.keepAlive" color="blue">
              {{ $t('admin.sysRes.cached') }}
            </Tag>
          </div>
        </template>
        <template #type="{ row }">
          <JoeDictTag
            :dict-code="SysDictCode.SYS_RES_TYPE"
            :code="row.sysResType"
          />
        </template>
        <template #status="{ row }">
          <Tag v-if="!row.enabled">{{ $t('common.status.disabled') }}</Tag>
          <Tag
            v-else-if="row.blocked"
            color="orange"
            :title="$t('admin.sysRes.unavailable')"
          >
            {{ $t('common.status.blocked') }}
          </Tag>
          <Tag v-else color="green">{{ $t('common.status.enabled') }}</Tag>
        </template>
        <template #actions="{ row }">
          <JoeTableAction
            align="center"
            v-bind="rowActions(row)"
            :max-visible="maxVisible"
            :more-text="$t('common.action.more')"
          />
        </template>
        <template #empty>
          <div v-if="!loading" class="flex flex-col items-center gap-3 py-8">
            <LayoutGrid class="text-muted-foreground size-8" />
            <span>{{
              $t(
                failed === 'context'
                  ? 'admin.sysRes.contextFailed'
                  : failed
                    ? 'admin.sysRes.failed'
                    : filtered
                      ? 'admin.sysRes.noMatches'
                      : 'admin.sysRes.empty',
              )
            }}</span>
            <Button v-if="failed" @click="loadSysResTree()">
              {{ $t('common.action.retry') }}
            </Button>
          </div>
        </template>
      </Grid>
      <SysResImportModal
        v-if="importing && activeTree"
        :tree-code="activeTree.value"
        :tree-label="activeTree.label"
        @closed="importing = false"
        @saved="loadSysResTree(true)"
      />
      <SysResEditor
        v-if="editor && tree && activeTree"
        v-bind="editor"
        :tree="tree"
        :tree-label="activeTree.label"
        :tree-code="activeTree.value"
        :website="activeTree.website"
        @closed="editor = undefined"
        @saved="refreshAfterSave()"
      />
    </div>
  </Page>
</template>
