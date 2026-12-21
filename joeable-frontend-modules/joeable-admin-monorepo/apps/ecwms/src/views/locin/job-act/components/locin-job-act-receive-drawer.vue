<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import type { ReceiptDraft } from '../locin-job-act-measure';

import type { TaskScan } from '#/api/locin/job-act/model';
import type { LocinJobDetail } from '#/api/locin/job/model';

import { computed, ref, shallowRef } from 'vue';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { JoeTableAction } from '@joeable/ui';
import { message } from 'antdv-next';

import { locinJobActApi } from '#/api/locin/job-act';
import { jobVersion } from '#/api/locin/job/locin-job-version';
import { useOperationDrawer } from '#/hooks/use-operation-drawer';
import { decimal, scaled } from '#/utils/decimal';
import { submissionKey } from '#/utils/submission-key';

import ScanForm from '../../shared/operation/components/locin-scan-form.vue';
import {
  permit,
  title,
  useBinForm,
} from '../../shared/operation/locin-operation-fields';
import {
  addScans,
  pieceFor,
  receiptLines,
  total,
} from '../locin-job-act-measure';
import ReceiptEditor from './locin-job-act-receipt-editor.vue';

const props = defineProps<{ job: LocinJobDetail }>();
const emit = defineEmits<{ closed: []; saved: [] }>();
const { hasPermission } = useSysRights();
const { locinJobId, warehouseId } = props.job;
const { BinForm, resolve } = useBinForm(
  locinJobId,
  warehouseId,
  'receivingBin',
);
const scanning = ref(false);
const edit = ref<number>();
const choices = shallowRef<TaskScan[]>([]);
const rows = shallowRef<ReceiptDraft[]>([]);
const editing = computed(() =>
  edit.value === undefined ? undefined : rows.value[edit.value],
);
const keyFor = submissionKey();

function add(items: TaskScan[]) {
  rows.value = addScans(rows.value, items);
  choices.value = [];
}

async function scan(barcode: string, pallet: boolean) {
  if (scanning.value || busy.value) return;
  if (pallet && rows.value.some((row) => row.palletNo === barcode)) {
    message.warning(title('duplicatePallet'));
    return;
  }
  scanning.value = true;
  try {
    const items = await (pallet
      ? locinJobActApi.scanPallet(locinJobId, barcode)
      : locinJobActApi.scanSku(locinJobId, barcode));
    if (!pallet && items.length > 1) {
      choices.value = items;
    } else {
      add(items);
    }
  } catch {
    // 原明细保留，错误由请求组件提示。
  } finally {
    scanning.value = false;
  }
}

async function receive() {
  if (scanning.value || rows.value.length === 0 || choices.value.length > 0) {
    message.warning(title('scanFirst'));
    return false;
  }
  const items = receiptLines(rows.value);
  if (items.some((line) => line.piece === undefined)) {
    message.warning(title('missingPiece'));
    return false;
  }
  const wareBinId = await resolve();
  if (!wareBinId) return false;
  const data = { ...jobVersion(props.job), wareBinId, items };
  await locinJobActApi.receive({ ...data, eventKey: keyFor(data) });
  return true;
}

const { Drawer, busy } = useOperationDrawer({
  title: `${title('receive')} · ${props.job.locinJobNo}`,
  confirmText: title('confirmReceive'),
  changed: () => rows.value.length > 0,
  submit: receive,
  closed: () => emit('closed'),
  saved: () => emit('saved'),
});
const [Grid] = useVbenVxeGrid<ReceiptDraft>({
  gridClass: 'p-0',
  gridOptions: {
    height: 340,
    border: true,
    pagerConfig: { enabled: false },
    showOverflow: false,
    columns: [
      {
        field: 'skuName',
        title: title('skuName'),
        minWidth: 175,
        slots: { default: 'sku' },
      },
      { field: 'shipperName', title: title('shipperName'), minWidth: 112 },
      { field: 'palletNo', title: title('palletNo'), minWidth: 106 },
      { field: 'batchNo', title: title('batchNo'), minWidth: 102 },
      { field: 'normal', title: title('normal'), width: 92 },
      { field: 'defective', title: title('defective'), width: 92 },
      {
        field: 'actual',
        title: title('actual'),
        width: 96,
        slots: { default: 'qty' },
      },
      {
        field: 'piece',
        title: title('piece'),
        width: 110,
        slots: { default: 'piece' },
      },
      {
        field: 'actions',
        title: title('actions'),
        fixed: 'right',
        width: 138,
        slots: { default: 'actions' },
      },
    ],
  },
});

function displayPiece(row: ReceiptDraft) {
  return (
    pieceFor(row, decimal(total(row))) ??
    decimal(scaled(row.normalPiece) + scaled(row.defectivePiece))
  );
}
function actions(index: number): JoeTableActionItem[] {
  return [
    {
      key: 'edit',
      text: $t('common.action.edit'),
      type: 'edit',
      onClick: () => {
        edit.value = index;
      },
    },
    {
      key: 'remove',
      text: title('remove'),
      type: 'delete',
      onClick: () => {
        rows.value = rows.value.filter((_, i) => i !== index);
      },
    },
  ];
}
function update(row: ReceiptDraft) {
  rows.value = rows.value.map((r, i) => (i === edit.value ? row : r));
}
</script>
<template>
  <Drawer>
    <BinForm />
    <ScanForm
      v-if="choices.length === 0"
      :sku="hasPermission(permit('Act', 'ScanSku'))"
      :pallet="hasPermission(permit('Act', 'ScanPallet'))"
      :busy="scanning || busy"
      @scan="scan"
    />
    <div v-else class="mb-4 rounded-md border p-3">
      <p class="mb-2 flex items-center justify-between">
        {{ title('chooseTask') }}
        <button type="button" class="text-primary" @click="choices = []">
          {{ $t('common.cancel') }}
        </button>
      </p>
      <button
        v-for="choice in choices"
        :key="choice.locinJobTaskItemId"
        type="button"
        class="block w-full rounded p-2 text-left hover:bg-muted"
        @click="add([choice])"
      >
        {{ choice.skuName }} · {{ choice.shipperName }} · {{ title('batchNo') }}
        {{ choice.batchNo || '—' }} · {{ title('palletNo') }}
        {{ choice.palletNo || '—' }} · {{ title('taskQty') }}
        {{ choice.taskQty }}
      </button>
    </div>
    <p class="mb-3 text-sm text-muted-foreground">{{ title('receiveHint') }}</p>
    <Grid :table-data="rows" :loading="scanning">
      <template #sku="{ row }">
        <strong>{{ row.skuName }}</strong>
        <p class="text-xs text-muted-foreground">{{ row.skuCode }}</p>
      </template>
      <template #qty="{ row }">{{ decimal(total(row)) }}</template>
      <template #piece="{ row }">{{ displayPiece(row) }}</template>
      <template #actions="{ rowIndex }">
        <JoeTableAction
          :has-permission="hasPermission"
          :actions="actions(rowIndex)"
          :max-visible="2"
          :more-text="$t('common.action.more')"
        />
      </template>
    </Grid>
    <ReceiptEditor
      v-if="editing"
      :row="editing"
      @closed="edit = undefined"
      @saved="update"
    />
  </Drawer>
</template>
