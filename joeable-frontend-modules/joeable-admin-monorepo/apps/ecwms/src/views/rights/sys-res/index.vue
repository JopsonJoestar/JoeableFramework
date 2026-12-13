<script setup lang="ts">
import type { ResourceFilter, ResourceRow } from './tree';

import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type {
  SysResDetail,
  SysResNode,
  SysResTree,
} from '#/api/rights/sys-res/model';

import { computed, onMounted, reactive, ref, shallowRef, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import { Page, VbenTableAction } from '@vben/common-ui';
import { IconifyIcon } from '@vben/icons';
import { usePreferences } from '@vben/preferences';

import {
  Button,
  Input,
  message,
  Modal,
  Segmented,
  Select,
  Tag,
} from 'antdv-next';

import { useVbenVxeGrid } from '#/adapter/vxe-table';
import {
  deleteResource,
  getResource,
  getResourceTree,
  setResourceEnabled,
} from '#/api/rights/sys-res';
import { ResourceType } from '#/api/rights/sys-res/model';
import { $t } from '#/locales';
import { useAuthStore } from '#/store';

import { loadResourceTrees } from '../resource-trees';
import Editor from './editor.vue';
import ImportDialog from './import-dialog.vue';
import { filterTree } from './tree';

defineOptions({ name: 'SysRes' });
const importing = ref(false);

const auth = useAuthStore();
const { isMobile } = usePreferences();
const route = useRoute();
const router = useRouter();
const treeOptions = shallowRef<Awaited<ReturnType<typeof loadResourceTrees>>>(
  [],
);
const activeTree = computed(
  () =>
    treeOptions.value.find((option) => option.value === route.query.treeCode) ??
    treeOptions.value.find((option) => option.website) ??
    treeOptions.value[0],
);
const treeCode = computed(() => activeTree.value?.value);
const tree = shallowRef<SysResTree>();
const editor = shallowRef<{ detail?: SysResDetail; parent?: SysResNode }>();
const loading = ref(false);
const failed = ref(false);
const form = reactive<ResourceFilter>({ keyword: '' });
const filters = shallowRef<ResourceFilter>({ keyword: '' });
const filtered = computed(
  () =>
    !!filters.value.keyword ||
    !!filters.value.type ||
    filters.value.enabled !== undefined,
);
const typeOptions = Object.values(ResourceType).map((value) => ({
  label: $t(`resource.${value}`),
  value,
}));
const statusOptions = [
  { label: $t('resource.enabled'), value: 1 },
  { label: $t('resource.disabled'), value: 0 },
];

const columns = computed<VxeTableGridOptions<ResourceRow>['columns']>(() => [
  {
    title: $t('resource.name'),
    field: 'sysResName',
    treeNode: true,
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
    title: $t('resource.routeName'),
    field: 'routeName',
    minWidth: 145,
    align: 'left',
  },
  {
    title: $t('resource.permission'),
    field: 'permission',
    minWidth: 230,
    align: 'left',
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

const [Grid, gridApi] = useVbenVxeGrid<ResourceRow>({
  gridOptions: {
    height: 'auto',
    pagerConfig: { enabled: false },
    rowConfig: { keyField: 'sysResId', isHover: true },
    treeConfig: { childrenField: 'children', expandAll: true, reserve: true },
    columns: columns.value,
  },
});
watch(columns, (value) => gridApi.setGridOptions({ columns: value }));
watch(loading, (value) => gridApi.setLoading(value));

async function renderTree(expand = false) {
  const rows = filterTree(tree.value?.children ?? [], filters.value);
  await gridApi.grid.loadData(rows);
  if (expand || filtered.value) await gridApi.grid.setAllTreeExpand(true);
}

async function loadTree() {
  loading.value = true;
  failed.value = false;
  let selected = treeCode.value;
  try {
    if (!selected) {
      treeOptions.value = await loadResourceTrees();
      selected = treeCode.value;
      if (!selected) {
        failed.value = true;
        return;
      }
    }
    const result = await getResourceTree(selected);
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

function query() {
  filters.value = { ...form };
  return renderTree();
}

function reset() {
  form.keyword = '';
  form.type = undefined;
  form.enabled = undefined;
  return query();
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
    await loadTree();
  },
);

async function edit(row: ResourceRow) {
  loading.value = true;
  try {
    editor.value = { detail: await getResource(row.sysResId) };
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
    await loadTree();
  }
}

function confirmChange(
  row: ResourceRow,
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
          ? deleteResource(row.sysResId)
          : setResourceEnabled(row.sysResId, action === 'enable'));
      } catch {
        // 请求客户端已提示失败原因，保留原有树和登录上下文。
        return;
      }
      await refreshAfterSave(remove);
    },
  });
}

