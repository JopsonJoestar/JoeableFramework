<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';
import type { VxeTableGridOptions } from '@joeable/core/adapter/vxe-table';
import type { JoeTableActionItem } from '@joeable/ui';

import type { WorkEditor, WorkLine, WorkType } from '../locner-transfer';

import type { StockRow } from '#/api/stock/item/model';

import { computed, markRaw, watch } from 'vue';

import { VbenDescriptions, VbenDescriptionsItem } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { Button, Input, InputNumber, message } from 'antdv-next';

import { freeze, unfreeze } from '#/api/locner/frozen';
import { processMove, saveMove } from '#/api/locner/move';
import { WareBinSelect, WarehouseSelect } from '#/components/basedata';
import { useCatalogEditor } from '#/components/basedata/use-catalog-editor';
import StockSelect from '#/components/stock/stock-select.vue';
import { scaled } from '#/utils/decimal';
import { submissionKey } from '#/utils/submission-key';

import {
  documentNo,
  invalidQuantity,
  lineFromRecord,
  selectStock,
} from '../locner-transfer';

const props = defineProps<WorkEditor & { type: WorkType }>();
const emit = defineEmits<{ closed: [saved: boolean] }>();
const { hasPermission } = useSysRights();
const move = props.type === 'move';
const label = (key: string) => $t(`${props.type}.${key}`);
const record = props.record;
const transfer = record && 'locnerMoveId' in record ? record : undefined;
const held = record && 'locnerFrozenId' in record ? record : undefined;
const drafting = ['create', 'edit', 'reverse'].includes(props.action);
const partial = ['execute', 'unfreeze'].includes(props.action);
const reason = props.action === 'cancel' || props.action === 'unfreeze';
const reversing = props.action === 'reverse';
const canSelect =
  drafting && !reversing && hasPermission('Ecwms:Stock:Item:Details');
const title = record ? documentNo(record) : label('create');
const keyFor = submissionKey();
const initial = reversing ? transfer?.reverseItems : record?.items;
const { model, readonly, saving, submit, canClose } = useCatalogEditor(
  props.action === 'detail' ? 'detail' : 'edit',
  () => ({
    warehouseId: record?.warehouseId ?? props.warehouseId ?? '',
    type: reversing
      ? 'MANUAL'
      : (transfer?.locnerMoveType ?? held?.locnerFrozenType ?? 'MANUAL'),
    remark: reversing
      ? `${label('reverse')} · ${title}`
      : (record?.remark ?? ''),
    reason: '',
    targetWareBinId: '',
    lines: (initial ?? []).map((line) => lineFromRecord(line, drafting)),
  }),
);
const selected = computed<StockRow[]>({
  get: () => model.value.lines.map((line) => line.stock),
  set: (stocks) => {
    model.value.lines = selectStock(
      stocks,
      model.value.lines,
      model.value.targetWareBinId,
    );
  },
});

function schema(): VbenFormSchema[] {
  if (reason)
    return [
      {
        fieldName: 'reason',
        label: label('reason'),
        component: 'Input',
        rules: 'required',
        componentProps: { maxlength: 500 },
      },
    ];
  if (!drafting) return [];
  const values = model.value;
  const fields: VbenFormSchema[] = [
    {
      fieldName: 'warehouseId',
      label: $t('move.warehouse'),
      component: markRaw(WarehouseSelect),
      modelPropName: 'value',
      rules: 'selectRequired',
      defaultValue: values.warehouseId || undefined,
      componentProps: {
        allowClear: true,
        disabled: !!record || values.lines.length > 0,
      },
    },
    {
      fieldName: 'type',
      label: label('type'),
      component: 'JoeDictSelect',
      rules: 'selectRequired',
      defaultValue: values.type,
      componentProps: {
        dictCode: move ? 'LOCNER_MOVE_TYPE' : 'LOCNER_FROZEN_TYPE',
        allowClear: false,
        disabledCodes: move ? [] : ['COUNT'],
      },
    },
    {
      fieldName: 'remark',
      label: label('remark'),
      component: 'Input',
      rules: move ? undefined : 'required',
      componentProps: { maxlength: 500, allowClear: true },
      defaultValue: values.remark,
    },
  ];
  if (move) {
    fields.push({
      fieldName: 'targetWareBinId',
      label: $t('move.bulk'),
      component: markRaw(WareBinSelect),
      modelPropName: 'value',
      componentProps: {
        warehouseId: values.warehouseId,
        disabled: !values.warehouseId,
        allowClear: true,
      },
      defaultValue: values.targetWareBinId || undefined,
    });
  }
  return fields;
}
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  schema: schema(),
  handleValuesChange(values) {
    Object.assign(model.value, values);
  },
});
watch(
  () => model.value.warehouseId,
  async () => {
    if (move && drafting) {
      model.value.targetWareBinId = '';
      await form.setFieldValue('targetWareBinId', undefined);
    }
    form.setState({ schema: schema() });
  },
);
watch(
  () => model.value.lines.length > 0,
  () => form.setState({ schema: schema() }),
);

