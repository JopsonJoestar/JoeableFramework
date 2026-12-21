<script setup lang="ts">
import type { LoadChoice } from '../locout-load-selection';

import type { ReviewRow } from '#/api/locout/job-review/model';
import type { LoadRow } from '#/api/locout/load/model';
import type { Amount } from '#/api/shared/amount';
import type { BaseOption } from '#/components/basedata';

import { markRaw, onMounted, onScopeDispose, ref, shallowRef } from 'vue';

import { confirm, useVbenDrawer } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { formatDateTime } from '@joeable/core/utils/date-util';
import { JoeTableAction } from '@joeable/ui';
import { Button, InputNumber, message } from 'antdv-next';

import { loadCandidates, pendingJobs, saveLoad } from '#/api/locout/load';
import { VehicleSelect } from '#/components/basedata';
import { scaled } from '#/utils/decimal';
import { submissionKey } from '#/utils/submission-key';

import {
  actionsColumn,
  col,
  label,
  permit,
  useLocoutExecutionGrid,
} from '../../shared/execution/use-locout-execution-grid';
import { loadLines, qtyForPiece, selection } from '../locout-load-selection';

const props = defineProps<{
  warehouseId: string;
  detail?: LoadRow;
  readOnly?: boolean;
}>();
const emit = defineEmits<{ closed: []; success: [] }>();
const { hasPermission } = useSysRights();
const busy = ref(false);
const switching = ref(false);
const mode = ref<'JOB' | 'REVIEW'>(
  props.detail?.selectionMode === 'REVIEW' ? 'REVIEW' : 'JOB',
);
const choices = shallowRef<LoadChoice[]>(props.detail?.items ?? []);
let vehicleNo = props.detail?.vehicleNo;
let saved = false;
let changed = false;
const key = submissionKey();
const controller = new AbortController();
onScopeDispose(() => controller.abort());

const { Grid, selections, selected, grid, failed, loadingRows, refresh } =
  useLocoutExecutionGrid<ReviewRow>({
    title: 'loadCandidates',
    fixedWarehouseId: props.warehouseId,
    query: loadCandidates,
    keyField: 'locoutJobReviewItemId',
    select: true,
    height: 290,
    columns: [
      { type: 'checkbox', width: 45, fixed: 'left' },
      col('locoutJobNo', 232),
      col('entrusterName', 142),
      col('skuName', 159),
      col('batchNo'),
      col('palletNo'),
      col('reviewPiece'),
      col('loadPiece'),
      col('reviewQty'),
      col('loadQty'),
      col('qtyUnit'),
    ],
  });
const { detail, readOnly } = props;
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  wrapperClass: 'grid-cols-1 @[600px]:grid-cols-2',
  schema: [
    {
      fieldName: 'selectionMode',
      component: 'JoeDictSelect',
      label: label('selectionMode'),
      defaultValue: mode.value,
      componentProps: () => ({
        dictCode: 'LOAD_SELECTION',
        disabled: readOnly || !!detail || busy.value || switching.value,
        allowClear: false,
      }),
      rules: 'required',
    },
    {
      fieldName: 'vehicleId',
      component: markRaw(VehicleSelect),
      modelPropName: 'value',
      label: label('vehicleNo'),
      defaultValue: detail?.vehicleId,
      componentProps: {
        allowClear: true,
        disabled: readOnly,
        onChange: (_id?: string, option?: BaseOption) => {
          vehicleNo = option?.label;
        },
      },
    },
    {
      fieldName: 'loadTime',
      label: label('loadTime'),
      component: 'DatePicker',
      defaultValue: formatDateTime(detail?.loadTime) || undefined,
      componentProps: {
        showTime: true,
        valueFormat: 'YYYY-MM-DD HH:mm:ss',
        class: 'w-full',
        disabled: readOnly,
      },
    },
    {
      fieldName: 'remark',
      label: label('remark'),
      component: 'Input',
      defaultValue: detail?.remark,
      componentProps: { maxlength: 500, disabled: readOnly },
    },
  ],
  handleValuesChange(values, fields) {
    if (fields.some((field) => field !== 'selectionMode')) changed = true;
    if (
      fields.includes('selectionMode') &&
      values.selectionMode !== mode.value
    ) {
      void switchMode(values.selectionMode);
    }
  },
});
const [Lines, lines] = useVbenVxeGrid<LoadChoice>({
  tableTitle: label('pickedLines'),
  gridOptions: {
    height: 252,
    rowConfig: { keyField: 'locoutJobReviewItemId' },
    pagerConfig: { enabled: false },
    columns: [
      col('locoutJobNo', 228),
      col('skuName', 147),
      col('palletNo'),
      ...(readOnly
        ? [
            col('loadPiece'),
            col('loadQty'),
            col('loadGrossWeight'),
            col('loadVolume'),
          ]
        : [col('availablePiece'), col('availableQty')]),
      col('plannedPiece', 142, 'piece'),
      col('pieceUnit', 96),
      col('plannedQty'),
      col('qtyUnit', 95),
      ...(readOnly ? [] : [actionsColumn]),
    ],
  },
});

