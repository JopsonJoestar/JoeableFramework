<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import type { PickRow } from '#/api/locout/job-pick/model';

import { shallowRef, useTemplateRef } from 'vue';
import { useRoute } from 'vue-router';

import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { Button, Modal } from 'antdv-next';

import { pickPage, reportException, rollbackPick } from '#/api/locout/job-pick';
import { submissionKey } from '#/utils/submission-key';

import ReasonModal from '../../shared/execution/components/locout-execution-reason-modal.vue';
import {
  actionsColumn,
  ask,
  col,
  label,
  permit,
  useLocoutExecutionGrid,
} from '../../shared/execution/use-locout-execution-grid';
import PickModal from './locout-job-pick-modal.vue';
import Reallocate from './locout-job-pick-reallocate-modal.vue';

const props = defineProps<{ jobId?: string; warehouseId?: string }>();
const emit = defineEmits<{ success: [] }>();
const route = useRoute();
const { hasPermission } = useSysRights();
const active = shallowRef<PickRow>();
const reporting = shallowRef<PickRow>();
const reallocate = useTemplateRef('reallocate');
const key = submissionKey();
const { Grid, refresh, failed, appliedFilters, maxVisible } =
  useLocoutExecutionGrid<PickRow>({
    initialWarehouse:
      typeof route.query.warehouseId === 'string'
        ? route.query.warehouseId
        : undefined,
    exceptionOnly: route.query.pending === 'EXCEPTION' ? true : undefined,
    title: 'pickList',
    keyField: 'locoutJobPickItemId',
    query: pickPage,
    dict: 'LOCOUT_STATUS',
    fixedWarehouseId: props.warehouseId,
    jobId: props.jobId,
    columns: [
      col('locoutJobNo', 242),
      col('skuName', 170, 'sku'),
      col('locoutStatus', 125, 'status'),
      col('wareBinCode'),
      col('planQty'),
      col('planPiece'),
      col('qtyUnit', 100),
      col('pickQty'),
      col('reviewQty'),
      col('targetWareBinCode'),
      col('exceptionReason', 170),
      col('shipperName'),
      col('batchNo'),
      col('palletNo'),
      col('targetPalletNo'),
      col('locoutJobWaveNo', 232),
      col('receiveTime', 188),
      col('pickTime', 188),
      col('adjustReason'),
      actionsColumn,
    ],
  });
async function reload() {
  await refresh();
  emit('success');
}
async function exception(reason: string) {
  const row = reporting.value;
  if (!row) return;
  await reportException({
    warehouseId: row.warehouseId,
    locoutJobPickItemId: row.locoutJobPickItemId,
    version: row.version,
    reason,
  });
}
function rollback({
  warehouseId,
  locoutJobPickItemId,
  version,
  locoutJobNo,
}: PickRow) {
  const data = { warehouseId, locoutJobPickItemId, version };
  ask(label('rollback'), locoutJobNo, async () => {
    await rollbackPick({ ...data, eventKey: key(data) });
    await reload();
  });
}
function actions(row: PickRow): JoeTableActionItem[] {
  const pending = row.locoutStatus === 20;
  return [
    {
      key: 'pick',
      text: label('confirmPick'),
      auth: permit('JobPick', 'Confirm'),
      ifShow: pending && !row.locoutJobWaveId && !row.exceptionReason,
      onClick: () => {
        active.value = row;
      },
    },
    {
      key: 'exception',
      text: label('exception'),
      auth: permit('JobPick', 'Exception'),
      ifShow: pending && !row.exceptionReason,
      onClick: () => {
        reporting.value = row;
      },
    },
    {
      key: 'reallocate',
      text: label('reallocate'),
      auth: permit('JobPick', 'Reallocate'),
      ifShow: pending && hasPermission('Ecwms:Locout:JobTask:Sources'),
      onClick: () => reallocate.value?.open(row),
    },
    {
      key: 'rollback',
      text: label('rollback'),
      auth: permit('JobPick', 'Rollback'),
      ifShow: row.locoutStatus === 30,
      onClick: () => rollback(row),
    },
    {
      key: 'snapshot',
      text: label('snapshot'),
      ifShow: !!row.ruleSnapshot,
      onClick: () => {
        Modal.info({
          title: label('snapshot'),
          content: row.ruleSnapshot,
          width: 680,
        });
      },
    },
  ];
}
defineExpose({ reload: refresh });
</script>
<template>
  <Grid>
    <template #sku="{ row }">
      <div class="truncate font-medium">{{ row.skuName }}</div>
      <div class="text-xs text-muted-foreground">
        {{ row.skuCode }}
      </div>
    </template>
    <template #status="{ row }">
      <JoeDictTag dict-code="LOCOUT_STATUS" :code="row.locoutStatus" />
    </template>
    <template #actions="{ row }">
      <JoeTableAction
        :actions="actions(row)"
        :has-permission="hasPermission"
        :max-visible="maxVisible ?? 2"
        :more-text="$t('common.action.more')"
        align="center"
      />
    </template>
    <template #empty>
      <Button v-if="failed" type="link" @click="refresh">
        {{ $t('common.message.retryHint') }}
      </Button>
      <span v-else>{{
        warehouseId || appliedFilters?.warehouseId
          ? $t('common.message.noMatches')
          : label('selectWarehouse')
      }}</span>
    </template>
  </Grid>
  <PickModal
    v-if="active"
    :row="active"
    @closed="active = undefined"
    @success="reload"
  />
  <ReasonModal
    v-if="reporting"
    :title="label('exception')"
    :save="exception"
    @closed="reporting = undefined"
    @success="reload"
  />
  <Reallocate ref="reallocate" @success="reload" />
</template>
