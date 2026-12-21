<script setup lang="ts">
import type { VxeTableGridOptions } from '@joeable/core/adapter/vxe-table';

import type {
  GrantFilter,
  GrantIndex,
  GrantTreeRow,
} from '../sys-role-auth-grant-tree';

import { computed, onMounted, ref, watch } from 'vue';

import { ChevronsDown, Search, Undo2 } from '@vben/icons';
import { usePreferences } from '@vben/preferences';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { $t } from '@joeable/core/locales';
import { Checkbox, Empty, Input, Segmented } from 'antdv-next';

import { ResourceType } from '../../../../api/rights/sys-res/model';
import { filterGrantTree, grantTargets } from '../sys-role-auth-grant-tree';
import BatchActions from './sys-role-auth-batch-actions.vue';

const props = defineProps<{
  index: GrantIndex;
  selection: Set<string>;
  original: Set<string>;
  selectable: Set<string>;
  lastBatch?: { checked: boolean; ids: Set<string> };
  canSave: boolean;
  submitting: boolean;
}>();
const emit = defineEmits<{
  toggle: [id: string];
  batch: [ids: string[], checked: boolean];
  undo: [];
}>();

const { isMobile } = usePreferences();
const keyword = ref('');
const filter = ref<GrantFilter>('all');
const filters = computed(() => [
  { value: 'all', label: $t('admin.sysRoleAuth.filterAll') },
  { value: 'selected', label: $t('admin.sysRoleAuth.filterSelected') },
  { value: 'unselected', label: $t('admin.sysRoleAuth.filterUnselected') },
  { value: 'changed', label: $t('admin.sysRoleAuth.changedOnly') },
]);
const filtered = computed(
  () => Boolean(keyword.value.trim()) || filter.value !== 'all',
);
const rows = computed(() =>
  filterGrantTree(props.index.rows, {
    keyword: keyword.value,
    filter: filter.value,
    selection: props.selection,
    original: props.original,
    selectable: props.selectable,
  }),
);
const columns = computed<VxeTableGridOptions<GrantTreeRow>['columns']>(() => {
  const menu = {
    field: 'sysResName',
    title: $t('admin.sysRoleAuth.menuResource'),
    treeNode: true,
    slots: { default: 'cell' },
  };
  if (isMobile.value) return [menu];
  return [
    { ...menu, width: 240 },
    {
      field: 'buttons',
      title: $t('admin.sysRoleAuth.buttonPermissions'),
      slots: { default: 'cell' },
    },
    {
      field: 'operation',
      title: $t('common.field.operation'),
      width: 150,
      align: 'right',
      slots: { default: 'cell' },
    },
  ];
});

const [Grid, gridApi] = useVbenVxeGrid<GrantTreeRow>({
  gridClass: 'p-0',
  gridOptions: {
    height: 'auto',
    align: 'left',
    border: false,
    showOverflow: false,
    pagerConfig: { enabled: false },
    virtualYConfig: { enabled: false },
    rowConfig: { keyField: 'sysResId', isHover: true },
    treeConfig: { childrenField: 'children', indent: 16 },
    rowClassName: ({ row }: { row: GrantTreeRow }) =>
      row.sysResType === ResourceType.FOLDER ? 'grant-folder' : '',
    columns: columns.value,
  },
});
watch(columns, (value) => gridApi.setGridOptions({ columns: value }));

// 筛选只替换展示行。离开筛选时按资源 ID 恢复原目录的展开状态。
let expandedBeforeFilter: string[] | undefined;
async function renderRows(next: GrantTreeRow[]) {
  const grid = gridApi.grid;
  let expandIds: string[] | undefined;
  if (filtered.value) {
    expandedBeforeFilter ??= grid
      .getTreeExpandRecords()
      .map((row) => row.sysResId);
  } else {
    expandIds =
      expandedBeforeFilter ??
      (props.index.menuCount > 20 ? props.index.firstBranch : undefined);
    expandedBeforeFilter = undefined;
  }
  await grid.loadData(next);
  if (next !== rows.value) return;
  if (expandIds) {
    await grid.clearTreeExpand();
    if (next !== rows.value) return;
    await grid.setTreeExpand(
      expandIds.map((id) => grid.getRowById(id)).filter(Boolean),
      true,
    );
  } else {
    await grid.setAllTreeExpand(true);
  }
}
onMounted(() => renderRows(rows.value));
watch(rows, renderRows);