const columns: NonNullable<VxeTableGridOptions<WorkLine>['columns']> = [
  {
    field: 'stock.skuName',
    title: $t('move.item'),
    minWidth: 182,
    align: 'left',
    slots: { default: 'item' },
  },
  {
    field: 'stock.wareBinCode',
    title: $t(move ? 'move.source' : 'move.bin'),
    width: 145,
    slots: { default: 'position' },
  },
  { field: 'stock.shipperName', title: $t('move.shipper'), width: 132 },
  { field: 'stock.batchNo', title: $t('move.batch'), width: 130 },
  {
    field: 'stock.qcStatus',
    title: $t('move.quality'),
    width: 90,
    slots: { default: 'quality' },
  },
];
if (!drafting) {
  columns.push(
    {
      field: 'original',
      title: label(move ? 'planQty' : 'frozenQty'),
      width: 122,
    },
    {
      field: 'completed',
      title: label(move ? 'moveQty' : 'unfrozenQty'),
      width: 122,
    },
  );
  if (move)
    columns.push({ field: 'cancelled', title: label('cancelQty'), width: 112 });
}
columns.push(
  {
    field: 'remaining',
    title: drafting ? $t('move.free') : label('remaining'),
    width: 135,
  },
  {
    field: 'stock.qtyUnit',
    title: $t('move.unit'),
    width: 84,
    slots: { default: 'unit' },
  },
);
if (drafting || partial)
  columns.push({
    field: 'quantity',
    title: partial ? label('qty') : label(move ? 'planQty' : 'frozenQty'),
    minWidth: 145,
    slots: { default: 'quantity' },
  });
if (move)
  columns.push(
    {
      field: 'targetWareBinId',
      title: label('target'),
      minWidth: drafting ? 208 : 138,
      slots: { default: 'target' },
    },
    {
      field: 'targetPalletNo',
      title: label('targetPallet'),
      minWidth: 158,
      slots: { default: 'targetPallet' },
    },
  );
if (!move && !drafting)
  columns.push({
    field: 'releaseReason',
    title: label('unfrozenReason'),
    minWidth: 164,
  });
columns.push({
  field: 'stock.stockOriginId',
  title: $t('move.sourceKey'),
  width: 225,
});
if (drafting)
  columns.push({
    field: 'actions',
    title: $t('common.field.operation'),
    fixed: 'right',
    width: 92,
    slots: { default: 'actions' },
  });
