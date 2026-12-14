<script setup lang="ts">
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { SysDictItemRow } from '#/api/basedata/sys-dict-item/model';
import type {
  SysDictQuery,
  SysDictRow,
  SysDictSyncResult,
} from '#/api/basedata/sys-dict/model';

import {
  computed,
  inject,
  nextTick,
  onMounted,
  ref,
  shallowRef,
  watch,
} from 'vue';

import { Page, useVbenModal, VbenTableAction } from '@vben/common-ui';
import {
  ArrowRightLeft,
  BookOpenText,
  ChevronDown,
  CircleAlert,
  Copy,
  Info,
  Plus,
  RotateCw,
  Search,
  SearchX,
} from '@vben/icons';
import { usePreferences } from '@vben/preferences';

import { dictColorClass, JoeCardList, joeDictKey } from '@joeable/ui';
import { useClipboard } from '@vueuse/core';
import {
  Button,
  Input,
  message,
  Modal,
  Pagination,
  Tag,
  Tooltip,
} from 'antdv-next';

import {
  getEnabledFilterSchema,
  queryFormOptions,
  useVbenForm,
} from '#/adapter/form';
import { useVbenVxeGrid } from '#/adapter/vxe-table';
import {
  deleteSysDictById,
  getSysDictPage,
  setSysDictEnabled,
  syncSysDicts,
} from '#/api/basedata/sys-dict';
import {
  deleteSysDictItemById,
  listSysDictItems,
  setSysDictItemEnabled,
} from '#/api/basedata/sys-dict-item';
import { $t } from '#/locales';

import SysDictBadges from './components/badges.vue';
import SysDictEditor from './components/editor.vue';
import PencilIcon from './components/pencil-icon.vue';

defineOptions({ name: 'SysDict' });

const { copy } = useClipboard({ legacy: true });
const { isMobile } = usePreferences();
const source = inject(joeDictKey);
const editor = shallowRef<{
  dict?: SysDictRow;
  editingItem: boolean;
  item?: SysDictItemRow;
}>();
const rows = shallowRef<SysDictRow[]>([]);
const current = shallowRef<SysDictRow>();
const itemCount = ref<number>();
const syncResult = shallowRef<SysDictSyncResult>();
const conflicts = shallowRef<string[]>([]);
const [SyncDialog, syncDialog] = useVbenModal({
  title: $t('dict.syncTitle'),
  showConfirmButton: false,
  cancelText: $t('rights.close'),
});
const filter = shallowRef<Partial<SysDictQuery>>({});
const filterCount = computed(() => {
  const { sysDictCode, fixed, enabled } = filter.value;
  return [sysDictCode, fixed, enabled].filter((value) => value !== undefined)
    .length;
});
const filtered = computed(
  () => !!filter.value.sysDictName || filterCount.value > 0,
);
const page = ref(1);
const pageSize = 10;
const total = ref(0);
const loading = ref(false);
const syncing = ref(false);
const failed = ref(false);
const itemFailed = ref(false);
const busy = computed(() => loading.value || syncing.value);
const sources = [
  { label: $t('dict.fixed'), value: 1 },
  { label: $t('dict.manual'), value: 0 },
];
const [QueryForm, form] = useVbenForm({
  ...queryFormOptions,
  wrapperClass: 'grid-cols-1',
  showCollapseButton: true,
  collapsed: true,
  showDefaultActions: false,
  schema: [
    {
      fieldName: 'sysDictName',
      label: $t('dict.name'),
      hideLabel: true,
      component: 'Input',
      componentProps: {
        allowClear: true,
        placeholder: $t('business.dictNameSearch'),
      },
    },
    {
      fieldName: 'sysDictCode',
      label: $t('dict.filterCode'),
      component: 'Input',
      componentProps: {
        allowClear: true,
        placeholder: $t('business.dictCodeSearch'),
      },
    },
    {
      fieldName: 'fixed',
      label: $t('business.dictSource'),
      component: 'Select',
      componentProps: {
        options: sources,
        allowClear: true,
        placeholder: $t('dict.source'),
      },
    },
    getEnabledFilterSchema(),
  ],
  handleSubmit(values) {
    if (busy.value) return;
    filter.value = {
      sysDictCode: values.sysDictCode || undefined,
      sysDictName: values.sysDictName || undefined,
      fixed: typeof values.fixed === 'number' ? values.fixed === 1 : undefined,
      enabled:
        typeof values.enabled === 'number' ? values.enabled === 1 : undefined,
    };
    page.value = 1;
    return loadSysDictPage();
  },
});
const collapsed = form.useStore((state) => state.collapsed);

