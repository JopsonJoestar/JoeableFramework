<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import type {
  Definition,
  Kind,
  RuleConfig,
  RuleQuery,
  RuleRow,
} from '#/api/rule/shared/configuration/model';

import { computed, onMounted, onScopeDispose, ref, shallowRef } from 'vue';

import { Page } from '@vben/common-ui';
import { Plus, RotateCw } from '@vben/icons';

import {
  getEnabledFilterSchema,
  useVbenForm,
} from '@joeable/core/adapter/form';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { JoeCardList, JoeTableAction } from '@joeable/ui';
import { Button, message, Modal, Tag } from 'antdv-next';

import { ruleApis } from '#/views/rule/shared/configuration/rule-apis';

import { configOf, resource } from '../rule-config';
import { selector, title } from '../rule-forms';
import RuleEditor from './rule-editor.vue';
import StepGrid from './rule-step-grid.vue';
import TrialDrawer from './rule-trial-drawer.vue';
const props = defineProps<{ kind: Kind }>();
const api = ruleApis[props.kind];
const { hasPermission } = useSysRights();
const prefix = `Ecwms:Rule:${resource[props.kind]}:`;
const can = (action: string) => hasPermission(prefix + action);
const rows = shallowRef<RuleRow[]>([]);
const selected = shallowRef<RuleRow>();
const current = ref<string>();
const busy = ref(false);
const loading = ref(false);
const total = ref(0);
const catalog = shallowRef<Definition[]>([]);
const editing = shallowRef<{ data: Partial<RuleConfig>; original?: RuleRow }>();
const trial = shallowRef<{ draft?: RuleConfig; warehouseId?: string }>();
const filter = ref<Partial<RuleQuery>>({});
let page = 0;
let timer: ReturnType<typeof setTimeout> | undefined;
let request: AbortController | undefined;
let detailRequest: AbortController | undefined;
const [Filters, filters] = useVbenForm({
  layout: 'horizontal',
  compact: true,
  wrapperClass: 'grid-cols-1 @[520px]:grid-cols-2 @[800px]:grid-cols-3',
  schema: [
    selector('warehouseId'),
    selector('entrusterId'),
    getEnabledFilterSchema(),
  ],
  handleValuesChange(v, fields) {
    if (fields.includes('warehouseId'))
      void filters.setFieldValue('entrusterId', undefined);
    filter.value = {
      keyword: filter.value.keyword,
      warehouseId: v.warehouseId || undefined,
      entrusterId: v.entrusterId || undefined,
      enabled:
        v.enabled === null || v.enabled === undefined ? undefined : !!v.enabled,
    };
    queue();
  },
});
const [Search] = useVbenForm({
  layout: 'horizontal',
  compact: true,
  wrapperClass: 'grid-cols-1',
  schema: [
    {
      fieldName: 'keyword',
      component: 'Input',
      componentProps: {
        allowClear: true,
        placeholder: title('keyword'),
        maxlength: 100,
        'aria-label': title('keyword'),
      },
    },
  ],
  handleValuesChange(v) {
    filter.value.keyword = v.keyword || undefined;
    queue();
  },
});
function queue() {
  clearTimeout(timer);
  request?.abort();
  detailRequest?.abort();
  timer = setTimeout(() => void load(), 280);
}
async function show(id?: string) {
  detailRequest?.abort();
  selected.value = undefined;
  current.value = id;
  if (!id || !can('GetById')) return;
  detailRequest = new AbortController();
  const { signal } = detailRequest;
  loading.value = true;
  try {
    const row = await api.detail(id, signal);
    if (!signal.aborted) selected.value = row;
  } catch {
    if (!signal.aborted) current.value = undefined;
  } finally {
    if (!signal.aborted) loading.value = false;
  }
}
async function load(append = false, prefer = current.value) {
  clearTimeout(timer);
  request?.abort();
  request = new AbortController();
  const { signal } = request;
  busy.value = true;
  try {
    const next = append ? page + 1 : 1;
    const data = await api.page(
      { ...filter.value, page: next, pageSize: 40 },
      signal,
    );
    if (signal.aborted) return;
    const items = data.items ?? [];
    rows.value = append ? [...rows.value, ...items] : items;
    total.value = data.total;
    page = next;
    if (!append)
      await show(
        rows.value.some((r) => r.ruleId === prefer)
          ? prefer
          : rows.value[0]?.ruleId,
      );
  } catch {
    if (!signal.aborted && !append) {
      rows.value = [];
      total.value = 0;
      await show();
    }
  } finally {
    if (!signal.aborted) busy.value = false;
  }
}
onMounted(async () => {
  void load();
  if (can('Catalog')) catalog.value = await api.catalog();
});
onScopeDispose(() => {
  clearTimeout(timer);
  request?.abort();
  detailRequest?.abort();
});
function edit(row?: RuleRow, copy = false) {
  request?.abort();
  detailRequest?.abort();
  clearTimeout(timer);
  busy.value = false;
  loading.value = false;
  const data: Partial<RuleConfig> = row
    ? configOf(row, row.items, props.kind)
    : {
        warehouseId: filter.value.warehouseId,
        entrusterId: filter.value.entrusterId,
        rulePriority: 100,
        items: [],
      };
  if (copy) data.ruleName = '';
  editing.value = { data, original: copy ? undefined : row };
}
function saved(id: string) {
  editing.value = undefined;
  void load(false, id);
}
function change(row: RuleRow, action: 'delete' | 'disable' | 'enable') {
  const deleting = action === 'delete';
  Modal.confirm({
    title: $t('common.message.confirmAction', {
      name: row.ruleName,
      action: $t(`common.action.${action}`),
    }),
    okType: deleting ? 'danger' : 'primary',
    async onOk() {
      await (deleting ? api.remove(row) : api.toggle(row));
      message.success(
        $t(deleting ? 'common.message.deleted' : `common.message.${action}`),
      );
      await load();
    },
  });
}
const actions = computed<JoeTableActionItem[]>(() => {
  const row = selected.value;
  if (!row) return [];
  const action = row.enabled ? 'disable' : 'enable';
  return [
    {
      key: 'trial',
      text: title('trial'),
      auth: `${prefix}Simulate`,
      onClick: () => {
        trial.value = { draft: configOf(row, row.items, props.kind) };
      },
    },
    {
      key: 'edit',
      type: 'edit',
      text: $t('common.action.edit'),
      auth: `${prefix}UpdateById`,
      ifShow: can('Catalog'),
      onClick: () => edit(row),
    },
    {
      key: 'copy',
      text: title('copy'),
      auth: `${prefix}Create`,
      ifShow: can('Catalog'),
      onClick: () => edit(row, true),
    },
    {
      key: action,
      type: action,
      text: $t(`common.action.${action}`),
      auth: `${prefix}Enabled`,
      onClick: () => change(row, action),
    },
    {
      key: 'delete',
      type: 'delete',
      auth: `${prefix}DeleteById`,
      ifShow: !row.enabled,
      text: $t('common.action.delete'),
      onClick: () => change(row, 'delete'),
    },
  ];
});
const info = computed(() => {
  const row = selected.value;
  if (!row) return [];
  const items = [
    [title('warehouseId'), row.warehouseName],
    [
      title('entrusterId'),
      row.entrusterName ?? (row.entrusterId ? '—' : title('all')),
    ],
    props.kind === 'wave'
      ? [
          title('carrierId'),
          row.carrierName ?? (row.carrierId ? '—' : title('all')),
        ]
      : [title('skuId'), row.skuName ?? (row.skuId ? '—' : title('all'))],
    [title('rulePriority'), row.rulePriority],
  ];
  if (props.kind === 'wave')
    items.push(
      [title('maxOrderCount'), row.maxOrderCount ?? title('all')],
      [title('cronExpression'), row.cronExpression || title('manual')],
    );
  return items;
});
</script>
<template>
  <Page auto-content-height>
    <div class="flex h-full min-h-0 min-w-0 flex-col gap-3 overflow-auto">
      <div
        v-show="!editing"
        class="@container shrink-0 rounded-lg border bg-card px-4 py-2"
      >
        <Filters class="[--vben-form-compact-padding:0px]" />
      </div>
      <div class="flex min-h-0 min-w-0 flex-1 flex-col gap-3 lg:flex-row">
        <JoeCardList
          v-show="!editing"
          :model-value="current"
          :items="rows"
          :item-key="(item) => item.ruleId"
          :loading="busy"
          class="h-[288px] shrink-0 lg:h-auto lg:w-72 xl:w-80"
          @update:model-value="(id) => show(String(id))"
        >
          <template #header>
            <div class="flex items-center gap-2">
              <h2 class="me-auto text-base font-semibold">
                {{ title(kind) }}
                <span class="text-sm text-muted-foreground">({{ total }})</span>
              </h2>
              <Button
                type="text"
                :loading="busy"
                :aria-label="$t('common.action.refresh')"
                @click="load()"
              >
                <template #icon><RotateCw class="size-4" /></template>
              </Button>
              <Button
                v-if="can('Create') && can('Catalog')"
                type="primary"
                :aria-label="title('add')"
                :title="title('add')"
                @click="edit()"
              >
                <template #icon><Plus class="size-4" /></template>
              </Button>
            </div>
          </template>
          <template #filters>
            <Search class="[--vben-form-compact-padding:0px]" />
          </template>
          <template #item="{ item }">
            <span class="flex items-center justify-between gap-1">
              <span
                class="min-w-0 truncate font-semibold"
                :title="item.ruleName"
              >
                {{ item.ruleName }}
              </span>
              <Tag :color="item.enabled ? 'green' : undefined">{{
                $t(
                  item.enabled
                    ? 'common.status.enabled'
                    : 'common.status.disabled',
                )
              }}</Tag>
            </span>
            <span class="my-1 block truncate text-xs text-muted-foreground">
              {{ item.warehouseName }} ·
              {{
                item.entrusterName ?? (item.entrusterId ? '—' : title('all'))
              }}
            </span>
            <span class="flex items-center gap-2 text-xs">
              <Tag>{{ title('rulePriority') }} {{ item.rulePriority }}</Tag>
              <span class="truncate">{{
                item.skuName || item.carrierName
              }}</span>
            </span>
          </template>
          <template #empty>
            <p class="py-4 text-center text-sm text-muted-foreground">
              {{ title('noRule') }}
            </p>
          </template>
          <template v-if="rows.length < total" #footer>
            <Button block type="link" :loading="busy" @click="load(true)">
              {{ $t('warehouse.more') }}
            </Button>
          </template>
        </JoeCardList>
        <RuleEditor
          v-if="editing"
          :kind="kind"
          :catalog="catalog"
          :simulate="can('Simulate')"
          v-bind="editing"
          @saved="saved"
          @closed="editing = undefined"
        />
        <section
          v-else
          class="@container min-h-[460px] min-w-0 flex-1 overflow-auto rounded-lg border bg-card p-4 lg:min-h-0"
          :aria-busy="loading"
        >
          <div class="mb-4 flex flex-wrap items-center gap-2 border-b pb-3">
            <h2 class="me-auto min-w-0 truncate text-base font-semibold">
              {{ selected?.ruleName ?? title(kind) }}
            </h2>
            <JoeTableAction
              v-if="selected"
              :actions="actions"
              :has-permission="hasPermission"
              :max-visible="2"
              :more-text="$t('common.action.more')"
            />
            <Button
              v-if="can('Simulate')"
              @click="
                trial = {
                  warehouseId: filter.warehouseId ?? selected?.warehouseId,
                }
              "
            >
              {{ title('auto') }}
            </Button>
          </div>
          <template v-if="selected">
            <dl class="flex flex-wrap gap-x-8 gap-y-3">
              <div v-for="[label, value] in info" :key="label" class="min-w-32">
                <dt class="text-xs text-muted-foreground">{{ label }}</dt>
                <dd class="mt-1 font-medium">{{ value }}</dd>
              </div>
            </dl>
            <p
              v-if="selected.remark"
              class="mt-3 break-words text-sm text-muted-foreground"
            >
              {{ selected.remark }}
            </p>
            <h3 class="mb-1 mt-6 font-semibold">
              {{ title('steps') }} ({{ selected.items.length }})
            </h3>
            <StepGrid
              :key="selected.ruleId"
              :kind="kind"
              :steps="selected.items"
              :warehouse-id="selected.warehouseId"
              :catalog="catalog"
              :editable="false"
            />
            <p class="mt-3 text-xs text-muted-foreground">
              {{ selected.updateName || selected.createName }} ·
              {{ selected.updateTime || selected.createTime }}
            </p>
          </template>
          <p
            v-else-if="!loading"
            class="py-16 text-center text-muted-foreground"
          >
            {{ title(can('GetById') ? 'choose' : 'noAccess') }}
          </p>
        </section>
      </div>
    </div>
    <TrialDrawer
      v-if="trial"
      v-bind="trial"
      :kind="kind"
      @closed="trial = undefined"
    />
  </Page>
</template>
