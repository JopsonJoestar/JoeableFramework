<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import type {
  Drill,
  Filters,
  Report,
  ReportResult,
  ReportRow,
  View,
} from '#/api/stock/shared/report/model';

import { computed, ref, shallowRef, watch } from 'vue';
import { useRouter } from 'vue-router';

import { RotateCw } from '@vben/icons';
import { usePreferences } from '@vben/preferences';

import { rangeQueryClass } from '@joeable/core/adapter/form';
import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { usePageQuery } from '@joeable/core/hooks/use-page-query';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { useTableActions } from '@joeable/core/hooks/use-table-actions';
import { $t } from '@joeable/core/locales';
import { formatDateTime } from '@joeable/core/utils/date-util';
import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { Button, Tag } from 'antdv-next';

import { queryReport } from '#/api/stock/shared/report';
import { label } from '#/components/stock/stock-label';

import { columns, schema, t, title } from '../stock-report-fields';
import {
  bands,
  defaultLimits,
  drillFilters,
  drillTarget,
  expiryStates,
  movements,
  periodReport,
  submitted,
  unit,
} from '../stock-report-filters';
import AgeChart from './stock-report-age-chart.vue';

const props = defineProps<{
  report: Report;
  trace?: Filters;
  initial?: Filters;
}>();
const emit = defineEmits<{ open: [drill: Drill] }>();
const { report, trace, initial } = props;
const router = useRouter();
const { isMobile } = usePreferences();
const { hasPermission } = useSysRights();
const { actionWidth, maxVisible } = useTableActions('single');
const details = ref(!!trace);
const adjustment = !!trace?.adjustment;
const result = shallowRef<ReportResult>();
const stats = shallowRef<ReportRow[]>([]);
const chartRows = shallowRef<ReportRow[]>([]);
const limits = shallowRef(defaultLimits);
const submittedParams = shallowRef<Filters>({});
const metric = computed(() =>
  String(submittedParams.value.metric ?? 'QUANTITY'),
);
const bucketLabels = computed(() => bands(limits.value));
const emptyHint = ref('');
const statusColors: Record<string, string> = {
  EXPIRED: 'red',
  TODAY: 'orange',
  WARNING: 'gold',
  NORMAL: 'green',
};
const statusFilter = ref<string>();
const summaryFields = computed(() =>
  report === 'Balance' && !adjustment
    ? movements
    : [
        'stockQty',
        'stockPiece',
        'stockNetWeight',
        'stockGrossWeight',
        'stockVolume',
      ],
);
const permitted = (key: string, kind: Report = report) =>
  hasPermission(`Ecwms:Stock:${kind}:${key}`);
let lastSubmission: object | undefined;
let cutoff: number | string | undefined = trace?.cutoff as
  | number
  | string
  | undefined;

function readSubmission() {
  if (trace) return trace;
  const current = grid.formApi.getLatestSubmissionValues();
  // Vben 每次提交都会保存新的查询对象。分页沿用同一对象，重新查询才更新截止时间。
  if (current !== lastSubmission) {
    lastSubmission = current;
    cutoff =
      initial && !result.value
        ? (initial.cutoff as number | string | undefined)
        : undefined;
    statusFilter.value = undefined;
  }
  return current;
}

const { gridClass, proxyConfig, loadingRows, failed } = usePageQuery<
  Record<string, unknown>,
  ReportRow
