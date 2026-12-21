<script setup lang="ts">
import type { PickRow } from '#/api/locout/job-pick/model';
import type { ReviewDetail } from '#/api/locout/job-review/model';
import type { Amount } from '#/api/shared/amount';

import {
  computed,
  nextTick,
  onScopeDispose,
  ref,
  shallowRef,
  watch,
} from 'vue';
import { useRoute } from 'vue-router';

import { Page } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { Button, message } from 'antdv-next';

import { confirmReview, scanJob } from '#/api/locout/job-review';
import { left, scaled } from '#/utils/decimal';
import { submissionKey } from '#/utils/submission-key';

import {
  actionsColumn,
  col,
  label,
  permit,
  warehouseField,
} from '../shared/execution/use-locout-execution-grid';
import Records from './components/locout-job-review-record-drawer.vue';
import { matchScan, progressByUnit } from './locout-job-review-scan';

defineOptions({ name: 'LocoutReview' });
const route = useRoute();
const { hasPermission } = useSysRights();
const job = shallowRef<ReviewDetail>();
const history = ref(false);
const busy = ref(false);
const ready = computed(
  () =>
    job.value &&
    [30, 45].includes(job.value.locoutStatus) &&
    hasPermission(permit('JobReview', 'Confirm')),
);
const totals = computed(() => (job.value ? progressByUnit(job.value) : []));
const retryKey = submissionKey();
const pending = ref<{ barcode: string; qty?: Amount }[]>([]);
const choices = shallowRef<{
  barcode: string;
  rows: { row: PickRow; qty: Amount }[];
}>();
let controller: AbortController | undefined;
function clear() {
  controller?.abort();
  pending.value = [];
  job.value = undefined;
  choices.value = undefined;
  history.value = false;
}
const [JobForm, jobForm] = useVbenForm({
  layout: 'horizontal',
  wrapperClass: 'grid-cols-1 @[610px]:grid-cols-3',
  submitOnEnter: true,
  showDefaultActions: true,
  showCollapseButton: false,
  submitButtonOptions: { content: label('openJob') },
  schema: [
    warehouseField(),
    {
      component: 'Input',
      fieldName: 'locoutJobNo',
      label: label('locoutJobNo'),
      rules: 'required',
      componentProps: { allowClear: true, maxlength: 80 },
    },
  ],
  handleValuesChange(v) {
    if (
      job.value &&
      (job.value.warehouseId !== v.warehouseId ||
        job.value.locoutJobNo !== v.locoutJobNo)
    )
      clear();
  },
  async handleSubmit(v) {
    if (!busy.value) {
      clear();
      await load(v.warehouseId, v.locoutJobNo);
    }
  },
});
const [ScanForm, scanForm] = useVbenForm({
  layout: 'horizontal',
  wrapperClass: 'grid-cols-1 @[610px]:grid-cols-3',
  schema: [
    {
      component: 'Input',
      fieldName: 'barcode',
      label: label('barcode'),
      rules: 'required',
      componentProps: { maxlength: 100, allowClear: true },
    },
    {
      component: 'InputNumber',
      fieldName: 'qty',
      label: label('qty'),
      componentProps: {
        placeholder: label('perScan'),
        precision: 6,
        stringMode: true,
        min: 0,
        controls: false,
        class: 'w-full',
      },
    },
  ],
  showDefaultActions: true,
  showCollapseButton: false,
  submitButtonOptions: { content: label('confirmReview') },
  submitOnEnter: true,
  async handleSubmit(v) {
    if (!ready.value || !job.value || !v.barcode || choices.value) return;
    pending.value.push({ barcode: v.barcode, qty: v.qty });
    await scanForm.setValues({ barcode: '', qty: undefined });
    focusBarcode();
    void processScans();
  },
});
const [Grid, grid] = useVbenVxeGrid<PickRow>({
  tableTitle: label('review'),
  gridOptions: {
    height: 370,
    rowConfig: { keyField: 'locoutJobPickItemId' },
    pagerConfig: { enabled: false },
    columns: [
      col('skuName', 166),
      col('skuCode'),
      col('shipperName'),
      col('batchNo'),
      col('targetWareBinCode'),
      col('targetPalletNo'),
      col('pickQty'),
      col('reviewQty'),
      col('remaining', 122, 'remaining'),
      col('qtyUnit'),
      col('locoutStatus', 126, 'status'),
      actionsColumn,
    ],
  },
});
function focusBarcode() {
  scanForm.getFieldComponentRef<{ focus?: () => void }>('barcode')?.focus?.();
}
// 连续扫码时串行地使用上一笔复核返回的新版本，每笔只消费一次。
async function processScans() {
  if (busy.value || choices.value) return;
  const jobId = job.value?.locoutJobId;
  while (pending.value.length > 0 && job.value?.locoutJobId === jobId) {
    const scan = pending.value.shift();
    if (!job.value || !ready.value || !scan) {
      pending.value = [];
      message.warning(label('wrongBarcode'));
      return;
    }
    const rows = matchScan(job.value, scan.barcode).map((item) => ({
      ...item,
      qty: scan.qty ?? item.qty,
    }));
    if (rows.length === 0) {
      message.warning(`${label('wrongBarcode')} · ${scan.barcode}`);
      continue;
    }
    if (rows.length === 1 && rows[0]) {
      if (!(await submit(rows[0].row, scan.barcode, rows[0].qty))) return;
      continue;
    }
    choices.value = { barcode: scan.barcode, rows };
    message.info(label('chooseSource'));
    return;
  }
}
async function load(warehouseId: string, number: string) {
  controller?.abort();
  controller = new AbortController();
  const { signal } = controller;
  try {
    const current = await scanJob(warehouseId, number, signal);
    const v = await jobForm.getValues();
    if (
      signal.aborted ||
      v.warehouseId !== warehouseId ||
      v.locoutJobNo !== number
    )
      return;
    job.value = current;
    choices.value = undefined;
    await nextTick();
    if (signal.aborted) return;
    await grid.grid.loadData(current.items);
    if (ready.value) focusBarcode();
  } catch {
    if (!signal.aborted) clear();
  }
}
async function submit(row: PickRow, barcode: string, qty: Amount) {
  if (busy.value || !ready.value || row.locoutJobId !== job.value?.locoutJobId)
    return false;
  if (
    scaled(qty) <= 0n ||
    scaled(qty) > scaled(row.pickQty) - scaled(row.reviewQty)
  ) {
    message.warning(label('reviewLimit'));
    if (pending.value.length > 0) message.warning(label('rescan'));
    pending.value = [];
    return false;
  }
  const data = {
    warehouseId: row.warehouseId,
    locoutJobId: row.locoutJobId,
    locoutJobPickItemId: row.locoutJobPickItemId,
    version: row.version,
    barcode,
    qty,
  };
  busy.value = true;
  try {
    await confirmReview({ ...data, eventKey: retryKey(data) });
    message.success(label('reviewed'));
    if (job.value?.locoutJobId === row.locoutJobId)
      await load(row.warehouseId, row.locoutJobNo);
    return true;
  } catch {
    if (job.value?.locoutJobId === row.locoutJobId) {
      pending.value = [];
      choices.value = undefined;
      message.warning(label('rescan'));
      await scanForm.setValues({ barcode, qty });
    }
    return false;
  } finally {
    busy.value = false;
  }
}
function actions(row: PickRow) {
  const choice = choices.value?.rows.find(
    (x) => x.row.locoutJobPickItemId === row.locoutJobPickItemId,
  );
  return [
    {
      key: 'choose',
      auth: permit('JobReview', 'Confirm'),
      text: label('useLine'),
      ifShow: !!choice,
      onClick: async () => {
        if (
          choice &&
          choices.value &&
          (await submit(row, choices.value.barcode, choice.qty))
        )
          await processScans();
      },
    },
  ];
}
async function nextJob() {
  clear();
  await jobForm.setFieldValue('locoutJobNo', '', false);
  jobForm
    .getFieldComponentRef<{ focus?: () => void }>('locoutJobNo')
    ?.focus?.();
}
async function reload() {
  if (job.value) await load(job.value.warehouseId, job.value.locoutJobNo);
}
watch(
  () => route.fullPath,
  async () => {
    if (route.path !== '/locout/review') return;
    const { warehouseId, jobNo } = route.query;
    if (
      typeof warehouseId !== 'string' ||
      typeof jobNo !== 'string' ||
      !hasPermission(permit('JobReview', 'ScanJob'))
    )
      return;
    clear();
    await nextTick();
    await jobForm.setValues({ warehouseId, locoutJobNo: jobNo });
    await load(warehouseId, jobNo);
  },
  { immediate: true, flush: 'post' },
);
onScopeDispose(() => controller?.abort());
</script>
<template>
  <Page>
    <div class="@container space-y-3">
      <div class="rounded-lg bg-card p-4">
        <JobForm v-if="hasPermission(permit('JobReview', 'ScanJob'))" />
        <p v-else>{{ label('noScan') }}</p>
      </div>
      <template v-if="job">
        <div class="space-y-3 rounded-lg bg-card p-4">
          <div class="flex flex-wrap items-center gap-3">
            <strong>{{ job.locoutJobNo }}</strong>
            <JoeDictTag dict-code="LOCOUT_STATUS" :code="job.locoutStatus" />
            <span>
              {{ job.entrusterName }} · {{ job.expressCode || '—' }} ·
              {{ job.expressNo || '—' }}
            </span>
            <Button
              v-if="hasPermission(permit('JobReview', 'Page'))"
              class="ms-auto"
              @click="history = true"
            >
              {{ label('records') }}
            </Button>
            <Button
              v-if="job.locoutStatus >= 50"
              type="primary"
              @click="nextJob"
            >
              {{ label('nextJob') }}
            </Button>
          </div>
          <div class="flex flex-wrap gap-2">
            <div
              v-for="group in totals"
              :key="group.unit"
              class="rounded-md bg-muted px-4 py-2"
            >
              {{ label('reviewQty') }}
              <strong>
                {{ group.reviewed }} / {{ group.picked }}
                {{ group.unit }}
              </strong>
              · {{ label('remaining') }} {{ group.remaining }}
            </div>
          </div>
          <ScanForm v-if="ready" v-show="!choices" />
          <p v-if="busy || pending.length" class="text-muted-foreground">
            {{ label('pending') }} {{ pending.length + (busy ? 1 : 0) }}
          </p>
          <p v-if="choices" class="text-primary">
            {{ choices.barcode }} · {{ label('chooseSource') }}
            <Button
              type="link"
              @click="
                choices = undefined;
                processScans();
              "
            >
              {{ label('skip') }}
            </Button>
          </p>
          <p v-else-if="job.locoutStatus < 30" class="text-muted-foreground">
            {{ label('notPicked') }}
          </p>
        </div>
        <Grid>
          <template #remaining="{ row }">
            {{ left(row.pickQty, row.reviewQty) }}
          </template>
          <template #status="{ row }">
            <JoeDictTag dict-code="LOCOUT_STATUS" :code="row.locoutStatus" />
          </template>
          <template #actions="{ row }">
            <JoeTableAction
              :actions="actions(row)"
              :has-permission="hasPermission"
              :more-text="$t('common.action.more')"
              align="center"
            />
          </template>
        </Grid>
        <Records
          v-if="history"
          :job="job"
          @closed="history = false"
          @success="reload"
        />
      </template>
      <div
        v-else
        class="rounded-lg bg-card p-8 text-center text-muted-foreground"
      >
        {{ label('scanJobHint') }}
      </div>
    </div>
  </Page>
</template>