const [Grid] = useVbenVxeGrid<WorkLine>({
  gridClass: 'p-0',
  gridOptions: {
    maxHeight: 475,
    showOverflow: false,
    columns,
    border: true,
    pagerConfig: { enabled: false },
    rowConfig: { isHover: true },
    cellConfig: { height: 58 },
  },
});
function actions(row: WorkLine): JoeTableActionItem[] {
  return [
    {
      key: 'remove',
      type: 'delete',
      text: $t('move.remove'),
      onClick: () => {
        model.value.lines = model.value.lines.filter(
          (line) => line.stock.stockItemId !== row.stock.stockItemId,
        );
      },
    },
  ];
}
function applyBin() {
  if (!model.value.targetWareBinId) {
    message.warning(label('targetRequired'));
    return;
  }
  for (const row of model.value.lines)
    row.targetWareBinId = model.value.targetWareBinId;
}
function setAll(useBalance: boolean) {
  for (const row of model.value.lines)
    row.quantity = useBalance ? row.remaining : '0';
}
async function leave() {
  if (await canClose()) emit('closed', false);
}
function write(lines: WorkLine[]) {
  const { warehouseId, type, remark, reason: note } = model.value;
  if (transfer && props.action === 'cancel') {
    const payload = {
      warehouseId,
      locnerMoveId: transfer.locnerMoveId,
      version: transfer.version,
      action: 'cancel' as const,
      reason: note,
    };
    return processMove({ ...payload, eventKey: keyFor(payload) });
  }
  if (transfer && props.action === 'execute') {
    const payload = {
      warehouseId,
      locnerMoveId: transfer.locnerMoveId,
      version: transfer.version,
      action: 'execute' as const,
      items: lines.map((line) => ({
        locnerMoveItemId: line.itemId ?? '',
        targetWareBinId: line.targetWareBinId ?? '',
        moveQty: String(line.quantity),
      })),
    };
    return processMove({ ...payload, eventKey: keyFor(payload) });
  }
  if (held) {
    const payload = {
      warehouseId,
      locnerFrozenId: held.locnerFrozenId,
      version: held.version,
      reason: note,
      items: lines.map((line) => ({
        locnerFrozenItemId: line.itemId ?? '',
        unfrozenQty: String(line.quantity),
      })),
    };
    return unfreeze({ ...payload, eventKey: keyFor(payload) });
  }
  if (move) {
    return saveMove({
      warehouseId,
      locnerMoveType: type,
      remark,
      ...(transfer && !reversing
        ? { locnerMoveId: transfer.locnerMoveId, version: transfer.version }
        : {}),
      items: lines.map((line) => ({
        stockItemId: line.stock.stockItemId ?? '',
        version: line.stock.version ?? 0,
        targetWareBinId: line.targetWareBinId ?? '',
        targetPalletNo: line.targetPalletNo || undefined,
        planQty: String(line.quantity),
      })),
    });
  }
  const payload = {
    warehouseId,
    locnerFrozenType: type,
    remark,
    items: lines.map((line) => ({
      stockItemId: line.stock.stockItemId ?? '',
      version: line.stock.version ?? 0,
      frozenQty: String(line.quantity),
    })),
  };
  return freeze({ ...payload, eventKey: keyFor(payload) });
}
async function save() {
  if (drafting || reason) {
    const { valid } = await form.validate();
    if (!valid) return;
    Object.assign(model.value, await form.getValues());
  }
  const rows = model.value.lines;
  if (
    props.action !== 'cancel' &&
    rows.some(
      (line) =>
        invalidQuantity(line, partial) ||
        (drafting &&
          (!line.stock.stockItemId ||
            line.stock.version === null ||
            line.stock.version === undefined)) ||
        (drafting &&
          move &&
          (!line.targetWareBinId ||
            (line.stock.wareBinId === line.targetWareBinId &&
              (line.stock.palletNo || '') === (line.targetPalletNo || '')))),
    )
  ) {
    message.warning($t('move.lineInvalid'));
    return;
  }
  const selectedRows = partial
    ? rows.filter((line) => scaled(line.quantity) > 0n)
    : rows;
  if (selectedRows.length === 0) {
    message.warning($t('move.empty'));
    return;
  }
  await submit(
    () => write(selectedRows),
    () => emit('closed', true),
  );
}
</script>
<template>
  <div class="@container flex h-full min-h-0 min-w-0 flex-col gap-3">
    <header
      class="card-box flex shrink-0 flex-wrap items-center justify-between gap-3 px-4 py-3"
    >
      <div class="flex min-w-0 items-center gap-3">
        <Button type="link" class="px-0" :disabled="saving" @click="leave">
          ← {{ $t('goods.back') }}
        </Button>
        <h2 class="truncate text-base font-semibold">
          {{ reversing ? label('reverse') : title }}
        </h2>
        <JoeDictTag
          v-if="transfer && !reversing"
          dict-code="LOCNER_MOVE_STATUS"
          :code="transfer.locnerMoveStatus"
        />
        <JoeDictTag
          v-if="held"
          dict-code="LOCNER_FROZEN_STATUS"
          :code="held.locnerFrozenStatus"
        />
      </div>
      <Button
        v-if="!readonly"
        type="primary"
        :loading="saving"
        :danger="action === 'cancel'"
        @click="save"
      >
        {{ drafting && move ? $t('common.action.save') : label(action) }}
      </Button>
    </header>
    <div class="min-h-0 flex-1 space-y-3 overflow-y-auto" :inert="saving">
      <section class="card-box p-5">
        <VbenDescriptions
          v-if="record && !drafting"
          :column="{ xs: 1, sm: 2, lg: 3, xl: 4 }"
        >
          <VbenDescriptionsItem :label="$t('move.warehouse')">
            {{ record.warehouseName }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="label('type')">
            <JoeDictTag
              v-if="transfer"
              dict-code="LOCNER_MOVE_TYPE"
              :code="transfer.locnerMoveType"
            />
            <JoeDictTag
              v-if="held"
              dict-code="LOCNER_FROZEN_TYPE"
              :code="held.locnerFrozenType"
            />
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="label('remark')">
            {{ record.remark || '—' }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem
            v-if="transfer?.cancelReason"
            :label="label('reason')"
          >
            {{ transfer.cancelReason }}
          </VbenDescriptionsItem>
        </VbenDescriptions>
        <Form v-if="drafting || reason" />
        <p
          v-if="action === 'cancel'"
          class="text-muted-foreground mt-2 text-sm"
        >
          {{ label('cancelNote') }}
        </p>
        <p v-else-if="reversing" class="text-muted-foreground mt-2 text-sm">
          {{ label('reverseHint') }}
        </p>
        <p v-else-if="drafting" class="text-muted-foreground mt-2 text-sm">
          {{ label(move ? 'applyNote' : 'note') }}
        </p>
        <p
          v-else-if="held?.locnerCountId"
          class="text-muted-foreground mt-2 text-sm"
        >
          {{ label('count') }}
        </p>
        <p v-else-if="partial" class="text-muted-foreground mt-2 text-sm">
          {{ $t('move.zeroHint') }}
        </p>
      </section>
      <section class="card-box p-4">
        <div class="mb-3 flex flex-wrap items-center gap-3">
          <h3 class="text-sm font-semibold">
            {{ $t('move.items') }} ({{ model.lines.length }})
          </h3>
          <template v-if="canSelect">
            <StockSelect
              v-if="model.warehouseId"
              :key="model.warehouseId"
              v-model:value="selected"
              :warehouse-id="model.warehouseId"
              :stock-item-id="stockItemId"
            />
            <span v-else class="text-muted-foreground text-sm">{{
              $t('move.selectWarehouse')
            }}</span>
          </template>
          <Button
            v-if="move && drafting"
            :disabled="!model.targetWareBinId || !model.lines.length"
            @click="applyBin"
          >
            {{ label('apply') }}
          </Button>
          <template v-if="partial">
            <Button @click="setAll(true)">{{ $t('move.all') }}</Button>
            <Button @click="setAll(false)">{{ $t('move.clear') }}</Button>
          </template>
        </div>
        <Grid :table-data="model.lines">
          <template #item="{ row }">
            <div class="truncate font-medium">{{ row.stock.skuName }}</div>
            <div class="text-xs text-muted-foreground">
              {{ row.stock.skuCode }}
            </div>
          </template>
          <template #position="{ row }">
            <div class="font-medium">{{ row.stock.wareBinCode }}</div>
            <div class="text-xs text-muted-foreground">
              {{ row.stock.palletNo || $t('move.loose') }}
            </div>
          </template>
          <template #unit="{ row }">
            {{ row.stock.qtyUnitName || row.stock.qtyUnit }}
          </template>
          <template #quality="{ row }">
            <JoeDictTag dict-code="QC_STATUS" :code="row.stock.qcStatus" />
          </template>
          <template #quantity="{ row }">
            <InputNumber
              v-model:value="row.quantity"
              :min="0"
              :disabled="partial && scaled(row.remaining) === 0n"
              :precision="6"
              string-mode
              class="w-full"
            />
          </template>
          <template #target="{ row }">
            <WareBinSelect
              v-if="drafting"
              v-model:value="row.targetWareBinId"
              :warehouse-id="model.warehouseId"
            />
            <span v-else>{{ row.targetWareBinCode }}</span>
          </template>
          <template #targetPallet="{ row }">
            <Input
              v-if="drafting"
              v-model:value="row.targetPalletNo"
              :maxlength="50"
              allow-clear
              :placeholder="$t('move.loose')"
            />
            <span v-else>{{ row.targetPalletNo || $t('move.loose') }}</span>
          </template>
          <template #actions="{ row }">
            <JoeTableAction
              :actions="actions(row)"
              :has-permission="hasPermission"
            />
          </template>
        </Grid>
      </section>
    </div>
  </div>
</template>
