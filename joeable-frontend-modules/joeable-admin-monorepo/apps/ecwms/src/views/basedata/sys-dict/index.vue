<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { SysDictItemRow } from '#/api/basedata/sys-dict-item/model';
import type {
  SysDictRow,
  SysDictSyncResult,
} from '#/api/basedata/sys-dict/model';

import {
  computed,
  inject,
  onMounted,
  ref,
  shallowRef,
  useTemplateRef,
  watch,
} from 'vue';

import { confirm, Page, useVbenModal } from '@vben/common-ui';
import {
  ArrowRightLeft,
  BookOpenText,
  CircleAlert,
  Copy,
  Info,
  Plus,
  RotateCw,
  Search,
  SearchX,
} from '@vben/icons';

import {
  getDictTagProps,
  JoeCardList,
  joeDictKey,
  JoeTableAction,
} from '@joeable/ui';
import { useClipboard } from '@vueuse/core';
import {
  Button,
  Card,
  Input,
  message,
  Modal,
  Pagination,
  Select,
  Tag,
  Tooltip,
} from 'antdv-next';

import { queryFormOptions, useVbenForm } from '#/adapter/form';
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
import { useTableActions } from '#/hooks/use-table-actions';
import { $t } from '#/locales';

import SysDictBadges from './components/badges.vue';
import SysDictEditor from './components/editor.vue';

defineOptions({ name: 'SysDict' });

const { copy } = useClipboard({ legacy: true });
const actionContainer = useTemplateRef<HTMLElement>('actionContainer');
const { actionWidth, maxVisible } = useTableActions(actionContainer, 'compact');
const source = inject(joeDictKey);
const editor = shallowRef<{
  dict?: SysDictRow;
  editingItem: boolean;
  item?: SysDictItemRow;
}>();
const rows = shallowRef<SysDictRow[]>([]);
const current = shallowRef<SysDictRow>();
const itemsEmpty = ref(false);
const syncResult = shallowRef<SysDictSyncResult>();
const conflicts = shallowRef<string[]>([]);
const [SyncDialog, syncDialog] = useVbenModal({
  title: $t('admin.sysDict.syncTitle'),
  showConfirmButton: false,
  cancelText: $t('common.action.close'),
});
const keyword = ref<string>();
const showFilters = ref(false);
const fixed = ref<number>();
const enabled = ref<number>();
const filterCount = computed(
  () =>
    [fixed.value, enabled.value].filter((value) => value !== undefined).length,
);
const filtered = computed(() => !!keyword.value || filterCount.value > 0);
const page = ref(1);
const pageSize = 10;
const total = ref(0);
const loading = ref(false);
const syncing = ref(false);
const failed = ref(false);
const itemFailed = ref(false);
const busy = computed(() => loading.value || syncing.value);
const [QueryForm, form] = useVbenForm({
  ...queryFormOptions,
  wrapperClass: 'grid-cols-1',
  showDefaultActions: false,
  schema: [
    {
      fieldName: 'keyword',
      label: $t('admin.sysDict.search'),
      hideLabel: true,
      component: 'Input',
      componentProps: {
        allowClear: true,
        maxlength: 100,
        placeholder: $t('admin.sysDict.search'),
      },
    },
  ],
  handleSubmit(values) {
    if (busy.value) return;
    keyword.value = values.keyword || undefined;
    page.value = 1;
    return loadSysDictPage();
  },
});

async function clearSearch() {
  if (busy.value) return;
  fixed.value = undefined;
  enabled.value = undefined;
  await form.reset();
  await form.validateAndSubmit();
}

async function copyCode(code: string) {
  try {
    await copy(code);
    message.success($t('admin.sysDict.copied'));
  } catch {
    message.error($t('admin.sysDict.copyFailed'));
  }
}