function rowActions(row: ResourceRow) {
  const actions = [
    {
      text: $t('resource.add'),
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

onMounted(loadTree);
</script>

<template>
  <Page auto-content-height>
    <div class="flex h-full min-h-0 flex-col gap-3">
      <section class="card-box space-y-4 p-4">
        <div class="flex flex-wrap items-center justify-between gap-3">
          <h1 class="text-lg font-semibold">{{ $t('resource.title') }}</h1>
          <Segmented
            v-if="treeCode"
            :value="treeCode"
            :options="treeOptions"
            :disabled="loading"
            @change="switchTree"
          />
        </div>
        <form class="flex flex-wrap items-center gap-3" @submit.prevent="query">
          <Input
            v-model:value="form.keyword"
            :placeholder="$t('resource.keyword')"
            allow-clear
            class="min-w-60 flex-1"
          >
            <template #prefix>
              <IconifyIcon icon="lucide:search" class="text-muted-foreground" />
            </template>
          </Input>
          <Select
            v-model:value="form.type"
            class="w-32"
            :placeholder="$t('resource.allTypes')"
            allow-clear
            :options="typeOptions"
          />
          <Select
            :value="
              form.enabled === undefined ? undefined : Number(form.enabled)
            "
            class="w-32"
            :placeholder="$t('resource.allStatus')"
            allow-clear
            :options="statusOptions"
            @change="
              (value) =>
                (form.enabled = value == null ? undefined : value === 1)
            "
          />
          <Button html-type="submit" type="primary">
            {{ $t('resource.search') }}
          </Button>
          <Button @click="reset">{{ $t('resource.reset') }}</Button>
        </form>
      </section>
      <div class="min-h-0 flex-1">
        <Grid>
          <template #toolbar-actions>
            <div class="flex flex-wrap items-center gap-2">
              <Button
                type="primary"
                :disabled="!tree || loading"
                @click="editor = {}"
              >
                <template #icon><IconifyIcon icon="lucide:plus" /></template>
                {{ $t('resource.add') }}
              </Button>
              <Button :disabled="loading || !tree" @click="importing = true">
                <template #icon><IconifyIcon icon="lucide:upload" /></template>
                {{ $t('rights.importJson') }}
              </Button>
              <Button @click="gridApi.grid.setAllTreeExpand(true)">
                {{ $t('resource.expand') }}
              </Button>
              <Button @click="gridApi.grid.setAllTreeExpand(false)">
                {{ $t('resource.collapse') }}
              </Button>
            </div>
          </template>
          <template #toolbar-tools>
            <Button
              type="text"
              :title="$t('resource.refresh')"
              :loading="loading"
              @click="loadTree"
            >
              <template #icon>
                <IconifyIcon icon="lucide:refresh-cw" />
              </template>
            </Button>
          </template>
          <template #type="{ row }">
            <Tag
              :color="
                row.sysResType === ResourceType.FOLDER
                  ? 'blue'
                  : row.sysResType === ResourceType.MENU
                    ? 'cyan'
                    : 'purple'
              "
            >
              {{ $t(`resource.${row.sysResType}`) }}
            </Tag>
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
              <IconifyIcon
                icon="lucide:folder-tree"
                class="text-muted-foreground size-8"
              />
              <span>{{
                $t(
                  failed
                    ? 'resource.failed'
                    : filtered
                      ? 'resource.noMatches'
                      : 'resource.empty',
                )
              }}</span>
              <Button v-if="failed" @click="loadTree">
                {{ $t('resource.retry') }}
              </Button>
            </div>
          </template>
        </Grid>
      </div>
      <ImportDialog
        v-if="importing && activeTree"
        :tree-code="activeTree.value"
        :tree-label="activeTree.label"
        @closed="importing = false"
        @saved="refreshResources()"
      />
      <Editor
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