async function resetFilters() {
  if (busy.value) return;
  await form.reset();
  filter.value = {};
  page.value = 1;
  await loadSysDictPage();
}

async function copyCode(code: string) {
  try {
    await copy(code);
    message.success($t('dict.copied'));
  } catch {
    message.error($t('dict.copyFailed'));
  }
}

const columns = computed<VxeTableGridOptions<SysDictItemRow>['columns']>(() => [
  {
    field: 'sysDictItemCode',
    title: $t('dict.itemCode'),
    minWidth: 100,
    slots: { default: 'code' },
    align: 'left',
  },
  {
    field: 'sysDictItemName',
    title: $t('dict.itemName'),
    minWidth: 120,
    align: 'left',
    slots: { default: 'preview' },
  },
  { field: 'sortNo', title: $t('resource.sort'), width: 72 },
  {
    field: 'enabled',
    title: $t('resource.status'),
    width: 96,
    slots: { default: 'status' },
  },
  {
    field: 'remark',
    title: $t('resource.remark'),
    minWidth: 100,
    align: 'left',
    className: 'text-muted-foreground',
    formatter: ({ cellValue }: { cellValue: null | string }) =>
      cellValue || '—',
  },
  {
    field: 'operation',
    title: $t('resource.operation'),
    width: isMobile.value ? 80 : 120,
    fixed: 'right',
    slots: { default: 'actions' },
  },
]);
const [Grid, grid] = useVbenVxeGrid<SysDictItemRow>({
  tableTitle: $t('dict.itemList'),
  gridClass: 'px-2 pb-3 sm:px-4',
  gridOptions: {
    height: 'auto',
    pagerConfig: { enabled: false },
    rowConfig: { keyField: 'sysDictItemId', isHover: true },
    columns: columns.value,
  },
});
watch(columns, (value) => grid.setGridOptions({ columns: value }));

let selection = 0;
function selectDictById(id: string) {
  return selectDict(rows.value.find((row) => row.sysDictId === id));
}

async function selectDict(dict?: SysDictRow) {
  const request = ++selection;
  itemCount.value = undefined;
  current.value = dict;
  itemFailed.value = false;
  grid.setGridOptions({ data: [], loading: !!dict });
  if (!dict) return;
  try {
    const items = await listSysDictItems(dict.sysDictId);
    if (request === selection) {
      itemCount.value = items.length;
      grid.setGridOptions({ data: items, loading: false });
    }
  } catch {
    if (request === selection) {
      itemFailed.value = true;
      grid.setLoading(false);
    }
  }
}

async function loadSysDictPage(
  options: { createdId?: string; keepDetails?: boolean } = {},
) {
  if (loading.value) return;
  loading.value = true;
  failed.value = false;
  try {
    const response = await getSysDictPage({
      ...filter.value,
      page: page.value,
      pageSize,
    });
    total.value = response.total;
    rows.value = response.items ?? [];
  } catch {
    failed.value = true;
    rows.value = [];
    total.value = 0;
    return selectDict();
  } finally {
    loading.value = false;
  }
  const lastPage = Math.max(1, Math.ceil(total.value / pageSize));
  if (page.value > lastPage) {
    page.value = lastPage;
    return loadSysDictPage(options);
  }
  const selectedId = options.createdId ?? current.value?.sysDictId;
  const next =
    rows.value.find((row) => row.sysDictId === selectedId) ?? rows.value[0];
  if (
    options.keepDetails &&
    next &&
    next.sysDictId === current.value?.sysDictId
  ) {
    current.value = next;
    return;
  }
  return selectDict(next);
}