const columns = computed<VxeTableGridOptions<SysDictItemRow>['columns']>(() => [
  {
    field: 'sysDictItemCode',
    title: $t('admin.sysDict.itemCode'),
    minWidth: 128,
    slots: { default: 'code' },
    align: 'left',
  },
  {
    field: 'sysDictItemName',
    title: $t('admin.sysDict.itemName'),
    minWidth: 142,
    align: 'left',
    slots: { default: 'preview' },
  },
  {
    field: 'sortNo',
    title: $t('common.field.sort'),
    width: 72,
    align: 'right',
    headerAlign: 'center',
  },
  {
    field: 'enabled',
    title: $t('common.field.status'),
    width: 86,
    slots: { default: 'status' },
  },
  {
    field: 'remark',
    title: $t('common.field.remark'),
    minWidth: 100,
    align: 'left',
    className: 'text-muted-foreground',
  },
  {
    field: 'operation',
    title: $t('common.field.operation'),
    width: actionWidth.value,
    fixed: 'right',
    slots: { default: 'actions' },
  },
]);
const [Grid, grid] = useVbenVxeGrid<SysDictItemRow>({
  gridClass: 'px-2 pb-3 sm:px-4',
  gridOptions: {
    height: 'auto',
    cellConfig: { height: 44 },
    pagerConfig: { enabled: false },
    rowConfig: { keyField: 'sysDictItemId', isHover: true },
    columns: columns.value,
  },
});
watch(columns, (value) => grid.setGridOptions({ columns: value }));

let selection = 0;
let retrySelection: string | undefined;
function selectDictById(id: string) {
  return selectDict(rows.value.find((row) => row.sysDictId === id));
}

async function selectDict(dict?: SysDictRow) {
  const request = ++selection;
  itemsEmpty.value = false;
  current.value = dict;
  itemFailed.value = false;
  grid.setGridOptions({ data: [], loading: !!dict });
  if (!dict) return;
  try {
    const items = await listSysDictItems(dict.sysDictId);
    if (request !== selection || !current.value) return;
    itemsEmpty.value = items.length === 0;
    grid.setGridOptions({ data: items, loading: false });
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
      keyword: keyword.value,
      fixed: fixed.value === undefined ? undefined : fixed.value === 1,
      enabled: enabled.value === undefined ? undefined : enabled.value === 1,
      page: page.value,
      pageSize,
    });
    total.value = response.total;
    rows.value = response.items ?? [];
  } catch {
    retrySelection =
      options.createdId ?? current.value?.sysDictId ?? retrySelection;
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
  const selectedId =
    options.createdId ?? current.value?.sysDictId ?? retrySelection;
  retrySelection = undefined;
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
    await confirm({
      title: $t('admin.sysDict.syncConfirmTitle'),
      content: $t('admin.sysDict.syncConfirmContent'),
      confirmText: $t('admin.sysDict.confirmSync'),
      icon: 'question',
    });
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
    // 取消时不提交，配置冲突已显示明细，其他请求错误由请求层统一提示。
  } finally {
    syncing.value = false;
  }
}

async function saved(
  id: string,
  dictCode: string,
  target: 'create' | 'item' | 'update',
) {
  source?.refresh(dictCode);
  if (target === 'item') {
    if (current.value?.sysDictId === id) await selectDict(current.value);
    return;
  }
  await loadSysDictPage({
    createdId: target === 'create' ? id : undefined,
    keepDetails: target === 'update',
  });
}

function confirmChange(
  dict: SysDictRow,
  action: 'delete' | 'disable' | 'enable',
  item?: SysDictItemRow,
) {
  Modal.confirm({
    title: $t(`common.action.${action}`),
    content: $t(`admin.sysDict.${action}Ask`, {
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
        message.success(
          $t(
            action === 'delete'
              ? 'common.message.deleted'
              : `common.message.${action}`,
          ),
        );
        await saved(dict.sysDictId, dict.sysDictCode, item ? 'item' : 'update');
      } catch {
        // 请求失败时保留已加载的数据。
      }
    },
  });
}

