<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import type { ReceiptRecord } from '#/api/locin/job-act/model';
import type { PlanRecord } from '#/api/locin/job-plan/model';
import type { PutRecord } from '#/api/locin/job-put/model';
import type { LocinJobDetail } from '#/api/locin/job/model';

import { computed, ref, shallowRef, watch } from 'vue';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { message, Modal, Tag } from 'antdv-next';

import { locinJobActApi } from '#/api/locin/job-act';
import { locinJobPlanApi } from '#/api/locin/job-plan';
import { locinJobPutApi } from '#/api/locin/job-put';

import { permit, title } from '../../shared/operation/locin-operation-fields';

type RecordRow = PlanRecord | PutRecord | ReceiptRecord;
const props = defineProps<{
  job: LocinJobDetail;
  mode: 'plans' | 'puts' | 'receipts';
  canExecute: boolean;
}>();
const emit = defineEmits<{ execute: [plan: PlanRecord]; refresh: [] }>();
const { hasPermission } = useSysRights();
const loading = ref(false);
const rows = shallowRef<RecordRow[]>([]);
const plan = props.mode === 'plans';
const receipt = props.mode === 'receipts';
const queryRecords = {
  plans: locinJobPlanApi.plans,
  puts: locinJobPutApi.puts,
  receipts: locinJobActApi.receipts,
}[props.mode];
const allowed = computed(() =>
  hasPermission(
    plan ? permit('Plan', 'List') : permit(receipt ? 'Act' : 'Put', 'Records'),
  ),
);
watch(
  () => [props.job.locinJobId, props.job.version, allowed.value],
  async (_, __, cleanup) => {
    if (!allowed.value) return;
    const controller = new AbortController();
    cleanup(() => controller.abort());
    loading.value = true;
    try {
      const data = await queryRecords(props.job.locinJobId, controller.signal);
      if (!controller.signal.aborted) rows.value = data;
    } catch {
      if (!controller.signal.aborted) rows.value = [];
    } finally {
      if (!controller.signal.aborted) loading.value = false;
    }
  },
  { immediate: true },
);

const [Grid] = useVbenVxeGrid<RecordRow>({
  gridClass: 'p-0',
  gridOptions: {
    height: 396,
    border: true,
    pagerConfig: { enabled: false },
    showOverflow: false,
    columns: [
      {
        field: 'skuName',
        title: title('skuName'),
        minWidth: 156,
        slots: { default: 'sku' },
      },
      {
        field: 'shipperName',
        title: title('shipperName'),
        minWidth: 108,
        visible: !plan,
      },
      {
        field: 'qcStatus',
        title: title('qcStatus'),
        width: 100,
        slots: { default: 'quality' },
      },
      { field: 'batchNo', title: title('batchNo'), minWidth: 108 },
      { field: 'palletNo', title: title('palletNo'), minWidth: 108 },
      { field: 'ruleName', title: title('rule'), minWidth: 125, visible: plan },
      {
        field: 'planWareBinCode',
        title: title('planWareBinCode'),
        minWidth: 128,
        visible: !receipt,
      },
      {
        field: 'wareBinCode',
        title: title('wareBinId'),
        minWidth: 108,
        visible: !plan,
      },
      {
        field: plan ? 'planPiece' : 'piece',
        title: title('piece'),
        width: 100,
      },
      {
        field: plan ? 'planQty' : 'qty',
        title: title(plan ? 'planQty' : 'qty'),
        width: 100,
      },
      { field: 'putQty', title: title('putQty'), width: 100, visible: plan },
      {
        field: 'grossWeight',
        title: title('grossWeight'),
        width: 114,
        visible: receipt,
      },
      {
        field: 'netWeight',
        title: title('netWeight'),
        width: 114,
        visible: receipt,
      },
      { field: 'volume', title: title('volume'), width: 114, visible: receipt },
      {
        field: 'state',
        title: title('state'),
        width: 115,
        slots: { default: 'state' },
      },
      {
        field: {
          plans: 'createTime',
          receipts: 'receiveTime',
          puts: 'putTime',
        }[props.mode],
        title: title('time'),
        width: 176,
      },
      {
        field: 'warning',
        title: title('warning'),
        minWidth: 172,
        visible: props.mode === 'puts',
      },
      {
        field: 'actions',
        title: title('actions'),
        slots: { default: 'actions' },
        width: plan ? 168 : 120,
        fixed: 'right',
      },
    ],
  },
});
function cancel(row: RecordRow) {
  Modal.confirm({
    title: title('cancelConfirm'),
    content: title(plan ? 'cancelPlanHint' : 'cancelEventHint'),
    async onOk() {
      if ('locinJobPlanItemId' in row)
        await locinJobPlanApi.cancelPlan(props.job, row.locinJobPlanItemId);
      else if (receipt)
        await locinJobActApi.cancelReceipt(props.job, row.stockEventId);
      else await locinJobPutApi.cancelPutaway(props.job, row.stockEventId);
      message.success($t('common.message.saved'));
      emit('refresh');
    },
  });
}
function actions(row: RecordRow): JoeTableActionItem[] {
  if ('locinJobPlanItemId' in row) {
    if (![20, 55].includes(row.locinStatus)) return [];
    return [
      {
        key: 'execute',
        text: title('putaway'),
        ifShow: props.canExecute,
        onClick: () => emit('execute', row),
      },
      {
        key: 'cancel',
        text: title('cancelPlan'),
        auth: permit('Plan', 'Cancel'),
        onClick: () => cancel(row),
      },
    ];
  }
  return row.cancelled
    ? []
    : [
        {
          key: 'cancel',
          text: title(receipt ? 'cancelReceipt' : 'cancelPut'),
          auth: receipt
            ? permit('Act', 'CancelReceipt')
            : permit('Put', 'CancelPutaway'),
          onClick: () => cancel(row),
        },
      ];
}
</script>
<template>
  <Grid v-if="allowed" :table-data="rows" :loading="loading">
    <template #sku="{ row }">
      <strong>{{ row.skuName }}</strong>
      <p class="text-xs text-muted-foreground">{{ row.skuCode }}</p>
    </template>
    <template #quality="{ row }">
      <JoeDictTag dict-code="QC_STATUS" :code="row.qcStatus" />
    </template>
    <template #state="{ row }">
      <JoeDictTag
        v-if="'locinStatus' in row"
        dict-code="LOCIN_STATUS"
        :code="row.locinStatus"
      /><Tag v-else :color="row.cancelled ? undefined : 'green'">
        {{ title(row.cancelled ? 'cancelled' : 'valid') }}
      </Tag>
    </template>
    <template #actions="{ row }">
      <JoeTableAction
        :has-permission="hasPermission"
        :actions="actions(row)"
        :max-visible="2"
        :more-text="$t('common.action.more')"
      />
    </template>
  </Grid>
  <p v-else class="p-6 text-center text-muted-foreground">
    {{ title('denied') }}
  </p>
</template>
