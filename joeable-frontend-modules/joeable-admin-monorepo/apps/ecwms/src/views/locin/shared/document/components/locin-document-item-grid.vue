<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import type { Draft, Entry } from '../locin-document-draft';

import type { ExtFieldConfigRow } from '#/api/basedata/ext-field-config/model';

import { computed, ref } from 'vue';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { $t } from '@joeable/core/locales';
import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { Button } from 'antdv-next';

import { sumLines } from '../locin-document-draft';
import { label } from '../locin-document-fields';
import ItemDrawer from './locin-document-item-drawer.vue';

const props = defineProps<{
  job: boolean;
  readonly: boolean;
  assigned: boolean;
  fields: ExtFieldConfigRow[];
  busy: boolean;
}>();
const model = defineModel<Draft>({ required: true });
const active = ref<number>();
const rows = computed(() =>
  model.value.items.map((line, index) => ({ ...line, index })),
);
const amounts = props.job
  ? [
      'taskPiece',
      'taskQty',
      ...(props.readonly ? ['actQty', 'putQty', 'shortQty', 'forceTime'] : []),
      'taskGrossWeight',
      'taskVolume',
    ]
  : [
      'orderPiece',
      'orderQty',
      ...(props.readonly ? ['taskQty', 'availableQty'] : []),
      'orderGrossWeight',
      'orderVolume',
    ];
const measures = props.job
  ? ['taskPiece', 'taskQty', 'taskGrossWeight', 'taskVolume']
  : ['orderPiece', 'orderQty', 'orderGrossWeight', 'orderVolume'];
const units = ['pieceUnit', 'qtyUnit', 'weightUnit', 'volumeUnit'];
const totals = computed(() =>
  measures.map((key, i) => ({
    key,
    value: sumLines(
      model.value.items,
      key as keyof Entry,
      units[i] as keyof Entry,
    ),
  })),
);
const [Grid] = useVbenVxeGrid<Entry & { index: number }>({
  gridClass: 'p-0',
  gridOptions: {
    height: 'auto',
    minHeight: 120,
    border: true,
    cellConfig: { height: 56 },
    pagerConfig: { enabled: false },
    toolbarConfig: { enabled: false },
    columns: [
      { type: 'seq', width: 56 },
      {
        field: 'skuName',
        title: label('skuId'),
        minWidth: 180,
        align: 'left',
        slots: { default: 'sku' },
      },
      { field: 'shipperName', title: label('shipperId'), minWidth: 150 },
      { field: 'packName', title: label('packId'), minWidth: 135 },
      ...(props.readonly && props.job
        ? [
            {
              field: 'locinStatus',
              title: label('locinStatus'),
              minWidth: 132,
              slots: { default: 'status' },
            },
          ]
        : []),
      ...[
        'palletNo',
        'batchNo',
        ...amounts,
        'pieceUnit',
        'qtyUnit',
        'weightUnit',
        'volumeUnit',
        'productionDate',
        'expiryDate',
        'barcode',
        'price',
        'currencyCode',
        'totalAmount',
      ].map((field) => ({ field, title: label(field), minWidth: 125 })),
      {
        field: 'operation',
        title: $t('common.field.operation'),
        width: props.readonly ? 90 : 140,
        fixed: 'right',
        slots: { default: 'actions' },
      },
    ],
  },
});
function actions(index: number): JoeTableActionItem[] {
  return [
    {
      key: 'open',
      type: props.readonly ? 'view' : 'edit',
      text: $t(props.readonly ? 'common.action.detail' : 'common.action.edit'),
      onClick: () => {
        active.value = index;
      },
    },
    {
      key: 'delete',
      type: 'delete',
      text: $t('common.action.delete'),
      ifShow: !props.readonly,
      onClick: () => {
        model.value.items.splice(index, 1);
      },
    },
  ];
}
function save(item: Entry) {
  if (active.value === undefined) return;
  if (active.value < 0) model.value.items.push(item);
  else model.value.items.splice(active.value, 1, item);
}
</script>
<template>
  <div class="my-3 flex flex-wrap items-center justify-between gap-3">
    <Button
      v-if="!readonly && !assigned"
      type="primary"
      :disabled="busy || !model.warehouseId || !model.entrusterId"
      @click="active = -1"
    >
      {{ label('addLine') }}
    </Button>
    <span v-if="assigned && !readonly" class="text-muted-foreground">{{
      label('assignHint')
    }}</span>
    <div class="flex flex-wrap gap-4 text-xs text-muted-foreground">
      <div v-for="sum in totals" :key="sum.key">
        {{ label(sum.key) }}
        <strong class="text-foreground">{{ sum.value }}</strong>
      </div>
    </div>
  </div>
  <Grid :table-data="rows">
    <template #sku="{ row }">
      <div class="truncate font-medium">{{ row.skuName }}</div>
      <div class="text-xs text-muted-foreground">
        {{ row.skuCode }}
      </div>
    </template>
    <template #status="{ row }">
      <JoeDictTag dict-code="LOCIN_STATUS" :code="row.locinStatus" />
      <div v-if="row.forced" class="text-xs text-muted-foreground">
        {{ label('forced') }}
      </div>
    </template>
    <template #actions="{ row }">
      <JoeTableAction
        :actions="actions(row.index)"
        :max-visible="2"
        :more-text="$t('common.action.more')"
      />
    </template>
  </Grid>
  <ItemDrawer
    v-if="active !== undefined && model.entrusterId && model.warehouseId"
    :job="job"
    :warehouse-id="model.warehouseId"
    :entruster-id="model.entrusterId"
    :row="model.items[active]"
    :assigned="assigned"
    :readonly="readonly"
    :fields="fields"
    @save="save"
    @closed="active = undefined"
  />
</template>