async function handleSysDictSync() {
  if (busy.value) return;
  syncing.value = true;
  try {
    syncResult.value = undefined;
    conflicts.value = [];
    syncResult.value = await syncSysDicts((reasons) => {
      conflicts.value = reasons;
      syncDialog.open();
    });
    source?.refresh();
    syncDialog.open();
    await loadSysDictPage();
  } catch {
    // 配置冲突已显示明细，其他请求错误由请求层统一提示。
  } finally {
    syncing.value = false;
  }
}

async function saved(id: string, dictCode: string) {
  source?.refresh(dictCode);
  if (editor.value?.editingItem) {
    if (current.value?.sysDictId === id) await selectDict(current.value);
    return;
  }
  await loadSysDictPage({
    createdId: editor.value && !editor.value.dict ? id : undefined,
    keepDetails: !!editor.value?.dict,
  });
}

function confirmChange(
  dict: SysDictRow,
  action: 'delete' | 'disable' | 'enable',
  item?: SysDictItemRow,
) {
  Modal.confirm({
    title: $t(`resource.${action}`),
    content: $t(`dict.${action}Ask`, {
      name: item?.sysDictItemName ?? dict.sysDictName,
    }),
    okButtonProps: { danger: action !== 'enable' },
    async onOk() {
      try {
        if (item) {
          await (action === 'delete'
            ? deleteSysDictItemById(item.sysDictItemId)
            : setSysDictItemEnabled(item.sysDictItemId, action === 'enable'));
        } else if (action === 'delete') {
          await deleteSysDictById(dict.sysDictId);
        } else {
          await setSysDictEnabled(dict.sysDictId, action === 'enable');
        }
        source?.refresh(dict.sysDictCode);
        message.success(
          $t(action === 'delete' ? 'resource.deleted' : 'resource.saved'),
        );
        if (!item) {
          await loadSysDictPage({ keepDetails: true });
        } else if (current.value?.sysDictId === dict.sysDictId) {
          await selectDict(current.value);
        }
      } catch {
        // 请求失败时保留已加载的数据。
      }
    },
  });
}

function actions(dict: SysDictRow, item?: SysDictItemRow) {
  const edit = {
    text: $t('resource.edit'),
    icon: item ? undefined : PencilIcon,
    disabled: busy.value,
    onClick: () => {
      editor.value = { dict, editingItem: !!item, item };
    },
  };
  if (dict.fixed) return { actions: [edit] };
  const toggle = (item ?? dict).enabled ? 'disable' : 'enable';
  const dropdownActions = [
    {
      text: $t(`resource.${toggle}`),
      disabled: busy.value,
      onClick: () => confirmChange(dict, toggle, item),
    },
    {
      text: $t('resource.delete'),
      danger: true,
      disabled: busy.value,
      onClick: () => confirmChange(dict, 'delete', item),
    },
  ];
  const moreText = $t('resource.more');
  return item && isMobile.value
    ? { dropdownActions: [edit, ...dropdownActions], moreText }
    : { actions: [edit], dropdownActions, moreText };
}

onMounted(() => loadSysDictPage());
</script>

