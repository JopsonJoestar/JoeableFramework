<script setup lang="ts">
import type { ReviewDetail, ReviewRow } from '#/api/locout/job-review/model';

import { onMounted } from 'vue';

import { useVbenDrawer } from '@vben/common-ui';

import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { Button } from 'antdv-next';

import { cancelReview, reviewPage } from '#/api/locout/job-review';

import {
  actionsColumn,
  ask,
  col,
  label,
  permit,
  useLocoutExecutionGrid,
} from '../../shared/execution/use-locout-execution-grid';

const props = defineProps<{ job: ReviewDetail }>();
const emit = defineEmits<{ closed: []; success: [] }>();
const { hasPermission } = useSysRights();
const { Grid, refresh, maxVisible, failed, loadingRows } =
  useLocoutExecutionGrid<ReviewRow>({
    title: 'records',
    query: reviewPage,
    keyField: 'locoutJobReviewItemId',
    jobId: props.job.locoutJobId,
    fixedWarehouseId: props.job.warehouseId,
    height: 410,
    columns: [
      col('reviewTime', 184),
      col('skuName', 160),
      col('batchNo'),
      col('reviewMode', 126, 'mode'),
      col('reviewPiece'),
      col('reviewQty'),
      col('qtyUnit'),
      col('loadQty'),
      col('locoutStatus', 130, 'status'),
      actionsColumn,
    ],
  });
function actions(row: ReviewRow) {
  return [
    {
      key: 'cancel',
      text: label('cancelReview'),
      auth: permit('JobReview', 'Cancel'),
      ifShow: row.locoutStatus === 50,
      onClick: () =>
        ask(label('cancelReview'), row.skuName, async () => {
          await cancelReview(row.warehouseId, [
            { id: row.locoutJobReviewItemId, version: row.version },
          ]);
          await refresh();
          emit('success');
        }),
    },
  ];
}
const [Drawer, drawer] = useVbenDrawer({
  title: props.job.locoutJobNo,
  class: 'w-full sm:w-[1020px] max-w-full',
  showConfirmButton: false,
  cancelText: label('close'),
  onClosed: () => emit('closed'),
});
onMounted(() => drawer.open());
</script>
<template>
  <Drawer>
    <Grid>
      <template #empty>
        <Button v-if="failed" type="link" @click="refresh">
          {{ $t('common.message.retryHint') }}
        </Button>
        <span v-else-if="!loadingRows">{{
          $t('common.message.noMatches')
        }}</span>
      </template>
      <template #mode="{ row }">
        <JoeDictTag dict-code="REVIEW_MODE" :code="row.reviewMode" />
      </template>
      <template #status="{ row }">
        <JoeDictTag dict-code="LOCOUT_STATUS" :code="row.locoutStatus" />
      </template>
      <template #actions="{ row }">
        <JoeTableAction
          :actions="actions(row)"
          :max-visible="maxVisible"
          :has-permission="hasPermission"
          :more-text="$t('common.action.more')"
          align="center"
        />
      </template>
    </Grid>
  </Drawer>
</template>
