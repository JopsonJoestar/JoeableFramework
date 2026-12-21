<script lang="ts" setup>
import type { AnalysisRow, View } from '#/api/analysis/shared/query/model';

import { computed, ref, watch } from 'vue';
import { RouterLink, useRouter } from 'vue-router';

import { Page, VbenAvatar } from '@vben/common-ui';
import { ChevronRight, IconifyIcon, RotateCw } from '@vben/icons';
import { $te } from '@vben/locales';
import { useAccessStore, useUserStore } from '@vben/stores';

import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { coreRouteNames } from '@joeable/core/router/routes';
import { Button, Select, Spin } from 'antdv-next';

import { getBaseOptions } from '#/api/basedata/shared/options';
import {
  choices,
  format,
  metrics,
  reportQuery,
  t,
} from '#/components/analysis/analysis-metrics';
import Trend from '#/components/analysis/analysis-trend.vue';
import { WarehouseSelect } from '#/components/basedata';
import { useAnalysisStatistics } from '#/hooks/use-analysis-statistics';

import { workspaceGroups } from './workspace-shortcuts';

const users = useUserStore();
const user = computed(() => users.userInfo);
const access = useAccessStore();
const router = useRouter();
const groups = computed(() =>
  workspaceGroups(access.accessMenus, (path) => {
    const route = router.resolve(path);
    return (
      !!route.name &&
      route.name !== 'Workspace' &&
      !coreRouteNames.includes(route.name) &&
      !route.matched.at(-1)?.redirect &&
      !route.meta.hideInMenu
    );
  }),
);
const shortcuts = new Map([
  ['/ops/sys-dict', 'ecwms.workspace.openDicts'],
  ['/ops/sys-res', 'ecwms.workspace.openResources'],
  ['/rights/sys-org', 'ecwms.workspace.openOrgs'],
  ['/rights/sys-role', 'ecwms.workspace.openRoles'],
  ['/rights/sys-user', 'ecwms.workspace.openUsers'],
]);
function menuTitle(name: string) {
  return $te(name) ? $t(name) : name;
}