<template>
  <Page auto-content-height>
    <div class="flex h-full min-h-0 flex-col gap-3 overflow-auto md:flex-row">
      <JoeCardList
        role="region"
        class="shrink-0 md:h-auto md:w-72 xl:w-80"
        :class="collapsed ? 'h-[348px]' : 'h-[512px]'"
        :items="rows"
        :item-key="(row) => row.sysDictId"
        :model-value="current?.sysDictId"
        :loading="loading"
        :disabled="syncing"
        :aria-label="$t('dict.list')"
        @update:model-value="selectDictById"
      >
        <template #header>
          <div class="flex items-center gap-2">
            <h2 class="text-base font-semibold">{{ $t('dict.list') }}</h2>
            <Button
              type="text"
              class="ms-auto"
              :title="$t('resource.refresh')"
              :aria-label="$t('resource.refresh')"
              :loading="loading"
              :disabled="syncing"
              @click="loadSysDictPage()"
            >
              <template #icon><RotateCw class="size-4" /></template>
            </Button>
            <Tooltip :title="$t('dict.add')">
              <Button
                type="primary"
                :aria-label="$t('dict.add')"
                :disabled="busy"
                @click="editor = { editingItem: false }"
              >
                <template #icon><Plus class="size-4" /></template>
              </Button>
            </Tooltip>
          </div>
        </template>
        <template #filters>
          <QueryForm>
            <template #sysDictName="{ componentProps }">
              <div class="flex w-full min-w-0 items-center gap-2">
                <Input
                  v-bind="componentProps"
                  :aria-label="$t('dict.name')"
                  class="min-w-0 flex-1"
                  @clear="nextTick(() => form.validateAndSubmit())"
                >
                  <template #prefix>
                    <button
                      type="button"
                      class="text-muted-foreground hover:text-primary flex items-center pe-1"
                      :aria-label="$t('resource.search')"
                      :title="$t('resource.search')"
                      :disabled="busy"
                      @keydown.enter.stop
                      @click="form.validateAndSubmit()"
                    >
                      <Search class="size-4" />
                    </button>
                  </template>
                </Input>
                <Button
                  :type="filterCount > 0 ? 'primary' : 'default'"
                  :ghost="filterCount > 0"
                  :aria-expanded="!collapsed"
                  class="shrink-0 px-2"
                  @keydown.enter.stop
                  @click="form.setState({ collapsed: !collapsed })"
                >
                  {{ $t('dict.filter') }}
                  <span v-if="filterCount > 0" class="tabular-nums">{{
                    filterCount
                  }}</span>
                  <ChevronDown
                    class="size-3.5 transition-transform"
                    :class="{ 'rotate-180': !collapsed }"
                  />
                </Button>
              </div>
            </template>
            <template #default>
              <div
                v-if="!collapsed"
                class="flex justify-end gap-2 pb-3 pt-1"
                @keydown.enter.stop
              >
                <Button :disabled="busy" @click="resetFilters">
                  {{ $t('resource.reset') }}
                </Button>
                <Button
                  type="primary"
                  :disabled="busy"
                  @click="form.validateAndSubmit()"
                >
                  {{ $t('resource.search') }}
                </Button>
              </div>
            </template>
          </QueryForm>
          <Button
            block
            :loading="syncing"
            :disabled="loading"
            @click="handleSysDictSync"
          >
            <template #icon><ArrowRightLeft class="size-4" /></template>
            {{ $t('dict.sync') }}
          </Button>
        </template>
        <template #item="{ item }">
          <span class="flex min-w-0 items-center gap-2">
            <span
              class="text-foreground min-w-0 flex-1 truncate text-sm font-semibold"
              :title="item.sysDictName"
            >
              {{ item.sysDictName }}
            </span>
            <span
              class="inline-flex shrink-0 flex-row-reverse items-center gap-2"
            >
              <SysDictBadges :dict="item" />
            </span>
          </span>
          <span
            class="text-foreground/75 mt-1 block truncate font-mono text-xs"
            :title="item.sysDictCode"
          >
            {{ item.sysDictCode }}
          </span>
          <span
            v-if="item.remark?.trim()"
            class="text-muted-foreground mt-1 block truncate text-xs"
            :title="item.remark"
          >
            {{ item.remark }}
          </span>
        </template>
        <template #item-actions="{ item }">
          <VbenTableAction
            v-bind="actions(item)"
            class="[&_button]:text-primary-600 dark:[&_button]:text-primary-300"
          />
        </template>
        <template #empty>
          <div
            class="text-muted-foreground flex flex-col items-center gap-2 py-5 text-sm"
          >
            <template v-if="failed">
              <CircleAlert class="size-6" />
              <span>{{ $t('dict.loadFailed') }}</span>
              <Button size="small" @click="loadSysDictPage()">
                {{ $t('resource.retry') }}
              </Button>
            </template>
            <template v-else-if="filtered">
              <SearchX class="size-6" />
              <span>{{ $t('dict.noMatch') }}</span>
              <Button type="link" size="small" @click="resetFilters">
                {{ $t('dict.clearFilters') }}
              </Button>
            </template>
            <span v-else>{{ $t('dict.emptyList') }}</span>
          </div>
        </template>
        <template v-if="total > pageSize" #footer>
          <Pagination
            size="small"
            class="justify-center"
            :current="page"
            :page-size="pageSize"
            :total="total"
            :disabled="busy"
            :show-size-changer="false"
            simple
            @change="
              (next) => {
                page = next;
                loadSysDictPage();
              }
            "
          />
        </template>
      </JoeCardList>
      <section
        class="bg-card @container flex min-h-80 min-w-0 flex-1 flex-col overflow-hidden rounded-lg border md:min-h-0"
      >
        <template v-if="current">
          <div class="flex items-center gap-3 border-b px-4 py-3">
            <span
              class="bg-primary/10 text-primary hidden size-10 shrink-0 items-center justify-center rounded-lg @md:flex"
            >
              <BookOpenText class="size-5" />
            </span>
            <div class="min-w-0 flex-1">
              <div class="flex min-w-0 items-center gap-2">
                <h2
                  class="truncate text-base font-semibold"
                  :title="current.sysDictName"
                >
                  {{ current.sysDictName }}
                </h2>
                <SysDictBadges :dict="current" show-enabled />
                <Tooltip
                  v-if="current.fixed"
                  :title="$t('dict.fixedHint')"
                  :trigger="['hover', 'focus']"
                >
                  <button
                    type="button"
                    :aria-label="$t('dict.fixedHint')"
                    class="text-muted-foreground hover:text-primary shrink-0"
                  >
                    <Info class="size-4" />
                  </button>
                </Tooltip>
              </div>
              <div
                class="text-muted-foreground mt-1 flex min-w-0 items-center gap-2"
              >
                <span
                  class="truncate font-mono text-xs"
                  :title="current.sysDictCode"
                >
                  {{ current.sysDictCode }}
                </span>
                <button
                  type="button"
                  class="hover:text-primary shrink-0"
                  :aria-label="$t('dict.copyCode')"
                  :title="$t('dict.copyCode')"
                  @click="copyCode(current.sysDictCode)"
                >
                  <Copy class="size-3.5" />
                </button>
              </div>
            </div>
          </div>
          <div class="min-h-0 flex-1">
            <Grid>
              <template #toolbar-tools>
                <Button
                  v-if="!current.fixed && itemCount !== 0"
                  type="primary"
                  :disabled="busy"
                  @click="editor = { dict: current, editingItem: true }"
                >
                  <template #icon><Plus class="size-4" /></template>
                  {{ $t('dict.addItem') }}
                </Button>
              </template>
              <template #code="{ row }">
                <span class="font-mono text-xs" :title="row.sysDictItemCode">{{
                  row.sysDictItemCode
                }}</span>
              </template>
              <template #preview="{ row }">
                <span
                  :title="row.sysDictItemName"
                  class="inline-block max-w-full truncate rounded-md border px-2 py-0.5 align-middle text-xs font-medium"
                  :class="dictColorClass(row.color)"
                >
                  {{ row.sysDictItemName }}
                </span>
              </template>
              <template #status="{ row }">
                <Tag :color="row.enabled ? 'green' : undefined">
                  {{
                    $t(row.enabled ? 'resource.enabled' : 'resource.disabled')
                  }}
                </Tag>
              </template>
              <template #actions="{ row }">
                <VbenTableAction
                  v-bind="actions(current, row)"
                  align="center"
                />
              </template>
              <template #empty>
                <div
                  v-if="itemFailed || itemCount === 0"
                  class="text-muted-foreground flex flex-col items-center gap-3 py-4 text-sm"
                >
                  <template v-if="itemFailed">
                    <CircleAlert class="size-7" />
                    <span>{{ $t('dict.itemsFailed') }}</span>
                    <Button @click="selectDict(current)">
                      {{ $t('resource.retry') }}
                    </Button>
                  </template>
                  <template v-else>
                    <BookOpenText class="size-7" />
                    <span>{{ $t('dict.empty') }}</span>
                    <Button
                      v-if="current.fixed"
                      :loading="syncing"
                      :disabled="loading"
                      @click="handleSysDictSync"
                    >
                      {{ $t('dict.sync') }}
                    </Button>
                    <Button
                      v-else
                      :disabled="busy"
                      @click="editor = { dict: current, editingItem: true }"
                    >
                      {{ $t('dict.addItem') }}
                    </Button>
                  </template>
                </div>
              </template>
            </Grid>
          </div>
        </template>
        <div
          v-else
          class="text-muted-foreground flex flex-1 flex-col items-center justify-center gap-4 px-5 text-center text-sm"
        >
          <span class="bg-primary/10 text-primary rounded-xl p-4">
            <BookOpenText class="size-7" />
          </span>
          <span v-if="loading">{{ $t('business.loading') }}</span>
          <span v-else-if="failed || filtered">{{
            $t('dict.selectHint')
          }}</span>
          <template v-else>
            <span>{{ $t('dict.noDict') }}</span>
            <div class="flex flex-wrap justify-center gap-2">
              <Button
                type="primary"
                :loading="syncing"
                @click="handleSysDictSync"
              >
                {{ $t('dict.sync') }}
              </Button>
              <Button :disabled="busy" @click="editor = { editingItem: false }">
                {{ $t('dict.add') }}
              </Button>
            </div>
          </template>
        </div>
      </section>
    </div>
    <SyncDialog>
      <div v-if="conflicts.length > 0" class="space-y-3">
        <strong
          class="text-destructive bg-destructive/5 flex items-center gap-2 rounded-lg p-3"
        >
          <CircleAlert class="size-4 shrink-0" />
          {{ $t('dict.syncConflicts', { count: conflicts.length }) }}
        </strong>
        <ul
          class="max-h-64 list-inside list-disc space-y-2 overflow-auto break-words"
        >
          <li v-for="(reason, index) in conflicts" :key="index">
            {{ reason }}
          </li>
        </ul>
      </div>
      <div v-else-if="syncResult" class="space-y-4">
        <div class="grid grid-cols-2 gap-3">
          <div class="border-primary/20 rounded-lg border bg-primary/5 p-3">
            <strong class="text-primary">{{ $t('business.created') }}</strong>
            <p class="mt-1 font-medium tabular-nums">
              {{
                $t('business.syncCount', {
                  dicts: syncResult.createdDicts,
                  items: syncResult.createdItems,
                })
              }}
            </p>
          </div>
          <div class="rounded-lg border bg-muted/60 p-3">
            <strong class="text-muted-foreground">{{
              $t('business.skipped')
            }}</strong>
            <p class="mt-1 font-medium tabular-nums">
              {{
                $t('business.syncCount', {
                  dicts: syncResult.skippedDicts,
                  items: syncResult.skippedItems,
                })
              }}
            </p>
          </div>
        </div>
        <div v-if="syncResult.removed.length > 0">
          <strong
            class="flex items-center gap-2 text-orange-700 dark:text-orange-400"
          >
            <CircleAlert class="size-4" />
            {{ $t('dict.removed') }} · {{ syncResult.removed.length }}
          </strong>
          <ul
            class="bg-muted/50 mt-2 max-h-64 space-y-1 overflow-auto break-all rounded-lg p-3 font-mono text-sm"
          >
            <li v-for="code in syncResult.removed" :key="code">{{ code }}</li>
          </ul>
        </div>
      </div>
    </SyncDialog>
    <SysDictEditor
      v-if="editor"
      v-bind="editor"
      @closed="editor = undefined"
      @saved="saved"
    />
  </Page>
</template>