async function clearSelection() {
  await grid.grid.clearCheckboxRow();
  await grid.grid.clearCheckboxReserve();
  selected.value = 0;
}
async function switchMode(next: 'JOB' | 'REVIEW') {
  if (switching.value || detail || readOnly) return;
  if (busy.value) {
    await form.setFieldValue('selectionMode', mode.value, false);
    return;
  }
  switching.value = true;
  try {
    if (selected.value || choices.value.length > 0) {
      try {
        await confirm({
          title: label('selectionMode'),
          content: label('changeModeWarning'),
          icon: 'warning',
        });
      } catch {
        await form.setFieldValue('selectionMode', mode.value, false);
        return;
      }
      if (controller.signal.aborted) return;
      await clearSelection();
      choices.value = [];
      await lines.grid.loadData([]);
    }
    mode.value = next;
    changed = true;
  } finally {
    switching.value = false;
  }
}
async function add() {
  if (busy.value || switching.value || loadingRows.value || failed.value)
    return;
  busy.value = true;
  const current = mode.value;
  const rows = selections();
  try {
    const jobs = new Map(rows.map((row) => [row.locoutJobId, row.jobVersion]));
    const byJob = current === 'JOB';
    const picked = byJob
      ? await pendingJobs(
          props.warehouseId,
          [...jobs.keys()],
          controller.signal,
        )
      : rows;
    if (current !== mode.value || controller.signal.aborted) return;
    if (
      byJob &&
      (new Set(picked.map((row) => row.locoutJobId)).size !== jobs.size ||
        picked.some((row) => jobs.get(row.locoutJobId) !== row.jobVersion))
    ) {
      message.warning(label('stale'));
      return;
    }
    const items = new Map(
      choices.value
        .filter((row) => !byJob || !jobs.has(row.locoutJobId))
        .map((row) => [row.locoutJobReviewItemId, row]),
    );
    for (const row of selection(picked, byJob)) {
      if (!items.has(row.locoutJobReviewItemId))
        items.set(row.locoutJobReviewItemId, row);
    }
    choices.value = [...items.values()];
    changed = true;
    await lines.grid.loadData(choices.value);
    await clearSelection();
  } finally {
    busy.value = false;
  }
}
function actions(row: LoadChoice) {
  return [
    {
      key: 'remove',
      text: label('remove'),
      onClick: async () => {
        choices.value = choices.value.filter((item) =>
          mode.value === 'JOB'
            ? item.locoutJobId !== row.locoutJobId
            : item.locoutJobReviewItemId !== row.locoutJobReviewItemId,
        );
        changed = true;
        await lines.grid.loadData(choices.value);
      },
    },
  ];
}
function update(row: LoadChoice, piece: Amount | null) {
  changed = true;
  row.plannedPiece = piece ?? '0';
  row.plannedQty = qtyForPiece(row, piece);
  const original = choices.value.find(
    (it) => it.locoutJobReviewItemId === row.locoutJobReviewItemId,
  );
  if (original) {
    original.plannedPiece = row.plannedPiece;
    original.plannedQty = row.plannedQty;
  }
}
async function save(actual: boolean) {
  if (busy.value || switching.value || readOnly) return;
  busy.value = true;
  try {
    const { valid } = await form.validate();
    if (!valid) return;
    const v = await form.getValues();
    if (choices.value.length === 0 || selected.value) {
      message.warning(label('chooseLoad'));
      return;
    }
    if (actual && (!vehicleNo || !v.loadTime)) {
      message.warning(label('needVehicle'));
      return;
    }
    if (
      mode.value === 'REVIEW' &&
      choices.value.some(
        (row) =>
          scaled(row.plannedPiece) <= 0n ||
          scaled(row.plannedQty) <= 0n ||
          scaled(row.plannedPiece) > scaled(row.availablePiece),
      )
    ) {
      message.warning(label('pieceLimit'));
      return;
    }
    const data = {
      warehouseId: props.warehouseId,
      locoutLoadId: detail?.locoutLoadId,
      version: detail?.version,
      selectionMode: mode.value,
      vehicleNo,
      loadTime: v.loadTime || undefined,
      remark: v.remark,
      items: loadLines(choices.value, mode.value === 'JOB'),
    };
    if (actual)
      await confirm({
        title: label('confirmLoad'),
        content: label('loadWarning'),
        confirmText: label('confirmLoad'),
      });
    await saveLoad({ ...data, eventKey: key({ actual, ...data }) }, actual);
    saved = true;
    message.success($t('common.message.saved'));
    emit('success');
    await drawer.close();
  } catch {
    // 取消确认及请求失败都保留已挑选的明细，重试沿用本次执行键。
  } finally {
    busy.value = false;
  }
}
const [Drawer, drawer] = useVbenDrawer({
  class: 'w-full max-w-full sm:w-[1130px]',
  contentClass: '@container p-4',
  title: detail?.locoutLoadNo || label('newLoad'),
  showConfirmButton: false,
  cancelText: label('close'),
  onOpened() {
    changed = false;
    void lines.grid.loadData(choices.value);
  },
  async onBeforeClose() {
    if (saved || readOnly) return true;
    if (busy.value || switching.value) return false;
    if (!changed && !selected.value) return true;
    try {
      await confirm({
        title: $t('common.message.discardTitle'),
        content: $t('common.message.discardContent'),
        icon: 'warning',
      });
      return true;
    } catch {
      return false;
    }
  },
  onClosed: () => emit('closed'),
});
onMounted(() => drawer.open());
</script>
<template>
  <Drawer>
    <Form />
    <p v-if="!readOnly" class="mb-2 rounded-md bg-muted p-3 text-sm">
      {{ label(mode === 'JOB' ? 'jobHint' : 'reviewHint') }}
    </p>
    <Grid v-if="!readOnly && hasPermission(permit('Load', 'Candidates'))">
      <template #empty>
        <Button v-if="failed" type="link" @click="refresh">
          {{ $t('common.message.retryHint') }}
        </Button>
        <span v-else-if="!loadingRows">{{
          $t('common.message.noMatches')
        }}</span>
      </template>
      <template #toolbar-tools>
        <Button
          type="primary"
          :disabled="!selected || busy || switching || loadingRows || failed"
          @click="add"
        >
          {{ label('add') }} ({{ selected }})
        </Button>
      </template>
    </Grid>
    <Lines>
      <template #piece="{ row }">
        <InputNumber
          v-if="!readOnly && mode === 'REVIEW'"
          :value="row.plannedPiece"
          :min="0"
          :max="row.availablePiece"
          string-mode
          :controls="false"
          :precision="6"
          @change="update(row, $event)"
        />
        <span v-else>{{ row.plannedPiece }}</span>
      </template>
      <template #actions="{ row }">
        <JoeTableAction
          :actions="actions(row)"
          :has-permission="hasPermission"
          :more-text="$t('common.action.more')"
          align="center"
        />
      </template>
    </Lines>
    <template #prepend-footer>
      <Button
        v-if="
          !readOnly &&
          hasPermission(permit('Load', detail ? 'UpdateById' : 'Create'))
        "
        :loading="busy"
        :disabled="switching"
        @click="save(false)"
      >
        {{ label('saveDraft') }}
      </Button>
      <Button
        v-if="!readOnly && hasPermission(permit('Load', 'Confirm'))"
        type="primary"
        :loading="busy"
        :disabled="switching"
        @click="save(true)"
      >
        {{ label('confirmLoad') }}
      </Button>
    </template>
  </Drawer>
</template>