function actions(dict: SysDictRow, item?: SysDictItemRow) {
  const toggle = (item ?? dict).enabled ? 'disable' : 'enable';
  const actions: JoeTableActionItem[] = [
    {
      key: 'edit',
      type: 'edit',
      text: $t('common.action.edit'),
      disabled: busy.value,
      onClick: () => {
        editor.value = { dict, editingItem: !!item, item };
      },
    },
    {
      key: 'delete',
      type: 'delete',
      ifShow: !dict.fixed,
      text: $t('common.action.delete'),
      disabled: busy.value,
      onClick: () => confirmChange(dict, 'delete', item),
    },
  ];
  const dropdownActions: JoeTableActionItem[] = [
    {
      key: toggle,
      type: toggle,
      ifShow: !dict.fixed,
      text: $t(`common.action.${toggle}`),
      disabled: busy.value,
      onClick: () => confirmChange(dict, toggle, item),
    },
  ];
  return { actions, dropdownActions };
}

onMounted(() => loadSysDictPage());
</script>

<template>
  <Page auto-content-height>
    <div class="flex h-full min-h-0 flex-col gap-3 overflow-auto md:flex-row">
      <JoeCardList
        role="region"
        class="h-[348px] shrink-0 md:h-auto md:w-72 xl:w-80"
        :items="rows"
        :item-key="(row) => row.sysDictId"
        :model-value="current?.sysDictId"
        :loading="loading"
        :disabled="syncing"
        :aria-label="$t('admin.sysDict.list')"
        @update:model-value="selectDictById"
      >
        <template #header>
          <div class="flex items-center gap-1">
            <h2 class="me-auto min-w-0 truncate text-base font-semibold">
              {{ $t('admin.sysDict.list') }}
            </h2>
            <Tooltip :title="$t('common.action.refresh')">
              <Button
                type="text"
                :aria-label="$t('common.action.refresh')"
                :loading="loading"
                :disabled="syncing"
                @click="loadSysDictPage()"
              >
                <template #icon><RotateCw class="size-4" /></template>
              </Button>
            </Tooltip>
            <Tooltip :title="$t('admin.sysDict.sync')">
              <Button
                type="text"
                :aria-label="$t('admin.sysDict.sync')"
                :loading="syncing"
                :disabled="loading"
                @click="handleSysDictSync"
              >
                <template #icon><ArrowRightLeft class="size-4" /></template>
              </Button>
            </Tooltip>
            <Tooltip :title="$t('admin.sysDict.add')">
              <Button
                type="primary"
                :aria-label="$t('admin.sysDict.add')"
                :disabled="busy"
                @click="editor = { editingItem: false }"
              >
                <template #icon><Plus class="size-4" /></template>
              </Button>
            </Tooltip>
          </div>
        </template>
        <template #filters>
          <div class="flex items-start gap-2">
            <QueryForm class="min-w-0 flex-1 [--vben-form-compact-padding:0px]">
              <template #keyword="{ componentProps }">
                <Input
                  v-bind="componentProps"
                  :aria-label="$t('admin.sysDict.search')"
                  :disabled="busy"
                  @clear="form.reset().then(() => form.validateAndSubmit())"
                >
                  <template #prefix>
                    <button
                      type="button"
                      class="text-muted-foreground hover:text-primary flex items-center pe-1"
                      :aria-label="$t('common.action.search')"
                      :title="$t('common.action.search')"
                      :disabled="busy"
                      @keydown.enter.stop
                      @click="form.validateAndSubmit()"
                    >
                      <Search class="size-4" />
                    </button>
                  </template>
                </Input>
              </template>
            </QueryForm>
            <Button
              :aria-expanded="showFilters"
              :aria-label="$t('admin.sysDict.filters')"
              :type="showFilters || filterCount ? 'primary' : 'default'"
              @click="showFilters = !showFilters"
            >
              {{ showFilters ? $t('common.collapse') : $t('common.expand') }}
              <span v-if="!showFilters && filterCount">{{
                `(${filterCount})`
              }}</span>
            </Button>
          </div>
          <div v-show="showFilters" class="mt-2 grid grid-cols-2 gap-2">
            <Select
              v-model:value="fixed"
              allow-clear
              :aria-label="$t('admin.sysDict.type')"
              :placeholder="$t('admin.sysDict.allTypes')"
              :options="[
                { value: 1, label: $t('common.status.builtIn') },
                { value: 0, label: $t('common.status.custom') },
              ]"
              :disabled="busy"
              @change="form.validateAndSubmit()"
            />
            <Select
              v-model:value="enabled"
              allow-clear
              :aria-label="$t('common.field.status')"
              :placeholder="$t('common.field.allStatus')"
              :options="[
                { value: 1, label: $t('common.status.enabled') },
                { value: 0, label: $t('common.status.disabled') },
              ]"
              :disabled="busy"
              @change="form.validateAndSubmit()"
            />
            <Button
              type="link"
              size="small"
              class="col-span-full justify-self-end"
              :disabled="busy"
              @click="clearSearch"
            >
              {{ $t('common.action.reset') }}
            </Button>
          </div>
        </template>
        <template #item="{ item }">
          <span class="flex min-w-0 items-center gap-2">
            <span
              class="text-foreground min-w-0 flex-1 truncate text-sm font-semibold"
              :title="item.sysDictName"
            >
              {{ item.sysDictName }}
            </span>
            <span class="inline-flex shrink-0 items-center gap-1">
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
            class="text-muted-foreground mt-1.5 line-clamp-2 text-[13px] leading-5 wrap-anywhere"
            :title="item.remark"
          >
            {{ item.remark }}
          </span>
        </template>
        <template #item-actions="{ item }">
          <JoeTableAction
            v-bind="actions(item)"
            :class="item.fixed ? 'py-0.5' : 'py-1.5'"
            align="end"
            :more-text="$t('common.action.more')"
          />
        </template>
        <template #empty>
          <div
            class="text-muted-foreground flex flex-col items-center gap-2 py-5 text-sm"
          >
            <template v-if="failed">
              <CircleAlert class="size-6" />
              <span>{{ $t('admin.sysDict.loadFailed') }}</span>
              <Button size="small" @click="loadSysDictPage()">
                {{ $t('common.action.retry') }}
              </Button>
            </template>
            <template v-else-if="filtered">
              <SearchX class="size-6" />
              <span>{{ $t('admin.sysDict.noMatch') }}</span>
              <Button type="link" size="small" @click="clearSearch">
                {{ $t('admin.sysDict.clearSearch') }}
              </Button>
            </template>
            <span v-else>{{ $t('admin.sysDict.emptyList') }}</span>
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
      <Card
        class="@container flex min-h-80 min-w-0 flex-1 flex-col overflow-hidden md:min-h-0"
        :classes="{ body: 'flex min-h-0 flex-1 flex-col' }"
        :styles="{ body: { padding: 0 } }"
      >
        <template v-if="current">
          <div ref="actionContainer" class="dict-details min-h-0 flex-1">
            <Grid :table-title="current.sysDictName">
              <template #toolbar-actions>
                <span
                  class="mx-2 inline-flex shrink-0 items-center gap-1.5"
                  :title="current.sysDictName"
                >
                  <SysDictBadges :dict="current" show-enabled />
                  <Tooltip
                    v-if="current.fixed"
                    :title="$t('admin.sysDict.builtInHint')"
                    :trigger="['hover', 'focus']"
                  >
                    <button
                      type="button"
                      :aria-label="$t('admin.sysDict.builtInHint')"
                      class="text-muted-foreground hover:text-primary shrink-0"
                    >
                      <Info class="size-4" />
                    </button>
                  </Tooltip>
                </span>
                <span
                  class="text-muted-foreground flex min-w-0 grow basis-28 items-center gap-1.5 pe-2"
                >
                  <span
                    class="max-w-[min(32cqw,18rem)] truncate font-mono text-xs"
                    :title="current.sysDictCode"
                  >
                    {{ current.sysDictCode }}
                  </span>
                  <button
                    type="button"
                    class="hover:text-primary shrink-0"
                    :aria-label="$t('admin.sysDict.copyCode')"
                    :title="$t('admin.sysDict.copyCode')"
                    @click="copyCode(current.sysDictCode)"
                  >
                    <Copy class="size-3.5" />
                  </button>
                </span>
              </template>
              <template #toolbar-tools>
                <Button
                  v-if="!current.fixed"
                  type="primary"
                  :title="$t('admin.sysDict.addItem')"
                  :aria-label="$t('admin.sysDict.addItem')"
                  :disabled="busy"
                  @click="editor = { dict: current, editingItem: true }"
                >
                  <template #icon><Plus class="size-4" /></template>
                  <span class="hidden @md:inline">{{
                    $t('admin.sysDict.addItem')
                  }}</span>
                </Button>
              </template>
              <template #code="{ row }">
                <span class="font-mono text-xs" :title="row.sysDictItemCode">{{
                  row.sysDictItemCode
                }}</span>
              </template>
              <template #preview="{ row }">
                <Tag
                  v-if="row.sysDictItemName"
                  :title="row.sysDictItemName"
                  v-bind="getDictTagProps(row.color)"
                  class="max-w-full truncate align-middle"
                >
                  {{ row.sysDictItemName }}
                </Tag>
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
                  v-bind="actions(current, row)"
                  :max-visible="maxVisible"
                  :more-text="$t('common.action.more')"
                  align="center"
                />
              </template>
              <template #empty>
                <div
                  v-if="itemFailed || itemsEmpty"
                  class="text-muted-foreground flex flex-col items-center gap-3 py-4 text-sm"
                >
                  <template v-if="itemFailed">
                    <CircleAlert class="size-7" />
                    <span>{{ $t('admin.sysDict.itemsFailed') }}</span>
                    <Button @click="selectDict(current)">
                      {{ $t('common.action.retry') }}
                    </Button>
                  </template>
                  <template v-else>
                    <BookOpenText class="size-7" />
                    <span>{{ $t('admin.sysDict.empty') }}</span>
                    <Button
                      v-if="current.fixed"
                      :loading="syncing"
                      :disabled="loading"
                      @click="handleSysDictSync"
                    >
                      {{ $t('admin.sysDict.sync') }}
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
          <span v-if="loading">{{ $t('common.message.loading') }}</span>
          <span v-else-if="failed || filtered">{{
            $t('admin.sysDict.selectHint')
          }}</span>
          <template v-else>
            <span>{{ $t('admin.sysDict.noDict') }}</span>
            <div class="flex flex-wrap justify-center gap-2">
              <Button
                type="primary"
                :loading="syncing"
                @click="handleSysDictSync"
              >
                {{ $t('admin.sysDict.sync') }}
              </Button>
              <Button :disabled="busy" @click="editor = { editingItem: false }">
                {{ $t('admin.sysDict.add') }}
              </Button>
            </div>
          </template>
        </div>
      </Card>
    </div>
    <SyncDialog>
      <div v-if="conflicts.length > 0" class="space-y-3">
        <strong
          class="text-destructive bg-destructive/5 flex items-center gap-2 rounded-lg p-3"
        >
          <CircleAlert class="size-4 shrink-0" />
          {{ $t('admin.sysDict.syncConflicts', { count: conflicts.length }) }}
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
            <strong class="text-primary">{{
              $t('admin.sysDict.created')
            }}</strong>
            <p class="mt-1 font-medium tabular-nums">
              {{
                $t('admin.sysDict.syncCount', {
                  dicts: syncResult.createdDicts,
                  items: syncResult.createdItems,
                })
              }}
            </p>
          </div>
          <div class="rounded-lg border bg-muted/60 p-3">
            <strong class="text-muted-foreground">{{
              $t('admin.sysDict.skipped')
            }}</strong>
            <p class="mt-1 font-medium tabular-nums">
              {{
                $t('admin.sysDict.syncCount', {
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
            {{ $t('admin.sysDict.removed') }} · {{ syncResult.removed.length }}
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

<style scoped>
/* 先给右侧操作留出空间，名称、来源和编码在剩余宽度内排列。 */
.dict-details :deep(.vxe-buttons--wrapper) {
  flex-basis: 0;
}

.dict-details :deep(.vxe-button--item-wrapper > .flex-center:first-child) {
  display: block;
  max-width: min(28cqw, 16rem);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
