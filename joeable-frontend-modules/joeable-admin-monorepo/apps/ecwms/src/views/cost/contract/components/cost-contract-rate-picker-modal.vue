<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import type { ContractRate, ContractWrite } from '#/api/cost/contract/model';
import type { RateOption } from '#/api/cost/rate/model';

import { computed, onMounted, watch } from 'vue';

import { useVbenModal } from '@vben/common-ui';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { usePageQuery } from '@joeable/core/hooks/use-page-query';
import { $t } from '@joeable/core/locales';
import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { Button } from 'antdv-next';

import { rateOptions } from '#/api/cost/rate';

import { dict, label, text } from '../../shared/terms/cost-term-fields';

const props = defineProps<{ contract: ContractWrite }>();
const emit = defineEmits<{ closed: []; add: [row: ContractRate] }>();
const { gridClass, loadingRows, proxyConfig, failed } = usePageQuery<
  Record<string, unknown>,
  RateOption
>((page, filters, signal) =>
  rateOptions(
    {
      ...filters,
      page: page.currentPage,
      pageSize: page.pageSize,
      warehouseId: props.contract.warehouseId,
      ieTag: props.contract.ieTag,
      currencyCode: props.contract.currencyCode,
    },
    signal,
  ),
);
const [Grid, grid] = useVbenVxeGrid<RateOption>({
  gridClass,
  formOptions: {
    showCollapseButton: false,
    schema: [text('keyword', 150), dict('costRateCode', 'COST_RATE_CODE')],
  },
  gridOptions: {
    height: 340,
    rowConfig: { keyField: 'costRateId' },
    cellConfig: { height: 52 },
    pagerConfig: {
      enabled: true,
      pageSize: 10,
      pageSizes: [10, 20, 50],
      pagerCount: 5,
    },
    toolbarConfig: { enabled: false },
    columns: [
      {
        field: 'rateName',
        title: label('rateName'),
        minWidth: 175,
        slots: { default: 'name' },
      },
      {
        field: 'costRateCode',
        title: label('costRateCode'),
        minWidth: 135,
        slots: { default: 'code' },
      },
      {
        field: 'costBasis',
        title: label('costBasis'),
        minWidth: 100,
        slots: { default: 'basis' },
      },
      {
        field: 'effectiveStartTime',
        title: label('effectiveStartTime'),
        width: 135,
      },
      {
        field: 'effectiveEndTime',
        title: label('effectiveEndTime'),
        width: 155,
      },
      {
        field: 'operation',
        title: $t('common.field.operation'),
        width: 112,
        fixed: 'right',
        slots: { default: 'actions' },
      },
    ],
    proxyConfig: proxyConfig((): Record<string, unknown> =>
      grid.formApi.getLatestSubmissionValues(),
    ),
  },
});
watch(loadingRows, (value) => grid.setLoading(value));
const selected = computed(
  () => new Set(props.contract.rates.map((row) => row.costRateId)),
);
function actions(row: RateOption): JoeTableActionItem[] {
  const added = selected.value.has(row.costRateId);
  return [
    {
      key: 'add',
      type: 'add',
      text: label(added ? 'added' : 'bind'),
      disabled: added,
      onClick: () => {
        if (!selected.value.has(row.costRateId))
          emit('add', {
            costRateId: row.costRateId,
            rateNo: row.rateNo,
            rateName: row.rateName,
            costRateCode: row.costRateCode,
            enabled: true,
            ratePriority: (props.contract.rates.length + 1) * 10,
          });
      },
    },
  ];
}
const [Modal, modal] = useVbenModal({
  title: label('addBinding'),
  class: 'w-[960px] max-w-[96vw]',
  showConfirmButton: false,
  cancelText: $t('common.action.close'),
  onClosed: () => emit('closed'),
});
onMounted(() => modal.open());
</script>
<template>
  <Modal>
    <Grid>
      <template #empty>
        <Button v-if="failed" type="link" @click="grid.query()">
          {{ $t('common.message.retryHint') }}
        </Button>
        <span v-else-if="!loadingRows">{{
          $t('common.message.noMatches')
        }}</span>
      </template>
      <template #name="{ row }">
        <div class="truncate">{{ row.rateName }}</div>
        <div class="truncate text-xs text-muted-foreground">
          {{ row.rateNo }}
        </div>
      </template>
      <template #code="{ row }">
        <JoeDictTag dict-code="COST_RATE_CODE" :code="row.costRateCode" />
      </template>
      <template #basis="{ row }">
        <JoeDictTag dict-code="COST_BASIS" :code="row.costBasis" />
      </template>
      <template #actions="{ row }">
        <JoeTableAction
          :actions="actions(row)"
          :more-text="$t('common.action.more')"
        />
      </template>
    </Grid>
  </Modal>
</template>
