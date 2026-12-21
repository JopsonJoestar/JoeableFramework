<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import type { PriceRange, RateRow } from '#/api/cost/rate/model';
import type { EditorMode } from '#/components/basedata/use-catalog-editor';

import { computed, markRaw, onMounted, watch } from 'vue';

import { useVbenDrawer } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { $t } from '@joeable/core/locales';
import { JoeTableAction } from '@joeable/ui';
import { Button, Input, InputNumber, message } from 'antdv-next';

import { saveRate } from '#/api/cost/rate';
import { UnitSelect } from '#/components/basedata';
import { useCatalogEditor } from '#/components/basedata/use-catalog-editor';

import {
  conditions,
  currency,
  dict,
  label,
  numberField,
  populate,
  text,
  validity,
  warehouse,
} from '../../shared/terms/cost-term-fields';
import {
  rateDraft,
  ratePayload,
  tiered,
  unitRequired,
} from '../cost-rate-draft';

const props = defineProps<{ mode: EditorMode; row?: RateRow }>();
const emit = defineEmits<{ closed: [saved: boolean] }>();
const { model, readonly, canClose, submit, saving } = useCatalogEditor(
  props.mode,
  () => rateDraft(props.row),
);
const tier = computed(() => tiered(model.value.formulaCode));
const rent = computed(() => model.value.businessNodes.includes('STORAGE'));
const fixed = props.mode !== 'create';
function schema() {
  const basis = model.value.costBasis;
  let unitType: string | undefined;
  if (['GROSS', 'NET'].includes(basis)) unitType = 'W';
  if (basis === 'VOLUME') unitType = 'V';
  if (basis === 'PIECE') unitType = 'Q';
  return populate(
    [
      text('rateNo', 60, true, fixed),
      text('rateName', 150, true),
      { ...warehouse(fixed), rules: 'selectRequired' },
      dict('costRateCode', 'COST_RATE_CODE', true),
      dict('ieTag', 'COST_DIRECTION', true),
      { ...currency(), rules: 'selectRequired' },
      ...validity(),
      {
        fieldName: 'enabled',
        label: $t('common.field.status'),
        component: 'Switch',
        componentProps: { disabled: fixed },
      },
      {
        component: 'JoeDictSelect',
        fieldName: 'businessNodes',
        label: label('businessNodes'),
        componentProps: { multiple: true, dictCode: 'COST_NODE' },
        rules: 'required',
        formItemClass: 'col-span-full',
      },
      dict('costMode', 'COST_MODE'),
      dict('costBasis', 'COST_BASIS', true),
      ...(unitRequired(basis)
        ? [
            {
              component: markRaw(UnitSelect),
              modelPropName: 'value',
              fieldName: 'costUnit',
              label: label('costUnit'),
              componentProps: { unitType },
              rules: 'selectRequired',
            },
          ]
        : []),
      dict('chargeScope', 'CHARGE_SCOPE', true),
      dict('formulaCode', 'COST_FORMULA', true),
      ...(tier.value ? [] : [numberField('price')]),
      numberField('minimumAmount', false, false),
      ...conditions(),
      { ...text('remark', 500), formItemClass: 'col-span-full' },
    ],
    {
      ...model.value,
      bonded:
        model.value.bonded === undefined
          ? undefined
          : Number(model.value.bonded),
    },
    readonly,
  );
}
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  schema: schema(),
  handleValuesChange(values) {
    const { bonded, ...data } = values;
    Object.assign(model.value, data);
    model.value.bonded = bonded === undefined ? undefined : bonded === 1;
  },
});
watch([tier, () => model.value.costBasis], () =>
  form.setState({ schema: schema() }),
);
watch(
  () => [model.value.costBasis, model.value.costMode],
  () => {
    if (readonly) return;
    const { costBasis, costMode } = model.value;
    if (costMode === 'ORDER' || costBasis === 'ORDER' || costBasis === 'JOB')
      void form.setFieldValue('chargeScope', 'JOB');
    if (costBasis === 'FIXED') void form.setFieldValue('formulaCode', 'FIXED');
  },
);
const [Ranges] = useVbenVxeGrid<PriceRange>({
  gridClass: 'p-0',
  gridOptions: {
    height: 220,
    cellConfig: { height: 54 },
    pagerConfig: { enabled: false },
    toolbarConfig: { enabled: false },
    columns: [
      { type: 'seq', width: 48 },
      ...['rangeStart', 'rangeEnd', 'price', 'remark'].map((field) => ({
        field,
        title: label(field),
        minWidth: 138,
        slots: { default: field },
      })),
      {
        field: 'operation',
        title: $t('common.field.operation'),
        width: 80,
        fixed: 'right',
        visible: !readonly,
        slots: { default: 'actions' },
      },
    ],
  },
});
function remove(index: number): JoeTableActionItem[] {
  return [
    {
      key: 'delete',
      type: 'delete',
      text: $t('common.action.delete'),
      onClick: () => {
        model.value.ranges.splice(index, 1);
      },
    },
  ];
}
function add() {
  const ranges = model.value.ranges;
  const last = ranges.at(-1);
  if (last && (last.rangeEnd === undefined || last.rangeEnd === null)) {
    message.warning(label('finishRange'));
    return;
  }
  ranges.push({ rangeStart: last?.rangeEnd ?? 0, price: 0 });
}
let saved = false;
const [Drawer, drawer] = useVbenDrawer({
  title: label('Rate'),
  class: 'w-full sm:w-[1000px] max-w-full',
  contentClass: '@container p-5',
  showConfirmButton: !readonly,
  confirmText: $t('common.action.save'),
  onClosed: () => emit('closed', saved),
  onBeforeClose: canClose,
  async onConfirm() {
    const { valid } = await form.validate();
    if (!valid || saving.value) return;
    const { bonded, ...values } = await form.getValues();
    Object.assign(model.value, values, {
      bonded: bonded === undefined ? undefined : bonded === 1,
    });
    if (tier.value && model.value.ranges.length === 0) {
      message.warning(label('missingRange'));
      return;
    }
    const id = props.row
      ? { costRateId: props.row.costRateId, version: props.row.version }
      : undefined;
    drawer.lock();
    try {
      await submit(
        () => saveRate(ratePayload(model.value), id),
        () => {
          saved = true;
        },
      );
    } finally {
      drawer.unlock();
    }
    if (saved) await drawer.close();
  },
});
onMounted(() => drawer.open());
</script>
<template>
  <Drawer>
    <Form />
    <p class="mb-3 text-sm text-muted-foreground">
      {{ label(rent ? 'rentScopeHint' : 'jobHint') }}
    </p>
    <section v-if="tier">
      <div class="mb-2 flex flex-wrap items-center justify-between gap-2">
        <strong>{{ label('tiers') }}</strong>
        <Button v-if="!readonly" @click="add">{{ label('addRange') }}</Button>
      </div>
      <p class="mb-3 text-xs text-muted-foreground">{{ label('rangeHint') }}</p>
      <Ranges :table-data="model.ranges">
        <template #rangeStart="{ row: range }">
          <InputNumber
            v-model:value="range.rangeStart"
            :disabled="readonly"
            :min="0"
            :precision="6"
            string-mode
            class="w-full"
          />
        </template>
        <template #rangeEnd="{ row: range }">
          <InputNumber
            v-model:value="range.rangeEnd"
            :disabled="readonly"
            :min="0"
            :precision="6"
            string-mode
            :placeholder="label('openEnded')"
            class="w-full"
          />
        </template>
        <template #price="{ row: range }">
          <InputNumber
            v-model:value="range.price"
            :disabled="readonly"
            :min="0"
            :precision="6"
            string-mode
            class="w-full"
          />
        </template>
        <template #remark="{ row: range }">
          <Input
            v-model:value="range.remark"
            :disabled="readonly"
            :maxlength="500"
          />
        </template>
        <template #actions="{ rowIndex }">
          <JoeTableAction
            :actions="remove(rowIndex)"
            :more-text="$t('common.action.more')"
          />
        </template>
      </Ranges>
    </section>
  </Drawer>
</template>
