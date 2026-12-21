<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import type {
  PlanDraft,
  PutDraft,
} from '../../shared/putaway/locin-putaway-draft';

import type { PlanAdvice, PlanRecord } from '#/api/locin/job-plan/model';
import type { LocinJobDetail } from '#/api/locin/job/model';

import { computed, onMounted, ref, shallowRef } from 'vue';

import { confirm } from '@vben/common-ui';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { Button, message, Tag } from 'antdv-next';

import { locinJobPlanApi } from '#/api/locin/job-plan';
import { locinJobPutApi } from '#/api/locin/job-put';
import { jobVersion } from '#/api/locin/job/locin-job-version';
import { useOperationDrawer } from '#/hooks/use-operation-drawer';
import { left, scaled } from '#/utils/decimal';
import { submissionKey } from '#/utils/submission-key';

import PlanGrid from '../../job-plan/components/locin-job-plan-grid.vue';
import ScanForm from '../../shared/operation/components/locin-scan-form.vue';
import {
  permit,
  title,
  useBinForm,
} from '../../shared/operation/locin-operation-fields';
import PutEditor from '../../shared/putaway/components/locin-putaway-editor.vue';
import {
  byPallet,
  needsRebinding,
} from '../../shared/putaway/locin-putaway-draft';

const props = defineProps<{
  job: LocinJobDetail;
  planning: boolean;
  initialPlan?: PlanRecord;
}>();
const emit = defineEmits<{ closed: []; saved: [] }>();
const { hasPermission } = useSysRights();
const { locinJobId, warehouseId } = props.job;
const { BinForm, resolve, code } = useBinForm(
  locinJobId,
  warehouseId,
  'actualBin',
);
const loading = ref(false);
const edit = shallowRef<PutDraft>();
const rows = shallowRef<PutDraft[]>([]);
const filterIds = shallowRef<Set<string>>();
const active = shallowRef<PutDraft>();
const advice = shallowRef<PlanAdvice>();
const lines = shallowRef<PlanDraft[]>([]);
const selected = computed(() => rows.value.filter((r) => r.selected));
const displayed = computed(() =>
  filterIds.value
    ? rows.value.filter((r) => filterIds.value?.has(r.source.stockItemId))
    : rows.value,
);
const eventKey = submissionKey();

onMounted(async () => {
  loading.value = true;
  try {
    const pending = await locinJobPutApi.pending(locinJobId);
    rows.value = pending.map((source) => {
      const plan =
        source.stockItemId === props.initialPlan?.stockItemId
          ? props.initialPlan
          : undefined;
      return {
        source: plan
          ? { ...source, planWareBinCode: plan.planWareBinCode }
          : source,
        palletNo: source.palletNo,
        qty: plan ? left(plan.planQty, plan.putQty) : source.qty,
        selected: !!plan,
      };
    });
  } catch {
    // 请求层提示错误。
  } finally {
    loading.value = false;
  }
});

async function scan(barcode: string, pallet: boolean) {
  if (loading.value || busy.value) return;
  loading.value = true;
  try {
    const matched = pallet
      ? byPallet(rows.value, barcode).map((r) => r.source)
      : await locinJobPutApi.pending(locinJobId, barcode);
    if (matched.length === 0) {
      message.warning(title('notFound'));
      return;
    }
    const ids = new Set(matched.map((s) => s.stockItemId));
    filterIds.value = ids;
    if (!props.planning && (pallet || ids.size === 1)) {
      rows.value = rows.value.map((r) =>
        ids.has(r.source.stockItemId) ? { ...r, selected: true } : r,
      );
    }
  } catch {
    // 已经勾选的来源保留。
  } finally {
    loading.value = false;
  }
}

