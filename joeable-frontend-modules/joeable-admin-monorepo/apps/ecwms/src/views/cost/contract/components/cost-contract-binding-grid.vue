<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import type { ContractRate, ContractWrite } from '#/api/cost/contract/model';

import { ref } from 'vue';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { JoeDictSelect, JoeDictTag, JoeTableAction } from '@joeable/ui';
import {
  Button,
  Input,
  InputNumber,
  message,
  Select,
  Switch,
} from 'antdv-next';

import { label } from '../../shared/terms/cost-term-fields';
import RatePicker from './cost-contract-rate-picker-modal.vue';
const props = defineProps<{ readonly: boolean }>();
const model = defineModel<ContractWrite>({ required: true });
const picker = ref(false);
const { hasPermission } = useSysRights();
function open() {
  if (
    !model.value.warehouseId ||
    !model.value.currencyCode ||
    !model.value.ieTag
  ) {
    message.warning(label('bindingScope'));
    return;
  }
  picker.value = true;
}
const [Grid] = useVbenVxeGrid<ContractRate>({
  gridClass: 'p-0',
  gridOptions: {
    height: 290,
    pagerConfig: { enabled: false },
    toolbarConfig: { enabled: false },
    cellConfig: { height: 56 },
    rowConfig: { keyField: 'costRateId' },
    columns: [
      {
        field: 'rateName',
        title: label('rateName'),
        align: 'left',
        minWidth: 180,
        slots: { default: 'name' },
      },
      {
        field: 'costRateCode',
        title: label('costRateCode'),
        minWidth: 136,
        slots: { default: 'code' },
      },
      {
        field: 'ratePriority',
        title: label('ratePriority'),
        minWidth: 110,
        slots: { default: 'priority' },
      },
      {
        field: 'enabled',
        title: $t('common.field.status'),
        width: 82,
        slots: { default: 'enabled' },
      },
      {
        field: 'jobMode',
        title: label('jobMode'),
        minWidth: 150,
        slots: { default: 'job' },
      },
      {
        field: 'bonded',
        title: label('bonded'),
        minWidth: 115,
        slots: { default: 'bonded' },
      },
      {
        field: 'skuCostType',
        title: label('skuCostType'),
        minWidth: 152,
        slots: { default: 'sku' },
      },
      {
        field: 'remark',
        title: label('remark'),
        minWidth: 150,
        slots: { default: 'remark' },
      },
      {
        field: 'operation',
        title: $t('common.field.operation'),
        width: 78,
        fixed: 'right',
        visible: !props.readonly,
        slots: { default: 'actions' },
      },
    ],
  },
});
const bondedOptions = [
  { label: label('ordinary'), value: 0 },
  { label: label('bondedOption'), value: 1 },
];
function actions(row: ContractRate): JoeTableActionItem[] {
  return [
    {
      key: 'remove',
      type: 'delete',
      text: label('remove'),
      onClick: () => {
        model.value.rates = model.value.rates.filter(
          (item) => item.costRateId !== row.costRateId,
        );
      },
    },
  ];
}
function updateBonded(row: ContractRate, value: unknown) {
  row.bonded = value === undefined ? undefined : value === 1;
}
</script>
<template>
  <div class="my-3 flex flex-wrap items-center justify-between gap-2">
    <span class="text-xs text-muted-foreground">{{
      label('priorityHint')
    }}</span>
    <Button
      v-if="!readonly && hasPermission('Ecwms:Cost:Rate:Options')"
      type="primary"
      @click="open"
    >
      {{ label('addBinding') }}
    </Button>
  </div>
  <Grid :table-data="model.rates">
    <template #name="{ row }">
      <div class="truncate">{{ row.rateName }}</div>
      <div class="truncate text-xs text-muted-foreground">
        {{ row.rateNo }}
      </div>
    </template>
    <template #code="{ row }">
      <JoeDictTag dict-code="COST_RATE_CODE" :code="row.costRateCode" />
    </template>
    <template #priority="{ row }">
      <InputNumber
        v-model:value="row.ratePriority"
        class="w-full"
        :min="0"
        :precision="0"
        :disabled="readonly"
      />
    </template>
    <template #enabled="{ row }">
      <Switch v-model:checked="row.enabled" :disabled="readonly" />
    </template>
    <template #job="{ row }">
      <JoeDictSelect
        v-model="row.jobMode"
        dict-code="JOB_MODE"
        allow-clear
        :disabled="readonly"
      />
    </template>
    <template #bonded="{ row }">
      <Select
        class="w-full"
        :value="row.bonded == null ? undefined : Number(row.bonded)"
        :options="bondedOptions"
        :disabled="readonly"
        allow-clear
        @update:value="(v) => updateBonded(row, v)"
      />
    </template>
    <template #sku="{ row }">
      <Input
        v-model:value="row.skuCostType"
        :maxlength="30"
        :disabled="readonly"
      />
    </template>
    <template #remark="{ row }">
      <Input v-model:value="row.remark" :maxlength="500" :disabled="readonly" />
    </template>
    <template #actions="{ row }">
      <JoeTableAction
        :actions="actions(row)"
        :more-text="$t('common.action.more')"
      />
    </template>
  </Grid>
  <RatePicker
    v-if="picker"
    :contract="model"
    @add="(row) => model.rates.push(row)"
    @closed="picker = false"
  />
</template>
