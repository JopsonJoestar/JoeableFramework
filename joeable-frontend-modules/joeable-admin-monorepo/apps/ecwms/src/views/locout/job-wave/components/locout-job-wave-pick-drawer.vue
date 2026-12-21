<script setup lang="ts">
import type { PickRow } from '#/api/locout/job-pick/model';
import type { WaveRow } from '#/api/locout/job-wave/model';

import { onMounted, onScopeDispose, shallowRef } from 'vue';

import { useVbenDrawer } from '@vben/common-ui';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { JoeTableAction } from '@joeable/ui';
import { Button } from 'antdv-next';

import { wavePickItems } from '#/api/locout/job-wave';

import PickModal from '../../job-pick/components/locout-job-pick-modal.vue';
import {
  actionsColumn,
  col,
  label,
  permit,
} from '../../shared/execution/use-locout-execution-grid';

const props = defineProps<{ wave: WaveRow }>();
const emit = defineEmits<{ closed: []; success: [] }>();
const { hasPermission } = useSysRights();
const active = shallowRef<PickRow>();
const [Drawer, drawer] = useVbenDrawer({
  class: 'w-full sm:w-[1050px] max-w-full',
  contentClass: '@container p-4',
  title: props.wave.locoutJobWaveNo,
  onOpened: reload,
  onClosed: () => emit('closed'),
  showConfirmButton: false,
  cancelText: label('close'),
});
const [Grid, grid] = useVbenVxeGrid<PickRow>({
  tableTitle: label('merged'),
  gridOptions: {
    height: 440,
    pagerConfig: { enabled: false },
    rowConfig: { keyField: 'groupId' },
    columns: [
      col('wareBinCode'),
      col('skuName', 156),
      col('skuCode'),
      col('shipperName'),
      col('batchNo'),
      col('palletNo'),
      col('members', 106, 'members'),
      col('planQty'),
      col('qtyUnit', 88),
      col('planPiece'),
      actionsColumn,
    ],
  },
});
let request: AbortController | undefined;
async function reload() {
  request?.abort();
  request = new AbortController();
  const { signal } = request;
  grid.setLoading(true);
  try {
    const rows = await wavePickItems(
      props.wave.warehouseId,
      props.wave.locoutJobWaveId,
      signal,
    );
    if (!signal.aborted) await grid.grid.loadData(rows);
  } finally {
    if (!signal.aborted) grid.setLoading(false);
  }
}
function actions(row: PickRow) {
  return [
    {
      key: 'pick',
      auth: permit('JobPick', 'Confirm'),
      text: label('confirmPick'),
      ifShow: [10, 50].includes(props.wave.waveStatus),
      onClick: () => {
        active.value = row;
      },
    },
  ];
}
onMounted(() => drawer.open());
onScopeDispose(() => request?.abort());
</script>
<template>
  <Drawer>
    <Grid>
      <template #toolbar-tools>
        <Button @click="reload">
          {{ $t('common.action.refresh') }}
        </Button>
      </template>
      <template #members="{ row }">{{ row.members?.length }}</template>
      <template #actions="{ row }">
        <JoeTableAction
          :actions="actions(row)"
          :has-permission="hasPermission"
          :more-text="$t('common.action.more')"
          align="center"
        />
      </template>
    </Grid>
  </Drawer>
  <PickModal
    v-if="active"
    :row="active"
    @closed="active = undefined"
    @success="
      emit('success');
      reload();
    "
  />
</template>