async function recommend(row: PutDraft) {
  if (loading.value || busy.value) return;
  loading.value = true;
  try {
    const result = await locinJobPlanApi.recommend(
      locinJobId,
      row.source.stockItemId,
    );
    advice.value = result;
    active.value = row;
    lines.value = result.allocations.map(({ key, qty }) => ({
      wareBinId: key,
      qty,
    }));
  } catch {
    // 忽略失败的预览，保留已编辑计划。
  } finally {
    loading.value = false;
  }
}
function update(row: PutDraft) {
  rows.value = rows.value.map((r) =>
    r.source.stockItemId === row.source.stockItemId ? row : r,
  );
}
async function submitPlan() {
  if (
    !active.value ||
    !advice.value ||
    lines.value.length === 0 ||
    loading.value
  ) {
    message.warning(title('choosePlan'));
    return false;
  }
  if (
    lines.value.reduce((sum, l) => sum + scaled(l.qty), 0n) >
    scaled(advice.value.qty)
  ) {
    message.warning(title('qtyLimit'));
    return false;
  }
  await locinJobPlanApi.createPlan({
    ...jobVersion(props.job),
    stockItemId: active.value.source.stockItemId,
    items: lines.value.map(({ wareBinId, qty }) => ({ wareBinId, qty })),
  });
  return true;
}
async function submitPut() {
  if (selected.value.length === 0 || loading.value) {
    message.warning(title('selectRows'));
    return false;
  }
  if (needsRebinding(rows.value)) {
    message.warning(title('rebind'));
    return false;
  }
  const wareBinId = await resolve();
  if (!wareBinId) return false;
  if (
    selected.value.some(
      (r) =>
        r.source.planWareBinCode && r.source.planWareBinCode !== code.value,
    )
  ) {
    await confirm({
      title: title('overrideBin'),
      content: title('overrideDetail'),
      icon: 'warning',
    });
  }
  const items = selected.value.map(({ source, qty, palletNo }) => ({
    stockItemId: source.stockItemId,
    qty,
    palletNo,
    wareBinId,
  }));
  const data = { ...jobVersion(props.job), items };
  await locinJobPutApi.putaway({ ...data, eventKey: eventKey(data) });
  return true;
}
const { Drawer, busy } = useOperationDrawer({
  title: `${title(props.planning ? 'plan' : 'putaway')} · ${props.job.locinJobNo}`,
  confirmText: title(props.planning ? 'savePlan' : 'confirmPut'),
  changed: () => lines.value.length > 0 || selected.value.length > 0,
  submit: props.planning ? submitPlan : submitPut,
  saved: () => emit('saved'),
  closed: () => emit('closed'),
});
const [Grid] = useVbenVxeGrid<PutDraft>({
  gridClass: 'p-0',
  gridOptions: {
    height: props.planning ? 245 : 360,
    border: true,
    pagerConfig: { enabled: false },
    showOverflow: false,
    columns: [
      {
        field: 'source.skuName',
        title: title('skuName'),
        minWidth: 170,
        slots: { default: 'sku' },
      },
      {
        field: 'source.shipperName',
        title: title('shipperName'),
        minWidth: 110,
      },
      {
        field: 'source.qcStatus',
        title: title('qcStatus'),
        width: 98,
        slots: { default: 'quality' },
      },
      { field: 'source.batchNo', title: title('batchNo'), width: 100 },
      { field: 'source.qty', title: title('pendingQty'), width: 100 },
      {
        field: 'source.planWareBinCode',
        title: title('suggested'),
        minWidth: 120,
      },
      { field: 'source.planQty', title: title('planQty'), width: 100 },
      { field: 'palletNo', title: title('palletNo'), width: 112 },
      {
        field: 'qty',
        title: title('putQty'),
        visible: !props.planning,
        width: 100,
      },
      {
        field: 'source.receiveTime',
        title: title('receiveTime'),
        minWidth: 162,
      },
      {
        field: 'actions',
        title: title('actions'),
        width: 154,
        fixed: 'right',
        slots: { default: 'actions' },
      },
    ],
  },
});
function actions(row: PutDraft): JoeTableActionItem[] {
  if (props.planning)
    return [
      {
        key: 'plan',
        text: title('recommend'),
        auth: permit('Plan', 'Recommend'),
        disabled: scaled(row.source.qty) === scaled(row.source.planQty),
        onClick: () => recommend(row),
      },
    ];
  return [
    {
      key: 'select',
      text: title(row.selected ? 'unselect' : 'select'),
      onClick: () => update({ ...row, selected: !row.selected }),
    },
    {
      key: 'edit',
      type: 'edit',
      text: $t('common.action.edit'),
      onClick: () => {
        edit.value = row;
      },
    },
  ];
}
</script>
<template>
  <Drawer>
    <BinForm v-if="!planning" />
    <ScanForm sku pallet :busy="busy || loading" @scan="scan" />
    <div class="mb-3 flex flex-wrap items-center gap-3">
      <span class="text-sm text-muted-foreground">{{
        title(planning ? 'planHint' : 'putHint')
      }}</span>
      <Button v-if="filterIds" size="small" @click="filterIds = undefined">
        {{ title('allRows') }}
      </Button>
      <div v-if="!planning" class="ms-auto">
        {{ title('selected') }} <strong>{{ selected.length }}</strong>
      </div>
    </div>
    <Grid :table-data="displayed" :loading="loading">
      <template #sku="{ row }">
        <Tag
          v-if="
            row.selected ||
            active?.source.stockItemId === row.source.stockItemId
          "
          color="blue"
        >
          {{ title('selected') }}
        </Tag>
        <strong>{{ row.source.skuName }}</strong>
        <p class="text-xs text-muted-foreground">{{ row.source.skuCode }}</p>
      </template>
      <template #quality="{ row }">
        <JoeDictTag dict-code="QC_STATUS" :code="row.source.qcStatus" />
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
    <PlanGrid
      v-if="active && advice"
      :row="active"
      :warehouse-id="warehouseId"
      :advice="advice"
      :lines="lines"
      @change="lines = $event"
    />
    <PutEditor
      v-if="edit"
      :row="edit"
      :warehouse-id="warehouseId"
      @save-put="update"
      @closed="edit = undefined"
    />
  </Drawer>
</template>
