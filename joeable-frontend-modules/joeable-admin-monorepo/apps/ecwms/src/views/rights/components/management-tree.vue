<script
  setup
  lang="ts"
  generic="
    T extends { enabled: boolean; parentId: string | null; sortNo: number }
  "
>
import type { TreeItem } from '../tree';

import type { VxeTableGridOptions } from '#/adapter/vxe-table';

import { computed, onMounted, ref, watch } from 'vue';

import { Page } from '@vben/common-ui';
import { IconifyIcon } from '@vben/icons';
import { usePreferences } from '@vben/preferences';

import { Button, Input, Select, Tag } from 'antdv-next';

import { useVbenVxeGrid } from '#/adapter/vxe-table';
import { OrgType } from '#/api/rights/sys-org/model';
import { $t } from '#/locales';

import { buildTree } from '../tree';
const props = defineProps<{
  org?: boolean;
  items: T[];
  loading: boolean;
  identify: (row: T) => string;
  name: (row: T) => string;
  code: (row: T) => string;
  type?: (row: T) => string;
}>();
const emit = defineEmits<{ refresh: [] }>();
const { isMobile } = usePreferences();
const keyword = ref('');
const status = ref<number>();
const kind = ref<string>();
const prefix = props.org ? 'org' : 'role';
const options = [
  { value: 1, label: $t('resource.enabled') },
  { value: 0, label: $t('resource.disabled') },
];
const types = Object.values(OrgType).map((value) => ({
  value,
  label: $t('rights.' + value),
}));
const columns = computed<VxeTableGridOptions<TreeItem<T>>['columns']>(() => [
  {
    title: $t('rights.' + prefix + 'Name'),
    field: 'title',
    treeNode: true,
    align: 'left',
    minWidth: 205,
  },
  {
    title: $t('rights.' + prefix + 'Code'),
    field: 'code',
    align: 'left',
    minWidth: 170,
    slots: { default: 'code' },
  },
  ...(props.org
    ? [
        {
          title: $t('rights.orgType'),
          field: 'type',
          width: 115,
          slots: { default: 'type' },
        },
      ]
    : []),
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
    width: isMobile.value ? 82 : props.org ? 245 : 318,
    fixed: 'right',
    slots: { default: 'actions' },
  },
]);
const [Grid, grid] = useVbenVxeGrid<TreeItem<T>>({
  gridOptions: {
    height: 'auto',
    pagerConfig: { enabled: false },
    rowConfig: { keyField: 'key', isHover: true },
    treeConfig: { childrenField: 'children', expandAll: true },
    columns: columns.value,
  },
});
watch(columns, (value) => grid.setGridOptions({ columns: value }));
watch(
  () => props.loading,
  (value) => grid.setLoading(value),
);
async function search() {
  const term = keyword.value.toLowerCase();
  const nodes = buildTree(
    props.items,
    props.identify,
    props.name,
    (row) =>
      (status.value === undefined || Number(row.enabled) === status.value) &&
      (!kind.value || props.type?.(row) === kind.value) &&
      (!term ||
        [props.name(row), props.code(row)].some((value) =>
          value.toLowerCase().includes(term),
        )),
  );
  await grid.grid.loadData(nodes);
  await grid.grid.setAllTreeExpand(true);
}
function reset() {
  keyword.value = '';
  status.value = undefined;
  kind.value = undefined;
  search();
}
watch(() => props.items, search);
onMounted(() => emit('refresh'));
</script>
<template>
  <Page auto-content-height>
    <div class="flex h-full min-h-0 flex-col gap-3">
      <section class="card-box space-y-4 p-4">
        <h1 class="text-lg font-semibold">
          {{ $t(org ? 'rights.orgs' : 'rights.roles') }}
        </h1>
        <form class="flex flex-wrap gap-3" @submit.prevent="search">
          <Input
            v-model:value="keyword"
            class="min-w-52 flex-1"
            :placeholder="$t(`rights.${prefix}Search`)"
            allow-clear
          >
            <template #prefix>
              <IconifyIcon class="text-muted-foreground" icon="lucide:search" />
            </template>
          </Input>
          <Select
            v-if="org"
            v-model:value="kind"
            :options="types"
            :placeholder="$t('rights.typeFilter')"
            class="w-36"
            allow-clear
          />
          <Select
            v-model:value="status"
            :options="options"
            class="w-32"
            allow-clear
            :placeholder="$t('resource.allStatus')"
          />
          <Button type="primary" html-type="submit">
            {{ $t('resource.search') }}
          </Button>
          <Button @click="reset">{{ $t('resource.reset') }}</Button>
        </form>
      </section>
      <div class="min-h-0 flex-1">
        <Grid>
          <template #toolbar-actions>
            <div class="flex flex-wrap gap-2">
              <slot name="add"></slot>
              <Button @click="grid.grid.setAllTreeExpand(true)">
                {{ $t('resource.expand') }}
              </Button>
              <Button @click="grid.grid.setAllTreeExpand(false)">
                {{ $t('resource.collapse') }}
              </Button>
            </div>
          </template>
          <template #toolbar-tools>
            <Button
              type="text"
              :loading="loading"
              :title="$t('resource.refresh')"
              @click="emit('refresh')"
            >
              <template #icon>
                <IconifyIcon icon="lucide:refresh-cw" />
              </template>
            </Button>
          </template>
          <template #code="{ row }">{{ code(row.row) }}</template>
          <template #type="{ row }">
            <Tag :color="type?.(row.row) === OrgType.COMPANY ? 'blue' : 'cyan'">
              {{ $t(`rights.${type?.(row.row)}`) }}
            </Tag>
          </template>
          <template #status="{ row }">
            <Tag :color="row.row.enabled ? 'green' : undefined">
              {{
                $t(row.row.enabled ? 'resource.enabled' : 'resource.disabled')
              }}
            </Tag>
          </template>
          <template #actions="{ row }">
            <slot name="actions" :item="row.row as T"></slot>
          </template>
        </Grid>
      </div>
    </div>
    <slot></slot>
  </Page>
</template>