>(async (page, filters, signal) => {
  const params = trace ?? submitted(filters, report);
  if (params && initial && cutoff) {
    for (const key of [
      'qtyUnit',
      'pieceUnit',
      'volumeUnit',
      'weightUnit',
      'exactExpiry',
      'skuId',
      'entrusterId',
      'shipperId',
      'sku',
    ]) {
      if (initial[key] !== undefined) params[key] = initial[key];
    }
  }
  stats.value = [];
  chartRows.value = [];
  result.value = undefined;
  if (!params?.warehouseId) {
    emptyHint.value = params ? t('startHint') : t('limitError');
    return { items: [], total: 0 };
  }
  emptyHint.value = '';
  const request: Filters = {
    ...params,
    cutoff,
    expiryStatus: statusFilter.value ?? params.expiryStatus,
  };
  const rows = await queryReport(
    report,
    details.value ? 'details' : 'page',
    { ...request, page: page.currentPage, pageSize: page.pageSize },
    signal,
  );
  signal.throwIfAborted();
  const aggregate = (view: View) =>
    queryReport(
      report,
      view,
      { ...request, cutoff: rows.cutoff, page: 1, pageSize: 1 },
      signal,
    );
  const [summary, distribution] = await Promise.all([
    !adjustment && permitted('Totals') ? aggregate('totals') : undefined,
    report === 'Aging' && !details.value && permitted('Distribution')
      ? aggregate('distribution')
      : undefined,
  ]);
  signal.throwIfAborted();
  cutoff = rows.cutoff;
  submittedParams.value = request;
  if (report === 'Aging' && request.limits)
    limits.value = String(request.limits).split(',').map(Number);
  stats.value = summary?.items ?? [];
  chartRows.value = distribution?.items ?? [];
  result.value = rows;
  return rows;
});
const viewColumns = computed(() =>
  columns(
    report,
    details.value,
    adjustment,
    bucketLabels.value,
    actionWidth.value,
  ),
);
const [Grid, grid] = useVbenVxeGrid<ReportRow>({
  gridClass,
  formOptions: trace
    ? undefined
    : {
        schema: schema(report, hasPermission).map((field) => {
          if (!initial) return field;
          const name = field.fieldName;
          const value =
            name === 'period' && initial.startDate && initial.endDate
              ? [initial.startDate, initial.endDate]
              : initial[String(name)];
          return value === null || value === undefined
            ? field
            : {
                ...field,
                defaultValue: name === 'warningDays' ? Number(value) : value,
              };
        }),
        ...(periodReport(report) ? { wrapperClass: rangeQueryClass } : {}),
      },
  gridOptions: {
    height: 'auto',
    pagerConfig: {
      enabled: true,
      pageSize: 20,
      pagerCount: 5,
      pageSizes: [10, 20, 50, 100],
    },
    cellConfig: { height: 52 },
    rowConfig: { isHover: true },
    columns: viewColumns.value,
    toolbarConfig: { custom: true },
    proxyConfig: proxyConfig(readSubmission),
  },
});
watch(viewColumns, (next) => grid.setGridOptions({ columns: next }));
watch(loadingRows, (loading) => grid.setLoading(loading));
function switchView(detail: boolean) {
  if (detail === details.value) return;
  details.value = detail;
  void grid.reload();
}
function chooseState(state?: string) {
  statusFilter.value = state;
  void grid.formApi.setFieldValue('expiryStatus', state);
  void grid.reload();
}
function restore() {
  void grid.formApi.setValues(
    Object.fromEntries(defaultLimits.map((n, i) => [`limit${i}`, n])),
  );
}
function refresh() {
  if (!trace) cutoff = undefined;
  void grid.query();
}
function canDrill(field: string) {
  if (
    adjustment ||
    !(
      movements.includes(field) ||
      (!details.value && field.startsWith('bucket'))
    )
  )
    return false;
  const kind = drillTarget(report, field);
  return permitted('Page', kind) && permitted('Details', kind);
}
function open(row: ReportRow, field = '') {
  if (!result.value || loadingRows.value) return;
  const { target, filters } = drillFilters(
    report,
    row,
    submittedParams.value,
    result.value,
    field,
    details.value && report === 'Balance',
  );
  const hint = field.startsWith('bucket')
    ? bucketLabels.value[Number(field.slice(6))]
    : t(field || `${report}Details`);
  emit('open', {
    report: target,
    filters,
    title: [row.skuCode, row.skuName, hint].filter(Boolean).join(' · '),
  });
}
function actions(row: ReportRow) {
  const items: JoeTableActionItem[] = [];
  if (!details.value) {
    if (permitted('Details'))
      items.push({
        key: 'details',
        text: t('drill'),
        onClick: () => open(row),
      });
    return items;
  }
  function link(
    key: string,
    text: string,
    auth: string,
    path: string,
    query: Record<string, string | undefined>,
  ) {
    items.push({
      key,
      text,
      auth,
      onClick: () => {
        void router.push({ path, query });
      },
    });
  }
  if (row.stockOriginId)
    for (const tab of ['origins', 'events']) {
      link(
        tab,
        label(tab),
        `Ecwms:Stock:${tab === 'origins' ? 'Origin' : 'Event'}:Page`,
        '/stock/item',
        { tab, stockOriginId: row.stockOriginId, warehouseId: row.warehouseId },
      );
    }
  if (row.locoutJobId)
    link(
      'outJob',
      t('locoutJobNo'),
      'Ecwms:Locout:Job:GetById',
      '/locout/job',
      { locoutJobId: row.locoutJobId },
    );
  if (row.locoutOrderId)
    link(
      'outOrder',
      t('locoutOrderNo'),
      'Ecwms:Locout:Order:GetById',
      '/locout/order',
      { locoutOrderId: row.locoutOrderId },
    );
  if (row.locinJobId)
    link('inJob', label('showJob'), 'Ecwms:Locin:Job:GetById', '/locin/job', {
      locinJobId: row.locinJobId,
    });
  if (row.locinOrderId)
    link(
      'inOrder',
      label('showOrder'),
      'Ecwms:Locin:Order:GetById',
      '/locin/order',
      { locinOrderId: row.locinOrderId },
    );
  return items;
}
function amount(row: ReportRow, field: string) {
  const value = row[field as keyof ReportRow];
  return value === null || value === undefined
    ? '—'
    : `${value} ${unit(row, field, metric.value) ?? ''}`;
}
const cutoffTime = computed(() =>
  result.value
    ? new Date(Number(result.value.cutoff)).toLocaleString(undefined, {
        timeZone: result.value.timeZone,
      })
    : '',
);
</script>
<template>
  <div class="@container flex min-h-0 min-w-0 flex-1 flex-col gap-2">
    <div
      v-if="result"
      class="max-h-32 overflow-auto rounded-md bg-card px-4 py-2 text-sm"
    >
      <div
        class="flex flex-wrap items-center gap-x-4 gap-y-1 text-muted-foreground"
      >
        <strong class="text-foreground">{{
          result.startDate === result.endDate
            ? result.endDate
            : `${result.startDate} – ${result.endDate}`
        }}</strong>
        <span>{{ result.timeZone }} · {{ t('cutoff') }} {{ cutoffTime }}</span>
        <Tag v-if="stats.some((row) => row.missingMeasure)" color="gold">
          {{ t('missing') }}
        </Tag>
        <Tag v-if="stats.some((row) => row.inconsistent)" color="red">
          {{ t('inconsistent') }}
        </Tag>
      </div>
      <div
        v-for="(total, index) in stats"
        :key="index"
        class="flex min-w-max items-center gap-5 pt-1 tabular-nums"
      >
        <Tag
          v-if="total.expiryStatus"
          :color="statusColors[total.expiryStatus]"
        >
          {{ t(total.expiryStatus) }}
        </Tag>
        <strong v-else>{{ t('totals') }}</strong>
        <span v-for="field in summaryFields" :key="field">
          <span class="me-2 text-muted-foreground">{{
            title(field, report)
          }}</span>
          {{ amount(total, field) }}
        </span>
      </div>
    </div>
    <details
      v-if="chartRows.length"
      class="max-h-56 overflow-auto rounded-md bg-card px-4 py-1"
      :open="!isMobile"
    >
      <summary class="cursor-pointer font-medium">
        {{ t('distribution') }}
      </summary>
      <AgeChart
        v-for="(row, index) in chartRows"
        :key="index"
        :row="row"
        :labels="bucketLabels"
      />
    </details>
    <div class="min-h-0 flex-1">
      <Grid>
        <template #table-title>
          <div class="flex flex-wrap items-center gap-1">
            <template v-if="!trace">
              <Button
                :type="details ? 'text' : 'primary'"
                @click="switchView(false)"
              >
                {{ t('summary') }}
              </Button>
              <Button
                v-if="permitted('Details')"
                :type="details ? 'primary' : 'text'"
                @click="switchView(true)"
              >
                {{ t(`${report}Details`) }}
              </Button>
              <Button v-if="report === 'Aging'" type="link" @click="restore">
                {{ t('restore') }}
              </Button>
            </template>
            <template v-else>
              {{ t(adjustment ? 'roll' : `${report}Details`) }}
            </template>
          </div>
        </template>
        <template #toolbar-tools>
          <Button type="text" :title="t('manual')" @click="refresh">
            <template #icon><RotateCw class="size-4" /></template>
          </Button>
        </template>
        <template v-if="report === 'Expiry' && !trace" #toolbar-actions>
          <div class="flex flex-wrap gap-1">
            <Button
              v-for="state in ['', ...expiryStates]"
              :key="state"
              size="small"
              :type="
                (submittedParams.expiryStatus || '') === state
                  ? 'primary'
                  : 'default'
              "
              @click="chooseState(state)"
            >
              {{ t(state || 'all') }}
            </Button>
          </div>
        </template>
        <template #skuName="{ row }">
          <div class="truncate font-medium">{{ row.skuName }}</div>
          <div class="text-xs text-muted-foreground">
            {{ row.skuCode }}
            <Tag v-if="row.inconsistent" color="red" :title="t('inconsistent')">
              !
            </Tag>
            <Tag
              v-else-if="row.missingMeasure"
              color="gold"
              :title="t('missing')"
            >
              —
            </Tag>
          </div>
        </template>
        <template #dict="{ row, column }">
          <JoeDictTag
            :dict-code="
              column.field === 'qcStatus' ? 'QC_STATUS' : 'STOCK_STAGE'
            "
            :code="column.field === 'qcStatus' ? row.qcStatus : row.stockStage"
          />
        </template>
        <template #date="{ row, column }">
          {{
            formatDateTime(
              column.field === 'receiveTime'
                ? row.receiveTime
                : row.businessTime,
            )
          }}
        </template>
        <template #expiryStatus="{ row }">
          <Tag v-if="row.expiryStatus" :color="statusColors[row.expiryStatus]">
            {{ t(row.expiryStatus) }}
          </Tag>
        </template>
        <template #amount="{ row, column }">
          <button
            v-if="
              canDrill(column.field) &&
              row[column.field as keyof ReportRow] !== null &&
              row[column.field as keyof ReportRow] !== undefined
            "
            class="cursor-pointer tabular-nums text-primary hover:underline"
            @click="open(row, column.field)"
          >
            {{ amount(row, column.field) }}
          </button>
          <span v-else class="tabular-nums">{{
            amount(row, column.field)
          }}</span>
        </template>
        <template #actions="{ row }">
          <JoeTableAction
            :actions="actions(row)"
            :has-permission="hasPermission"
            :max-visible="maxVisible"
            :more-text="$t('common.action.more')"
            align="center"
          />
        </template>
        <template #empty>
          <Button v-if="failed" type="link" @click="grid.query()">
            {{ $t('common.message.retryHint') }}
          </Button>
          <span v-else-if="!loadingRows">
            {{ emptyHint || $t('common.message.noMatches') }}
            <span v-if="emptyHint === t('startHint') && periodReport(report)">
              · {{ t('monthHint') }}
            </span>
          </span>
        </template>
      </Grid>
    </div>
  </div>
</template>
