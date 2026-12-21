<script setup lang="ts">
import type { Section } from '../analysis-fields';

import type {
  AnalysisResult,
  AnalysisRow,
  Filters,
  View,
} from '#/api/analysis/shared/query/model';
import type { BaseOption } from '#/api/basedata/shared/options/model';

import { computed, onScopeDispose, ref, shallowRef, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import { Page, useVbenDrawer } from '@vben/common-ui';
import { RotateCw } from '@vben/icons';

import { queryFormOptions, useVbenForm } from '@joeable/core/adapter/form';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { useTableActions } from '@joeable/core/hooks/use-table-actions';
import { $t } from '@joeable/core/locales';
import { JoeTableAction, useJoeDict } from '@joeable/ui';
import { Alert, Button, Empty, Pagination, Spin, Tabs } from 'antdv-next';
import dayjs from 'dayjs';

import { queryAnalysis } from '#/api/analysis/shared/query';
import { getBaseOptions } from '#/api/basedata/shared/options';
import Chart from '#/components/analysis/analysis-chart.vue';
import Grid from '#/components/analysis/analysis-grid.vue';
import {
  buckets,
  comparison,
  format,
  normalize,
  reportQuery,
  t,
} from '#/components/analysis/analysis-metrics';
import Trend from '#/components/analysis/analysis-trend.vue';
import {
  pageSize,
  useAnalysisStatistics,
} from '#/hooks/use-analysis-statistics';

import {
  columns,
  endpoint,
  panels,
  permission,
  schema,
  tabs,
} from '../analysis-fields';

const { module } = defineProps<{ module: Section }>();
const { hasPermission, currentRights } = useSysRights();
const rates = module === 'cost' ? useJoeDict('COST_RATE_CODE') : undefined;
const zones = module === 'bin' ? useJoeDict('WARE_ZONE_TYPE') : undefined;
const { maxVisible } = useTableActions('view');
const router = useRouter();
const route = useRoute();
const options = shallowRef<BaseOption[]>([]);
const optionError = ref(false);
const permitted = computed(() =>
  tabs[module].filter((k) =>
    hasPermission(permission(module, endpoint(module, k))),
  ),
);
const tab = ref(permitted.value[0] ?? '');
const ids = ref<string[]>([]);
const filters = ref<Filters>({});
const group = ref('WAREHOUSE');
const interval = ref('DAY');
const pages = ref<Record<string, number>>({});
const currentPanels = computed(() =>
  panels(module, tab.value, group.value, interval.value, hasPermission),
);
const { results, load, refresh, clear, cutoff } = useAnalysisStatistics(
  module,
  () => ({
    ids: ids.value,
    filters: filters.value,
    panels: currentPanels.value,
  }),
);
const fields = () =>
  schema(
    module,
    tab.value,
    hasPermission('Ecwms:BaseData:Customer:Options'),
  ).map((field) =>
    field.fieldName === 'ids'
      ? {
          ...field,
          defaultValue: ids.value,
          componentProps: { ...field.componentProps, options: options.value },
        }
      : field,
  );
const [Form, form] = useVbenForm({
  ...queryFormOptions,
  schema: fields(),
  handleSubmit: apply,
  async handleReset() {
    await form.resetForm();
    await form.submitForm();
  },
});
function apply(values: Record<string, unknown>) {
  const {
    ids: selection,
    interval: span,
    group: dimension,
    quick,
    ...raw
  } = values;
  if (!Array.isArray(selection) || selection.length === 0) return;
  ids.value = [...new Set<string>(selection)];
  group.value = String(dimension ?? 'WAREHOUSE');
  interval.value = String(span ?? 'DAY').toUpperCase();
  if (raw.period !== 'CUSTOM' && module !== 'cost') delete raw.dates;
  if (raw.period === 'complete') delete raw.period;
  if (module === 'cost' && Array.isArray(raw.dates)) {
    raw.dates = [
      dayjs(raw.dates[0]).startOf('month').format('YYYY-MM-DD'),
      dayjs(raw.dates[1]).endOf('month').format('YYYY-MM-DD'),
    ];
  }
  if (quick === 'unsold') raw.unsold = true;
  if (typeof quick === 'string' && quick.startsWith('over'))
    raw.minDays = Number(quick.slice(4));
  if (ids.value.length !== 1) delete raw.wareZoneId;
  filters.value = normalize(raw);
  pages.value = {};
  void refresh();
}
let optionRequest: AbortController | undefined;
async function initialize() {
  optionRequest?.abort();
  const controller = new AbortController();
  optionRequest = controller;
  clear();
  options.value = [];
  ids.value = [];
  optionError.value = false;
  if (!hasPermission('Ecwms:BaseData:Warehouse:Options')) return;
  try {
    const rows: BaseOption[] = [];
    for (let page = 1; ; page++) {
      const data = await getBaseOptions(
        'warehouse',
        { page, pageSize: 100 },
        controller.signal,
      );
      if (controller.signal.aborted) return;
      rows.push(...(data.items ?? []).filter((i) => i.enabled));
      if (!data.items?.length || page * 100 >= data.total) break;
    }
    options.value = rows;
    const first =
      rows.find((r) => r.value === route.query.warehouseId) ?? rows[0];
    if (first) {
      ids.value = [first.value];
      form.setState({ schema: fields() });
      await form.setValues({ ids: ids.value });
      if (!controller.signal.aborted) await form.submitForm();
    }
  } catch {
    if (!controller.signal.aborted) optionError.value = true;
  }
}
watch(
  [
    () => currentRights.value?.sysRightsId,
    () =>
      route.path === `/analysis/${module}`
        ? route.query.warehouseId
        : undefined,
  ],
  () => {
    if (route.path === `/analysis/${module}`) void initialize();
  },
  { immediate: true },
);
async function switchTab(key: string) {
  if (tab.value === key) return;
  clear();
  const values = await form.getValues();
  tab.value = key;
  form.setState({ schema: fields() });
  await form.resetForm();
  await form.setValues(
    module === 'stock' || module === 'bin'
      ? {
          ids: ids.value,
          entrusterId: filters.value.entrusterId,
          ...(module === 'stock'
            ? {
                sku: filters.value.sku,
                shipperId: filters.value.shipperId,
                qcStatus: filters.value.qcStatus,
                period: key === 'turnover' ? 'complete' : 'MONTH',
                group: key === 'expiry' ? 'STATUS' : 'WAREHOUSE',
              }
            : {
                wareZoneType: filters.value.wareZoneType,
                wareZoneId: filters.value.wareZoneId,
              }),
        }
      : values,
  );
  await form.submitForm();
}
const metadata = (id: string) =>
  Object.values(results[id] ?? {}).find((section) => section.data)?.data;
const restricted = (id: string) =>
  Object.values(results[id] ?? {}).some((section) => section.data?.restricted);
const hasActions = (view: View) =>
  module === 'stock' && ['aging', 'expiry', 'turnover'].includes(view);
const cardKeys = {
  operation: ['receipts', 'shipments', 'inbound', 'outbound'],
  stock: ['products', 'stockQty', 'availableQty', 'frozenQty'],
  bin: ['bins', 'occupied', 'free', 'share'],
  cost: ['income', 'expense', 'difference', 'pending'],
};
function display(data: AnalysisResult, view: View): AnalysisRow[] {
  const rows = data.items.filter((row) => !row.previous);
  if (module === 'operation' && view === 'overview') {
    // 上期存在而本期没有发生的环节，也需要展示降幅。
    for (const prior of data.items.filter((row) => row.previous)) {
      if (
        rows.some((row) => row.node === prior.node && row.unit === prior.unit)
      )
        continue;
      rows.push({
        node: prior.node,
        unit: prior.unit,
        unitName: prior.unitName,
        unitNameEn: prior.unitNameEn,
        amount: 0,
        jobs: 0,
        actions: 0,
        lines: 0,
        products: 0,
        loads: 0,
      });
    }
  }
  return rows.map((row) => {
    const prev = data.items.find(
      (p) => p.previous && p.node === row.node && p.unit === row.unit,
    );
    const total = results[data.warehouseId]?.overview?.data?.items.find(
      (p) => p.unit === row.unit,
    );
    let label = row.label;
    if (label === 'ALL') label = data.warehouseName;
    if (view === 'expiry' && group.value === 'STATUS')
      label = t(label === 'TODAY' ? 'dueToday' : (label ?? 'UNKNOWN'));
    if (label && tab.value === 'RATE' && view === 'page')
      label = rates?.getLabel(label) ?? label;
    if (module === 'cost' && tab.value === 'STATUS' && view === 'page')
      label = t(`status${label}`);
    let share = row.share;
    if (module === 'cost')
      share =
        Number(total?.income) > 0 && Number(row.income) >= 0
          ? (Number(row.income) * 100) / Number(total?.income)
          : undefined;
    return {
      ...row,
      status: row.label,
      label,
      warehouseName: data.warehouseName,
      free: Number(row.bins) - Number(row.occupied),
      zoneName: row.zoneType
        ? zones?.getLabel(String(row.zoneType))
        : undefined,
      compare:
        row.missingMeasure || prev?.missingMeasure
          ? t('missing')
          : comparison(Number(row.amount), Number(prev?.amount ?? 0)),
      share,
    };
  });
}
function overview(data: AnalysisResult): AnalysisRow[] {
  const rows = display(data, 'overview');
  if (module !== 'operation') return rows;
  return [...new Set(rows.map((row) => row.unit))].map((unit) => {
    const receive = rows.find((r) => r.unit === unit && r.node === 'RECEIVE');
    const send = rows.find((r) => r.unit === unit && r.node === 'LOAD');
    const comparisons = (node: string, current?: AnalysisRow) => {
      const previous = data.items.find(
        (p) => p.previous && p.unit === unit && p.node === node,
      );
      return comparison(
        Number(current?.jobs ?? 0),
        Number(previous?.jobs ?? 0),
      );
    };
    return {
      unit,
      receiptsChange: comparisons('RECEIVE', receive),
      shipmentsChange: comparisons('LOAD', send),
      inboundChange: receive?.compare ?? t('noChange'),
      outboundChange: send?.compare ?? t('noChange'),
      unitName: receive?.unitName ?? send?.unitName,
      unitNameEn: receive?.unitNameEn ?? send?.unitNameEn,
      receipts: receive?.jobs ?? 0,
      shipments: send?.jobs ?? 0,
      inbound: receive?.amount ?? 0,
      outbound: send?.amount ?? 0,
      missingMeasure: receive?.missingMeasure || send?.missingMeasure,
    };
  });
}
function chartData(view: View, rows: AnalysisRow[]) {
  const result = [];
  for (const unit of new Set(rows.map((r) => r.unit))) {
    const selected = rows.filter((r) => r.unit === unit);
    if (view === 'aging' && group.value === 'WAREHOUSE') {
      result.push({
        fields: ['stockQty'],
        rows: buckets.map((key) => ({
          label: t(key),
          unit,
          stockQty: selected[0]?.[key],
        })),
      });
      continue;
    }
    let keys = ['stockQty'];
    if (module === 'cost') keys = ['income', 'expense', 'difference'];
    else if (module === 'operation')
      keys =
        view === 'overview'
          ? ['amount']
          : [String(filters.value.sort ?? 'inbound').toLowerCase()];
    else if (module === 'bin') keys = ['share'];
    else if (view === 'aging') keys = ['oldQty'];
    const shown = selected.slice(
      0,
      view === 'trend' || group.value === 'EXPIRY' ? selected.length : 10,
    );
    result.push({
      fields: keys,
      rows: shown.map((r) => ({
        ...r,
        label: module === 'operation' && r.node ? t(r.node) : r.label,
      })),
    });
  }
  return result;
}
function changePage(id: string, key: View, page: number) {
  pages.value[id + key] = page;
  void load(id, key, page);
}
const curve = shallowRef<AnalysisResult>();
let curveRequest: AbortController | undefined;
const [Drawer, drawer] = useVbenDrawer({
  class: 'w-full sm:w-[750px]',
  title: t('curve'),
  footer: false,
  onClosed() {
    curveRequest?.abort();
    curve.value = undefined;
  },
});
async function showCurve(data: AnalysisResult, row: AnalysisRow) {
  curveRequest?.abort();
  curveRequest = new AbortController();
  const signal = curveRequest.signal;
  curve.value = undefined;
  drawer.open();
  try {
    const result = await queryAnalysis(
      'stock',
      'trend',
      { ...reportQuery(data, filters.value, row), unit: row.unit },
      signal,
    );
    if (!signal.aborted) curve.value = result;
  } catch {
    if (!signal.aborted) drawer.close();
  }
}
function drill(data: AnalysisResult, row: AnalysisRow, report: string) {
  if (!hasPermission(`Ecwms:Stock:${report}:Page`)) return;
  const query = reportQuery(data, filters.value, row);
  if (report === 'Expiry') {
    if (group.value === 'STATUS' && row.status)
      query.expiryStatus = String(row.status);
    if (group.value === 'EXPIRY' && row.label) query.exactExpiry = row.label;
    if (['CLIENT', 'PRODUCT'].includes(group.value))
      query.expiryStatus = 'WARNING';
  }
  void router.push({ path: `/stock/${report.toLowerCase()}`, query });
}
function actions(data: AnalysisResult, row: AnalysisRow) {
  const names =
    tab.value === 'turnover'
      ? ['Balance', 'Outbound']
      : [tab.value === 'aging' ? 'Aging' : 'Expiry'];
  const links = names
    .filter((name) => hasPermission(`Ecwms:Stock:${name}:Page`))
    .map((name) => ({
      key: name,
      text: t(name),
      onClick: () => drill(data, row, name),
    }));
  if (tab.value === 'turnover' && hasPermission(permission('stock', 'trend')))
    links.unshift({
      key: 'curve',
      text: t('curve'),
      onClick: () => {
        void showCurve(data, row);
      },
    });
  return links;
}
onScopeDispose(() => {
  optionRequest?.abort();
  curveRequest?.abort();
});
</script>
<template>
  <Page>
    <div class="space-y-3">
      <section class="card-box @container px-4 py-3">
        <div class="mb-3 flex flex-wrap items-center justify-between gap-2">
          <h1 class="text-lg font-semibold">{{ t(module) }}</h1>
          <Button type="text" @click="form.submitForm()">
            <RotateCw class="size-4" />{{ t('refresh') }}
          </Button>
        </div>
        <Form />
        <Tabs
          :items="
            permitted.map((key) => ({
              key,
              label: t(key === 'turnover' ? 'turnoverTab' : key),
            }))
          "
          :active-key="tab"
          @change="switchTab(String($event))"
        />
        <Button v-if="optionError" @click="initialize">{{ t('retry') }}</Button>
        <p v-else-if="!ids.length" class="text-muted-foreground">
          {{ t('select') }}
        </p>
      </section>
      <div
        class="grid items-start gap-4"
        :class="ids.length > 1 ? 'xl:grid-cols-2' : ''"
      >
        <div v-for="id in ids" :key="id" class="min-w-0 space-y-3">
          <div class="flex flex-wrap items-center gap-3 px-1">
            <h2 class="font-semibold">
              {{
                metadata(id)?.warehouseName ??
                options.find((o) => o.value === id)?.label
              }}
            </h2>
            <span v-if="metadata(id)" class="text-muted-foreground text-xs">
              {{ metadata(id)?.timeZone }} · {{ metadata(id)?.startDate }} –
              {{ metadata(id)?.endDate }} · {{ t('updated') }}
              {{ new Date(Number(cutoff)).toLocaleTimeString() }}
            </span>
          </div>
          <Alert v-if="restricted(id)" type="warning" :title="t('blind')" />
          <template v-else>
            <section
              v-for="{ view } in currentPanels"
              :key="view"
              class="card-box min-w-0 space-y-3 p-4"
            >
              <h3 class="font-semibold">
                {{
                  t(
                    view === 'page' || view === 'details'
                      ? tab
                      : view === 'trend'
                        ? `${module}Trend`
                        : view,
                  )
                }}
              </h3>
              <Spin v-if="results[id]?.[view]?.loading" />
              <Button
                v-else-if="results[id]?.[view]?.failed"
                @click="load(id, view, pages[id + view])"
              >
                {{ t('retry') }}
              </Button>
              <template
                v-for="data in [results[id]?.[view]?.data]"
                :key="data?.cutoff"
              >
                <template v-if="data">
                  <Empty v-if="!data.items.length" :description="t('empty')" />
                  <template v-else>
                    <div v-if="view === 'overview'" class="space-y-2">
                      <div
                        v-for="row in overview(data)"
                        :key="row.unit"
                        class="grid grid-cols-2 gap-3 xl:grid-cols-4"
                      >
                        <div
                          v-for="(key, n) in cardKeys[module]"
                          :key="key"
                          class="bg-muted/60 rounded-lg p-4"
                        >
                          <p class="text-muted-foreground text-sm">
                            {{ t(key)
                            }}<template v-if="row.unit">
                              · {{ format(row, 'unit') }}
                            </template>
                          </p>
                          <strong
                            class="mt-2 block break-all text-xl tabular-nums"
                            :class="
                              [
                                'text-blue-500',
                                'text-orange-500',
                                'text-emerald-500',
                                'text-primary',
                              ][n]
                            "
                          >
                            {{ format(row, key) }}
                          </strong>
                          <p
                            v-if="module === 'operation'"
                            class="text-muted-foreground mt-1 text-xs"
                          >
                            {{ t('change') }} · {{ row[`${key}Change`] }}
                          </p>
                        </div>
                      </div>
                    </div>
                    <Trend
                      v-if="view === 'trend' && module !== 'cost'"
                      :data="data"
                      :inventory="module === 'stock'"
                      :group="interval"
                      :metric="String(filters.metric ?? 'QUANTITY')"
                      :client="String(filters.entrusterId ?? '') || undefined"
                    />
                    <template v-else>
                      <template
                        v-if="
                          ((view === 'page' ||
                            view === 'trend' ||
                            view === 'aging' ||
                            view === 'expiry' ||
                            (view === 'overview' && module === 'operation')) &&
                            tab !== 'WAREHOUSE') ||
                          (module === 'operation' && view === 'overview') ||
                          (module === 'cost' && view === 'trend')
                        "
                      >
                        <Chart
                          v-for="(series, i) in chartData(
                            view,
                            display(data, view),
                          )"
                          :key="i"
                          :rows="series.rows"
                          :fields="series.fields"
                          :bars="view !== 'trend'"
                          @point="
                            (row) =>
                              view === 'expiry' && drill(data, row, 'Expiry')
                          "
                        />
                      </template>
                      <Grid
                        v-if="
                          view !== 'overview' ||
                          module === 'stock' ||
                          module === 'operation'
                        "
                        :rows="display(data, view)"
                        :fields="columns(module, view, tab, group)"
                        :actions="hasActions(view)"
                      >
                        <template #default="{ row }">
                          <JoeTableAction
                            :actions="actions(data, row)"
                            :has-permission="hasPermission"
                            :max-visible="maxVisible"
                            :more-text="$t('common.action.more')"
                          />
                        </template>
                      </Grid>
                      <Pagination
                        v-if="
                          data.total > pageSize(view) &&
                          [
                            'page',
                            'details',
                            'turnover',
                            'aging',
                            'expiry',
                          ].includes(view)
                        "
                        :total="Number(data.total)"
                        :page-size="pageSize(view)"
                        :current="pages[id + view] ?? 1"
                        :show-size-changer="false"
                        size="small"
                        @change="(page) => changePage(id, view, page)"
                      />
                    </template>
                  </template>
                </template>
              </template>
            </section>
          </template>
        </div>
      </div>
    </div>
    <Drawer>
      <Alert
        v-if="curve?.restricted"
        type="warning"
        :title="t('blind')"
      /><Trend v-else-if="curve" :data="curve" inventory /><Spin v-else />
    </Drawer>
  </Page>
</template>