const { currentRights, hasPermission } = useSysRights();
const warehouse = ref('');
const all = ref(false);
const metric = ref('QUANTITY');
const period = ref('WEEK');
const error = ref(false);
const priority = [
  '/locin/order',
  '/locin/job',
  '/stock/item',
  '/locout/order',
  '/locout/job',
  '/locout/load',
  '/locner/move',
  '/locner/count',
  '/locner/frozen',
  '/locout/wave',
  '/locout/review',
  '/stock/snapshot',
  '/stock/balance',
  '/stock/expiry',
  '/cost/calculate',
  '/cost/bill',
];
const visibleGroups = computed(() => {
  if (all.value) return groups.value;
  const items = groups.value.flatMap((g) => g.items);
  const top = priority.flatMap((path) => items.filter((i) => i.path === path));
  return [
    {
      name: '',
      items: [...top, ...items.filter((i) => !top.includes(i))].slice(0, 8),
    },
  ];
});
const cardTypes = ['RECEIVE', 'LOAD', 'STOCK', 'BIN'];
const icons = ['package-plus', 'truck', 'boxes', 'warehouse'];
const links = [
  '/stock/inbound',
  '/stock/outbound',
  '/stock/item',
  '/analysis/bin',
];
const cardPermissions = [
  'Stock:Inbound:Totals',
  'Stock:Outbound:Totals',
  'Stock:Item:Totals',
  'Stock:Item:Totals',
];
const { results, refresh, cutoff, load, clear } = useAnalysisStatistics(
  'workspace',
  () => ({
    ids: warehouse.value ? [warehouse.value] : [],
    filters: {},
    panels: [
      { view: 'pending' },
      { view: 'overview' },
      { view: 'alerts' },
      { view: 'trend', params: { period: period.value, metric: metric.value } },
    ],
  }),
);
const panels = computed(() => results[warehouse.value] ?? {});
const meta = computed(
  () => Object.values(panels.value).find((v) => v.data)?.data,
);
const blind = computed(() =>
  Object.values(panels.value).some((v) => v.data?.restricted),
);
const cards = computed(() =>
  cardTypes.flatMap((node, index) => {
    if (!hasPermission(`Ecwms:${cardPermissions[index]}`)) return [];
    const rows = (panels.value.overview?.data?.items ?? []).filter(
      (row) => row.node === node,
    );
    if (node === 'BIN' && rows.length === 0) return [];
    return [
      {
        node,
        index,
        rows,
        main: rows.filter((r) => !r.metric || r.metric === 'QUANTITY'),
      },
    ];
  }),
);
const expire = ['EXPIRED', 'TODAY', 'WARNING', 'UNKNOWN'];
const alerts = computed(() => {
  const data = panels.value.alerts?.data;
  if (!data) return {};
  const flags = { ...data.pending };
  if (!blind.value && hasPermission('Ecwms:Stock:Expiry:Totals')) {
    for (const k of expire)
      flags[k] = data.items
        .filter((row) => row.label === k)
        .reduce((n, r) => n + Number(r.origins), 0);
  }
  return flags;
});
const preference = computed(
  () =>
    `ecwms.warehouse.${currentRights.value?.sysUserId}.${currentRights.value?.sysRightsId}`,
);
const allowed = computed(
  () => !!user.value && hasPermission('Ecwms:BaseData:Warehouse:Options'),
);
const attempt = ref(0);
watch(
  [preference, allowed, attempt, () => access.accessCodes],
  async (_, __, cleanup) => {
    clear();
    warehouse.value = '';
    error.value = false;
    if (!allowed.value) return;
    const controller = new AbortController();
    cleanup(() => controller.abort());
    const saved = localStorage.getItem(preference.value);
    try {
      if (saved) {
        const match = await getBaseOptions(
          'warehouse',
          { value: saved, page: 1, pageSize: 1 },
          controller.signal,
        );
        if (
          match.items?.some((r) => r.value === saved && r.enabled) &&
          !controller.signal.aborted
        ) {
          choose(saved);
          return;
        }
      }
      for (let page = 1; !controller.signal.aborted; page++) {
        const data = await getBaseOptions(
          'warehouse',
          { page, pageSize: 30 },
          controller.signal,
        );
        if (controller.signal.aborted) return;
        const first = data.items?.find((i) => i.enabled);
        if (first) {
          choose(first.value);
          return;
        }
        if (!data.items?.length || page * 30 >= data.total) return;
      }
    } catch {
      if (!controller.signal.aborted) error.value = true;
    }
  },
  { immediate: true },
);
function choose(id?: string) {
  if (!id || id === warehouse.value) return;
  warehouse.value = id;
  localStorage.setItem(preference.value, id);
  void refresh();
}
function retry(key: View) {
  void load(
    warehouse.value,
    key,
    1,
    key === 'trend' ? { period: period.value, metric: metric.value } : {},
  );
}
function openCard(index: number) {
  const data = panels.value.overview?.data;
  const path = links[index];
  if (
    !data ||
    !path ||
    !groups.value.some((g) => g.items.some((i) => i.path === path))
  )
    return;
  void router.push({
    path,
    query: index < 2 ? reportQuery(data, {}) : { warehouseId: warehouse.value },
  });
}
function openStage(stage: string) {
  let path = '/locout/job';
  if (expire.includes(stage)) path = '/stock/expiry';
  else if (['PUTAWAY', 'RECEIVE'].includes(stage)) path = '/locin/job';
  else if (stage === 'MOVE') path = '/locner/move';
  else if (['DIFFERENCE', 'FIRST', 'RECOUNT'].includes(stage))
    path = '/locner/count';
  if (!groups.value.some((g) => g.items.some((i) => i.path === path))) return;
  void router.push({
    path,
    query: {
      warehouseId: warehouse.value,
      ...(expire.includes(stage)
        ? { expiryStatus: stage, cutoff: cutoff.value }
        : { pending: stage }),
    },
  });
}
function headline(row: AnalysisRow) {
  switch (row.node) {
    case 'STOCK': {
      return `${row.totalProducts ?? row.products} SKU`;
    }
    case 'BIN': {
      return format(row, 'share');
    }
    default: {
      return `${row.totalJobs ?? row.jobs} ${t('jobs')}`;
    }
  }
}
</script>
<template>
  <Page>
    <div class="mx-auto max-w-[1760px] space-y-4">
      <section
        v-if="user"
        class="card-box flex flex-wrap items-center justify-between gap-4 p-5"
      >
        <div class="flex items-center gap-4">
          <VbenAvatar :src="user.avatar" :alt="user.realName" :size="46" />
          <div>
            <h1 class="text-lg font-semibold">{{ user.realName }}</h1>
            <p class="text-muted-foreground mt-1 text-sm">
              {{ user.sysOrgName }} · {{ user.sysRoleName }}
            </p>
          </div>
        </div>
        <div v-if="allowed" class="flex flex-wrap items-center gap-3">
          <span class="text-muted-foreground text-xs" v-if="meta">
            {{ meta.today }} · {{ meta.timeZone }}<br />{{ t('updated') }}
            {{ new Date(Number(cutoff)).toLocaleTimeString() }}
          </span>
          <WarehouseSelect
            class="w-56"
            :allow-clear="false"
            :value="warehouse || undefined"
            :placeholder="t('warehouse')"
            @change="choose"
          />
          <Button v-if="error" @click="attempt++">{{ t('retry') }}</Button>
          <Button v-else :disabled="!warehouse" @click="refresh">
            <RotateCw class="size-4" />{{ t('refresh') }}
          </Button>
        </div>
      </section>
      <template v-if="warehouse">
        <p v-if="blind" class="bg-muted text-muted-foreground rounded-lg p-4">
          {{ t('blind') }}
        </p>
        <template v-if="!blind">
          <Spin v-if="panels.overview?.loading" />
          <Button
            v-else-if="panels.overview?.failed"
            @click="retry('overview')"
          >
            {{ t('retry') }}
          </Button>
          <div
            v-else-if="panels.overview?.data && cards.length"
            class="grid gap-4 sm:grid-cols-2 xl:grid-cols-4"
          >
            <section
              v-for="card in cards"
              :key="card.node"
              class="card-box min-w-0 p-5"
            >
              <button
                class="flex w-full items-center justify-between gap-3 text-start font-medium"
                @click="openCard(card.index)"
              >
                {{ t(`today${card.node}`)
                }}<IconifyIcon
                  :icon="`lucide:${icons[card.index]}`"
                  class="size-6"
                  :class="[
                    [
                      'text-blue-500',
                      'text-orange-500',
                      'text-primary',
                      'text-emerald-500',
                    ][card.index],
                  ]"
                />
              </button>
              <p class="my-2 text-2xl font-semibold tabular-nums">
                {{ card.main[0] ? headline(card.main[0]) : '0' }}
              </p>
              <p
                v-for="row in card.main.slice(0, 2)"
                :key="row.unit"
                class="text-muted-foreground text-sm"
              >
                <template v-if="card.node === 'BIN'">
                  {{ row.occupied }} / {{ row.bins }} {{ t('bins') }}
                </template>
                <template v-else>
                  {{
                    format(row, card.node === 'STOCK' ? 'stockQty' : 'amount')
                  }}
                  {{ format(row, 'unit') }}
                </template>
              </p>
              <details
                v-if="card.rows.length && card.node !== 'BIN'"
                class="mt-2 text-sm"
              >
                <summary class="text-primary cursor-pointer">
                  {{ t('detail') }}
                </summary>
                <div
                  v-for="(row, n) in card.rows"
                  :key="n"
                  class="border-border mt-2 border-t pt-2"
                >
                  <p v-if="row.metric">
                    {{ t(row.metric) }} · {{ format(row, 'amount') }}
                    {{ format(row, 'unit') }}
                  </p>
                  <template v-if="row.metric === 'QUANTITY' || !row.metric">
                    <div
                      v-for="field in card.node === 'STOCK'
                        ? [
                            'products',
                            'availableQty',
                            'receivingQty',
                            'usedQty',
                            'frozenQty',
                          ]
                        : card.node === 'LOAD'
                          ? ['jobs', 'loads']
                          : ['jobs', 'products']"
                      :key="field"
                      class="flex justify-between gap-2"
                    >
                      <span>{{ t(field) }}</span>
                      <span>
                        {{ format(row, field) }}
                        {{ field.endsWith('Qty') ? format(row, 'unit') : '' }}
                      </span>
                    </div>
                  </template>
                </div>
              </details>
            </section>
          </div>
        </template>
        <section
          v-if="
            panels.pending?.failed ||
            Object.keys(panels.pending?.data?.pending ?? {}).length
          "
          class="card-box p-5"
        >
          <h2 class="mb-3 font-semibold">{{ t('tasks') }}</h2>
          <Button v-if="panels.pending?.failed" @click="retry('pending')">
            {{ t('retry') }}
          </Button>
          <div class="flex flex-wrap gap-3">
            <button
              v-for="(count, stage) in panels.pending?.data?.pending"
              :key="stage"
              class="bg-muted hover:text-primary flex grow items-center justify-between gap-4 rounded-md px-4 py-3 text-sm"
              @click="openStage(String(stage))"
            >
              {{ t(`task${stage}`) }}
              <strong class="text-primary text-lg">{{ count }}</strong>
            </button>
          </div>
        </section>
        <div class="flex flex-wrap gap-4">
          <section
            v-if="
              !blind &&
              ['Inbound', 'Outbound'].some((k) =>
                hasPermission(`Ecwms:Stock:${k}:Totals`),
              )
            "
            class="card-box min-w-0 flex-[2_1_560px] p-5"
          >
            <div class="mb-3 flex flex-wrap items-center gap-3">
              <h2 class="me-auto font-semibold">{{ t('trend') }}</h2>
              <Select
                class="min-w-28"
                v-model:value="period"
                :options="choices(['WEEK', 'RECENT'])"
                @change="retry('trend')"
              />
              <Select
                class="min-w-28"
                v-model:value="metric"
                :options="choices(metrics)"
                @change="retry('trend')"
              />
            </div>
            <Spin v-if="panels.trend?.loading" /><Button
              v-else-if="panels.trend?.failed"
              @click="retry('trend')"
            >
              {{ t('retry') }}
            </Button>
            <Trend
              v-else-if="panels.trend?.data"
              :data="panels.trend.data"
              :metric="metric"
              workspace
            />
          </section>
          <section
            v-if="panels.alerts?.failed || Object.keys(alerts).length"
            class="card-box min-w-0 flex-[1_1_280px] p-5"
          >
            <h2 class="mb-3 font-semibold">{{ t('alerts') }}</h2>
            <Button v-if="panels.alerts?.failed" @click="retry('alerts')">
              {{ t('retry') }}
            </Button>
            <button
              v-for="(count, stage) in alerts"
              :key="stage"
              class="hover:bg-muted flex w-full items-center justify-between gap-4 rounded-md py-2.5 text-sm"
              @click="openStage(String(stage))"
            >
              <span class="flex items-center gap-3">
                <span
                  class="size-2 rounded-full"
                  :class="
                    ['EXPIRED', 'EXCEPTION'].includes(String(stage))
                      ? 'bg-red-500'
                      : stage === 'UNKNOWN'
                        ? 'bg-gray-400'
                        : stage === 'DIFFERENCE'
                          ? 'bg-blue-500'
                          : 'bg-orange-500'
                  "
                ></span>
                {{ t(`task${stage}`) }}
              </span>
              <strong>{{ count }}</strong>
            </button>
          </section>
        </div>
      </template>
      <div v-if="groups.length" class="flex items-center justify-between">
        <h2 class="font-semibold">{{ $t('ecwms.workspace.shortcuts') }}</h2>
        <Button type="link" @click="all = !all">
          {{ t(all ? 'less' : 'all') }}
        </Button>
      </div>
      <section v-for="group in visibleGroups" :key="group.name">
        <h2
          v-if="all"
          class="mb-3 flex items-center gap-2 text-base font-semibold"
        >
          <span class="bg-primary h-4 w-[3px] rounded-full"></span>
          {{
            group.name ? menuTitle(group.name) : $t('ecwms.workspace.shortcuts')
          }}
        </h2>
        <div class="grid grid-cols-1 gap-3 md:grid-cols-2 xl:grid-cols-4">
          <RouterLink
            v-for="item in group.items"
            :key="item.path"
            :to="{
              path: item.path,
              query: {
                ...item.query,
                ...(warehouse && priority.includes(item.path)
                  ? { warehouseId: warehouse, fromWorkspace: '1' }
                  : {}),
              },
            }"
            class="card-box group hover:border-primary/50 focus-visible:ring-primary flex min-w-0 items-center gap-4 p-5 transition-colors focus-visible:ring-2"
          >
            <span
              v-if="typeof item.icon === 'string' && item.icon"
              class="bg-primary/10 text-primary flex size-10 shrink-0 items-center justify-center rounded-lg"
            >
              <IconifyIcon :icon="item.icon" class="size-5" />
            </span>
            <span class="min-w-0 flex-1">
              <span
                class="group-hover:text-primary block break-words font-semibold"
              >
                {{ menuTitle(item.name) }}
              </span>
              <span
                v-if="shortcuts.has(item.path)"
                class="text-muted-foreground mt-1 block text-sm"
              >
                {{ $t(shortcuts.get(item.path) ?? '') }}
              </span>
            </span>
            <ChevronRight
              class="text-muted-foreground group-hover:text-primary size-4 shrink-0"
            />
          </RouterLink>
        </div>
      </section>
      <p
        v-if="groups.length === 0"
        class="text-muted-foreground py-10 text-center text-sm"
      >
        {{ $t('ecwms.workspace.noShortcuts') }}
      </p>
    </div>
  </Page>
</template>
