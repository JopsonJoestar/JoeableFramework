<script setup lang="ts">
import type { SysResTreeFilter, SysResTreeRow } from './utils/tree-util';

import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type {
  SysResDetail,
  SysResNode,
  SysResTree,
} from '#/api/rights/sys-res/model';

import { computed, onMounted, ref, shallowRef, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import { Page, VbenTableAction } from '@vben/common-ui';
import {
  ArrowUpToLine,
  BookOpenText,
  ChevronsDown,
  Copy,
  LayoutGrid,
  PanelLeft,
  Plus,
  RotateCw,
  SquareCheckBig,
} from '@vben/icons';
import { usePreferences } from '@vben/preferences';

import { JoeDictTag } from '@joeable/ui';
import { useClipboard } from '@vueuse/core';
import { Button, message, Modal, Segmented, Tag } from 'antdv-next';

import {
  getEnabledFilterSchema,
  queryFormOptions,
  useVbenForm,
} from '#/adapter/form';
import { useVbenVxeGrid } from '#/adapter/vxe-table';
import { SysDictCode } from '#/api/basedata/sys-dict/model';
import {
  deleteSysResById,
  getSysResById,
  getSysResTree,
  setSysResEnabled,
} from '#/api/rights/sys-res';
import { ResourceType } from '#/api/rights/sys-res/model';
import { useSysResTrees } from '#/hooks/use-sys-res-trees';
import { $t } from '#/locales';
import { useAuthStore } from '#/store';

import SysResEditor from './components/editor.vue';
import SysResImportModal from './components/import-modal.vue';
import { filterSysResTree } from './utils/tree-util';

defineOptions({ name: 'SysRes' });
const importing = ref(false);

const auth = useAuthStore();
const { isMobile } = usePreferences();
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
const editor = shallowRef<{ detail?: SysResDetail; parent?: SysResNode }>();
const loading = ref(false);
const failed = ref(false);
const { copy } = useClipboard({ legacy: true });
const icons = {
  [ResourceType.FOLDER]: BookOpenText,
  [ResourceType.MENU]: PanelLeft,
  [ResourceType.BUTTON]: SquareCheckBig,
};
async function copyPermission(code: string) {
  try {
    await copy(code);
    message.success($t('business.copied'));
  } catch {
    message.error($t('business.copyFailed'));
  }
}
const filters = shallowRef<SysResTreeFilter>({ keyword: '' });
const filtered = computed(
  () =>
    !!filters.value.keyword ||
    !!filters.value.type ||
    filters.value.enabled !== undefined,
);

const [QueryForm, form] = useVbenForm({
  ...queryFormOptions,
  schema: [
    {
      component: 'Input',
      fieldName: 'keyword',
      label: $t('business.keyword'),
      componentProps: { allowClear: true, placeholder: $t('resource.keyword') },
    },
    {
      component: 'JoeDictSelect',
      fieldName: 'type',
      label: $t('resource.type'),
      componentProps: {
        dictCode: SysDictCode.SYS_RES_TYPE,
        allowClear: true,
        placeholder: $t('resource.allTypes'),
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
    return renderTree();
  },
  handleReset: reset,
});

const columns = computed<VxeTableGridOptions<SysResTreeRow>['columns']>(() => [
  {
    title: $t('resource.name'),
    field: 'sysResName',
    treeNode: true,
    slots: { default: 'name' },
    align: 'left',
    minWidth: isMobile.value ? 168 : 220,
    fixed: isMobile.value ? undefined : 'left',
  },
  {
    title: $t('resource.type'),
    field: 'sysResType',
    width: 105,
    slots: { default: 'type' },
  },
  { title: $t('resource.sort'), field: 'sortNo', width: 90 },
  {
    title: $t('business.routePermission'),
    field: 'routeName',
    minWidth: 245,
    align: 'left',
    slots: { default: 'technical' },
  },
  {
    title: $t('resource.status'),
    field: 'enabled',
    width: 132,
    slots: { default: 'status' },
  },
  {
    title: $t('resource.operation'),
    field: 'operation',
    width: isMobile.value ? 76 : 212,
    fixed: 'right',
    slots: { default: 'actions' },
  },
]);

const [Grid, gridApi] = useVbenVxeGrid<SysResTreeRow>({
  tableTitle: $t('resource.title'),
  gridOptions: {
    height: 'auto',
    cellConfig: { height: 52 },
    pagerConfig: { enabled: false },
    rowConfig: { keyField: 'sysResId', isHover: true },
    treeConfig: { childrenField: 'children', expandAll: true, reserve: true },
    columns: columns.value,
  },
});
watch(columns, (value) => gridApi.setGridOptions({ columns: value }));
watch(loading, (value) => gridApi.setLoading(value));

async function renderTree(expand = false) {
  const rows = filterSysResTree(tree.value?.children ?? [], filters.value);
  await gridApi.grid.loadData(rows);
  if (expand || filtered.value) await gridApi.grid.setAllTreeExpand(true);
}

async function loadSysResTree() {
  loading.value = true;
  failed.value = false;
  let selected = treeCode.value;
  try {
    if (!selected) {
      await loadTreeOptions();
      selected = treeCode.value;
      if (!selected) {
        failed.value = true;
        return;
      }
    }
    const result = await getSysResTree(selected);
    if (treeCode.value !== selected) return;
    const firstLoad = !tree.value;
    tree.value = result;
    await renderTree(firstLoad);
  } catch {
    if (treeCode.value !== selected) return;
    failed.value = true;
    tree.value = undefined;
    await gridApi.grid.loadData([]);
  } finally {
    if (treeCode.value === selected) loading.value = false;
  }
}

async function reset(): Promise<void> {
  await form.reset();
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

async function edit(row: SysResTreeRow) {
  loading.value = true;
  try {
    editor.value = { detail: await getSysResById(row.sysResId) };
  } catch {
    // 详情读取失败时不打开空白表单。
  } finally {
    loading.value = false;
  }
}

async function refreshAfterSave(deleted = false) {
  message.success($t(deleted ? 'resource.deleted' : 'resource.saved'));
  await refreshResources();
}

async function refreshResources() {
  const revision = auth.permissionRevision;
  await auth.initialize();
  // 权限码变化会重新挂载布局，新页面在挂载时读取当前树。
  if (revision === auth.permissionRevision && route.name === 'SysRes') {
    await loadSysResTree();
  }
}

function confirmChange(
  row: SysResTreeRow,
  action: 'delete' | 'disable' | 'enable',
) {
  const remove = action === 'delete';
  Modal.confirm({
    title: $t(`resource.${action}`),
    content: $t(`resource.${action}Ask`, { name: row.sysResName }),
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
      await refreshAfterSave(remove);
    },
  });
}

function rowActions(row: SysResTreeRow) {
  const actions = [
    {
      text: $t('rights.addChild'),
      ifShow: row.sysResType !== ResourceType.BUTTON,
      onClick: () => {
        editor.value = { parent: row };
      },
    },
    { text: $t('resource.edit'), onClick: () => edit(row) },
  ];
  const toggleAction = row.enabled ? 'disable' : 'enable';
  const dropdownActions = [
    {
      text: $t(`resource.${toggleAction}`),
      onClick: () => confirmChange(row, toggleAction),
    },
    {
      text: $t('resource.delete'),
      danger: true,
      onClick: () => confirmChange(row, 'delete'),
    },
  ];
  return isMobile.value
    ? { dropdownActions: [...actions, ...dropdownActions] }
    : { actions, dropdownActions, moreText: $t('resource.more') };
}

onMounted(loadSysResTree);
</script>

<template>
  <Page auto-content-height>
    <div class="flex h-full min-h-0 flex-col gap-3">
      <section class="card-box @container p-3"><QueryForm /></section>
      <div class="min-h-0 flex-1">
        <Grid>
          <template #toolbar-actions>
            <Segmented
              v-if="treeCode"
              class="ms-2"
              :value="treeCode"
              :options="treeOptions"
              :disabled="loading"
              @change="switchTree"
            />
          </template>
          <template #toolbar-tools>
            <div class="flex flex-wrap items-center gap-2">
              <Button
                type="primary"
                :title="$t('business.addResource')"
                :disabled="!tree || loading"
                @click="editor = {}"
              >
                <template #icon><Plus class="size-4" /></template>
                <span class="hidden md:inline">{{
                  $t('business.addResource')
                }}</span>
              </Button>
              <Button
                :title="$t('rights.importJson')"
                :disabled="loading || !tree"
                @click="importing = true"
              >
                <template #icon><ArrowUpToLine class="size-4" /></template>
                <span class="hidden md:inline">{{
                  $t('rights.importJson')
                }}</span>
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
                <span v-else>{{ $t('resource.collapse') }} </span>
              </Button>
            </div>
            <Button
              type="text"
              :title="$t('resource.refresh')"
              :loading="loading"
              @click="loadSysResTree"
            >
              <template #icon>
                <RotateCw class="size-4" />
              </template>
            </Button>
          </template>
          <template #name="{ row }">
            <span
              class="inline-flex max-w-full items-center gap-2 align-middle"
            >
              <component
                :is="icons[row.sysResType]"
                :class="
                  row.sysResType === ResourceType.BUTTON
                    ? 'text-muted-foreground'
                    : 'text-primary'
                "
                class="size-4 shrink-0"
              />
              <span
                class="truncate"
                :class="{
                  'font-medium': row.sysResType !== ResourceType.BUTTON,
                }"
                :title="row.sysResName"
              >
                {{ row.sysResName }}
              </span>
            </span>
          </template>
          <template #technical="{ row }">
            <div
              v-if="row.routeName"
              class="truncate font-mono text-xs"
              :title="row.routeName"
            >
              {{ row.routeName }}
            </div>
            <div
              v-if="row.permission"
              class="flex items-center gap-2 text-muted-foreground"
            >
              <span class="truncate font-mono text-xs" :title="row.permission">
                {{ row.permission }}
              </span>
              <button
                class="hover:text-primary inline-flex shrink-0 p-1"
                type="button"
                :title="$t('business.copy')"
                :aria-label="$t('business.copy')"
                @click.stop="copyPermission(row.permission)"
              >
                <Copy class="size-4" />
              </button>
            </div>
            <span
              v-if="!row.routeName && !row.permission"
              class="text-muted-foreground"
            >
              —
            </span>
          </template>
          <template #type="{ row }">
            <JoeDictTag
              :dict-code="SysDictCode.SYS_RES_TYPE"
              :code="row.sysResType"
            />
          </template>
          <template #status="{ row }">
            <Tag v-if="!row.enabled">{{ $t('resource.disabled') }}</Tag>
            <Tag
              v-else-if="row.blocked"
              color="orange"
              :title="$t('resource.unavailable')"
            >
              {{ $t('resource.blocked') }}
            </Tag>
            <Tag v-else color="green">{{ $t('resource.enabled') }}</Tag>
          </template>
          <template #actions="{ row }">
            <VbenTableAction align="center" v-bind="rowActions(row)" />
          </template>
          <template #empty>
            <div v-if="!loading" class="flex flex-col items-center gap-3 py-8">
              <LayoutGrid class="text-muted-foreground size-8" />
              <span>{{
                $t(
                  failed
                    ? 'resource.failed'
                    : filtered
                      ? 'resource.noMatches'
                      : 'resource.empty',
                )
              }}</span>
              <Button v-if="failed" @click="loadSysResTree">
                {{ $t('resource.retry') }}
              </Button>
            </div>
          </template>
        </Grid>
      </div>
      <SysResImportModal
        v-if="importing && activeTree"
        :tree-code="activeTree.value"
        :tree-label="activeTree.label"
        @closed="importing = false"
        @saved="refreshResources()"
      />
      <SysResEditor
        v-if="editor && tree && activeTree"
        v-bind="editor"
        :tree="tree"
        :tree-code="activeTree.value"
        :website="activeTree.website"
        @closed="editor = undefined"
        @saved="refreshAfterSave()"
      />
    </div>
  </Page>
</template>