function showChanges() {
  if (filter.value === 'changed' && !keyword.value) {
    void gridApi.grid.setAllTreeExpand(true);
  }
  keyword.value = '';
  filter.value = 'changed';
  void gridApi.grid.scrollTo(0, 0);
}
defineExpose({ showChanges });

function changed(id: string) {
  return props.selection.has(id) !== props.original.has(id);
}
function selectedButtons(row: GrantTreeRow) {
  return row.allButtons.filter((button) => props.selection.has(button.sysResId))
    .length;
}
function buttonActions(row: GrantTreeRow) {
  const { add, remove } = grantTargets(
    row.buttons,
    props.selection,
    props.selectable,
  );
  return [
    { label: $t('admin.sysRoleAuth.selectButtons'), ids: add, checked: true },
    { label: $t('common.action.clear'), ids: remove, checked: false },
  ];
}
function applyBatch(ids: string[], checked: boolean) {
  emit('batch', ids, checked);
}
</script>

<template>
  <section class="flex min-h-0 min-w-0 flex-1 flex-col px-4 pt-3 max-sm:px-2">
    <div class="flex flex-wrap items-center justify-between gap-2">
      <Input
        v-model:value="keyword"
        class="min-w-48 flex-1 md:max-w-md"
        allow-clear
        :placeholder="$t('admin.sysRoleAuth.grantSearch')"
        :aria-label="$t('admin.sysRoleAuth.grantSearch')"
      >
        <template #prefix>
          <Search class="text-muted-foreground size-4" />
        </template>
      </Input>
      <Segmented
        v-model:value="filter"
        :options="filters"
        class="max-w-full overflow-auto"
      />
    </div>
    <div class="flex flex-wrap items-center gap-x-4 gap-y-1 py-2.5 text-xs">
      <button
        v-for="action in ['expand', 'collapse']"
        :key="action"
        type="button"
        class="text-primary flex items-center gap-1 hover:underline"
        @click="gridApi.grid.setAllTreeExpand(action === 'expand')"
      >
        <ChevronsDown
          class="size-3.5"
          :class="{ 'rotate-180': action === 'collapse' }"
        />
        {{ $t(`common.action.${action}`) }}
      </button>
      <div v-if="canSave" class="ms-auto flex items-center gap-4">
        <BatchActions
          :rows="rows"
          :selection="selection"
          :selectable="selectable"
          :scope="$t('admin.sysRoleAuth.allResources')"
          :filtered="filtered"
          :disabled="submitting"
          @batch="applyBatch"
        />
        <button
          type="button"
          class="text-primary inline-flex items-center gap-1 enabled:hover:underline disabled:text-muted-foreground disabled:opacity-60"
          :disabled="submitting || !lastBatch?.ids.size"
          :title="
            lastBatch?.ids.size
              ? $t(
                  lastBatch.checked
                    ? 'admin.sysRoleAuth.undoGrant'
                    : 'admin.sysRoleAuth.undoClear',
                  { count: lastBatch.ids.size },
                )
              : undefined
          "
          @click="emit('undo')"
        >
          <Undo2 class="size-3.5" />
          {{ $t('common.action.undo') }}
        </button>
      </div>
    </div>
    <div class="min-h-0 flex-1">
      <Grid>
        <template #cell="{ row, column }">
          <div v-if="row.sysResType === ResourceType.FOLDER">
            <div
              v-if="column.field === 'sysResName'"
              class="flex flex-wrap items-center gap-x-3 gap-y-1"
            >
              <span class="font-semibold [overflow-wrap:anywhere]">{{
                row.sysResName
              }}</span>
              <BatchActions
                v-if="canSave"
                :rows="row.children"
                :selection="selection"
                :selectable="selectable"
                :scope="row.sysResName"
                :filtered="filtered"
                :disabled="submitting"
                @batch="applyBatch"
              />
            </div>
          </div>
          <div
            v-else
            class="flex flex-wrap items-center gap-x-2 gap-y-2 [overflow-wrap:anywhere]"
          >
            <template
              v-for="part in isMobile
                ? ['sysResName', 'operation', 'buttons']
                : [column.field]"
              :key="part"
            >
              <div
                v-if="part === 'operation' && row.allButtons.length"
                :title="
                  filtered
                    ? $t('admin.sysRoleAuth.rowScope')
                    : $t('admin.sysRoleAuth.buttons')
                "
                class="ms-auto flex items-center gap-3 text-xs"
              >
                <span class="text-muted-foreground tabular-nums">
                  {{ selectedButtons(row) }} / {{ row.allButtons.length }}
                </span>
                <template v-if="canSave && row.buttons.length">
                  <button
                    v-for="action in buttonActions(row)"
                    :key="action.label"
                    type="button"
                    class="text-primary hover:underline disabled:cursor-not-allowed disabled:opacity-40"
                    :disabled="submitting || !action.ids.length"
                    @click="emit('batch', action.ids, action.checked)"
                  >
                    {{ action.label }}
                  </button>
                </template>
              </div>
              <span
                v-else-if="part === 'sysResName' && !row.includeMenu"
                class="font-medium"
                :title="row.permission || row.routeName || ''"
              >
                {{ row.sysResName }}
              </span>
              <div
                v-else-if="
                  part === 'sysResName' ||
                  (part === 'buttons' && row.buttons.length)
                "
                class="flex min-w-0 flex-wrap items-center gap-x-4 gap-y-2"
                :class="{ 'basis-full': part === 'buttons' }"
              >
                <Checkbox
                  v-for="node in part === 'sysResName' ? [row] : row.buttons"
                  :key="node.sysResId"
                  :checked="selection.has(node.sysResId)"
                  :disabled="
                    submitting ||
                    !canSave ||
                    !(
                      selectable.has(node.sysResId) ||
                      original.has(node.sysResId)
                    )
                  "
                  :title="node.permission || node.routeName || ''"
                  class="min-w-0"
                  @change="emit('toggle', node.sysResId)"
                >
                  <span :class="{ 'font-medium': part === 'sysResName' }">{{
                    node.sysResName
                  }}</span>
                  <span
                    v-if="changed(node.sysResId)"
                    class="ms-1 inline-block rounded px-1 text-xs"
                    :class="
                      selection.has(node.sysResId)
                        ? 'bg-green-500/10 text-green-700 dark:text-green-400'
                        : 'bg-destructive/10 text-destructive'
                    "
                  >
                    {{
                      $t(
                        selection.has(node.sysResId)
                          ? 'admin.sysRoleAuth.grant'
                          : 'admin.sysRoleAuth.revoke',
                      )
                    }}
                  </span>
                  <span
                    v-else-if="!selectable.has(node.sysResId)"
                    class="text-muted-foreground ms-1 text-xs"
                  >
                    {{
                      $t(
                        original.has(node.sysResId)
                          ? 'admin.sysRoleAuth.revokeOnly'
                          : 'admin.sysRoleAuth.notGrantable',
                      )
                    }}
                  </span>
                </Checkbox>
              </div>
            </template>
          </div>
        </template>
        <template #empty>
          <Empty
            :description="
              $t(
                filter === 'changed' && !keyword
                  ? 'admin.sysRoleAuth.unchanged'
                  : 'admin.sysRes.noMatches',
              )
            "
          />
        </template>
      </Grid>
    </div>
  </section>
</template>

<style scoped>
:deep(.grant-folder .vxe-body--column) {
  background-color: hsl(var(--muted) / 60%);
}
</style>
