<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import type { WaveRow } from '#/api/locout/job-wave/model';

import { shallowRef } from 'vue';
import { useRoute } from 'vue-router';

import { Page } from '@vben/common-ui';
import { Plus } from '@vben/icons';

import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { Button } from 'antdv-next';

import { auditWave, cancelWave, wavePage } from '#/api/locout/job-wave';

import ReasonModal from '../shared/execution/components/locout-execution-reason-modal.vue';
import {
  actionsColumn,
  ask,
  col,
  label,
  permit,
  useLocoutExecutionGrid,
} from '../shared/execution/use-locout-execution-grid';
import GroupDrawer from './components/locout-job-wave-group-drawer.vue';
import WavePicks from './components/locout-job-wave-pick-drawer.vue';

defineOptions({ name: 'LocoutWave' });
const route = useRoute();
const { hasPermission } = useSysRights();
const grouping = shallowRef<string>();
const picking = shallowRef<WaveRow>();
const cancelling = shallowRef<WaveRow>();
const {
  Grid,
  warehouse,
  refresh,
  failed,
  loadingRows,
  appliedFilters,
  maxVisible,
} = useLocoutExecutionGrid<WaveRow>({
  initialWarehouse:
    typeof route.query.warehouseId === 'string'
      ? route.query.warehouseId
      : undefined,

  title: 'wave',
  query: wavePage,
  keyField: 'locoutJobWaveId',
  dict: 'WAVE_STATUS',
  columns: [
    col('locoutJobWaveNo', 237),
    col('waveStatus', 122, 'status'),
    col('jobCount', 95),
    col('entrusterName', 168),
    col('carrierName', 142),
    col('bonded', 98, 'bonded'),
    col('createTime', 175),
    col('startTime', 175),
    col('finishTime', 175),
    col('cancelReason'),
    actionsColumn,
  ],
});
async function openGrouping() {
  grouping.value = await warehouse();
}
function actions(row: WaveRow): JoeTableActionItem[] {
  const audit = label(row.waveStatus === 0 ? 'audit' : 'unaudit');
  const before = [0, 10].includes(row.waveStatus);
  return [
    {
      key: 'audit',
      auth: permit('JobWave', 'Audit'),
      text: audit,
      ifShow: before,
      onClick: () =>
        ask(audit, row.locoutJobWaveNo, async () => {
          await auditWave(row);
          await refresh();
        }),
    },
    {
      key: 'pick',
      auth: permit('JobWave', 'PickItems'),
      text: label('merged'),
      ifShow: [10, 50].includes(row.waveStatus),
      onClick: () => {
        picking.value = row;
      },
    },
    {
      key: 'cancel',
      auth: permit('JobWave', 'Cancel'),
      text: label('void'),
      ifShow: before,
      onClick: () => {
        cancelling.value = row;
      },
    },
  ];
}
async function cancel(reason: string) {
  if (cancelling.value) await cancelWave(cancelling.value, reason);
}
</script>
<template>
  <Page auto-content-height>
    <Grid>
      <template #toolbar-tools>
        <Button
          v-if="
            ['Candidates', 'Preview', 'Create'].every((key) =>
              hasPermission(permit('JobWave', key)),
            )
          "
          type="primary"
          :disabled="loadingRows"
          @click="openGrouping"
        >
          <template #icon><Plus class="size-4" /></template>
          <span>{{ label('newWave') }}</span>
        </Button>
      </template>
      <template #status="{ row }">
        <JoeDictTag dict-code="WAVE_STATUS" :code="row.waveStatus" />
      </template>
      <template #bonded="{ row }">
        {{ label(row.bonded ? 'bonded' : 'normal') }}
      </template>
      <template #actions="{ row }">
        <JoeTableAction
          :actions="actions(row)"
          :has-permission="hasPermission"
          :more-text="$t('common.action.more')"
          :max-visible="maxVisible ?? 2"
          align="center"
        />
      </template>
      <template #empty>
        <Button v-if="failed" type="link" @click="refresh">
          {{ $t('common.message.retryHint') }}
        </Button>
        <span v-else-if="!loadingRows">{{
          appliedFilters?.warehouseId
            ? $t('common.message.noMatches')
            : label('selectWarehouse')
        }}</span>
      </template>
    </Grid>
    <GroupDrawer
      v-if="grouping"
      :warehouse-id="grouping"
      @closed="grouping = undefined"
      @success="refresh"
    />
    <WavePicks
      v-if="picking"
      :wave="picking"
      @closed="picking = undefined"
      @success="refresh"
    />
    <ReasonModal
      v-if="cancelling"
      :title="label('void')"
      :save="cancel"
      @closed="cancelling = undefined"
      @success="refresh"
    />
  </Page>
</template>
