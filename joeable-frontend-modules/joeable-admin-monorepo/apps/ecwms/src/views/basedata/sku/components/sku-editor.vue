<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type { SkuDetail } from '#/api/basedata/sku/model';
import type { EditorMode } from '#/components/basedata/use-catalog-editor';

import { computed, markRaw, nextTick, ref, useTemplateRef, watch } from 'vue';

import { useVbenForm } from '@joeable/core/adapter/form';
import { $t } from '@joeable/core/locales';
import { Button, Empty, message, Spin, Tabs } from 'antdv-next';

import { saveSku } from '#/api/basedata/sku';
import {
  CountrySelect,
  CustomerSelect,
  UnitSelect,
} from '#/components/basedata';
import { useProductFields } from '#/components/basedata/sku-properties';
import PropertyForm from '#/components/basedata/sku-property-form.vue';
import { useCatalogEditor } from '#/components/basedata/use-catalog-editor';

import { payload, skuDraft, validateSku } from '../sku-form';
import Packaging from './sku-packaging.vue';

const props = defineProps<{
  mode: EditorMode;
  row?: SkuDetail;
  initialClient?: string;
}>();
const emit = defineEmits<{ closed: [saved: boolean, again: boolean] }>();
const { model, submit, readonly, canClose, saving } = useCatalogEditor(
  props.mode,
  () => skuDraft(props.row, props.initialClient),
);
const creating = props.mode === 'create';
const tab = ref('measure');
const content = useTemplateRef<HTMLElement>('content');
const invalid = ref<number>();
const basic: VbenFormSchema[] = [
  {
    component: markRaw(CustomerSelect),
    modelPropName: 'value',
    fieldName: 'entrusterId',
    label: $t('goods.entruster'),
    rules: 'selectRequired',
    componentProps: { customerType: 'ENTRUSTER', disabled: !creating },
    defaultValue: model.value.entrusterId,
  },
  {
    component: 'Input',
    fieldName: 'skuCode',
    label: $t('goods.skuCode'),
    rules: 'required',
    defaultValue: model.value.skuCode,
    componentProps: { disabled: !creating, maxlength: 100 },
  },
  {
    component: 'Input',
    fieldName: 'skuName',
    label: $t('goods.skuName'),
    rules: 'required',
    defaultValue: model.value.skuName,
    componentProps: { disabled: readonly, maxlength: 255 },
  },
  {
    component: 'Input',
    fieldName: 'customerSkuCode',
    label: $t('goods.customerSkuCode'),
    defaultValue: model.value.customerSkuCode ?? undefined,
    componentProps: { disabled: readonly, maxlength: 100 },
  },
  {
    component: 'Input',
    fieldName: 'skuNameEn',
    label: $t('goods.skuNameEn'),
    defaultValue: model.value.skuNameEn ?? undefined,
    componentProps: { disabled: readonly, maxlength: 255 },
  },
  {
    component: 'Input',
    fieldName: 'helpCode',
    label: $t('goods.helpCode'),
    defaultValue: model.value.helpCode ?? undefined,
    componentProps: { disabled: readonly, maxlength: 255 },
  },
  {
    component: markRaw(UnitSelect),
    modelPropName: 'value',
    fieldName: 'qtyUnit',
    label: $t('goods.qtyUnit'),
    rules: 'selectRequired',
    defaultValue: model.value.qtyUnit,
    componentProps: { disabled: readonly },
  },
  {
    component: 'Switch',
    fieldName: 'gift',
    label: $t('goods.gift'),
    defaultValue: model.value.gift,
    componentProps: { disabled: readonly },
  },
];
function updateDraft(values: Record<string, unknown>) {
  Object.assign(model.value, values);
}
const [Form, form] = useVbenForm({
  schema: basic,
  handleValuesChange: updateDraft,
});
watch(
  () => model.value.entrusterId,
  () => {
    if (creating) model.value.skuExtJson = {};
  },
);
const { configs, loading, failed, retry } = useProductFields(
  () => model.value.entrusterId,
);
const fields = computed(() =>
  configs.value.filter((c) => (readonly ? c.detailVisible : c.formVisible)),
);
const tabs = computed(() =>
  ['measure', 'customs', 'stock', 'packs', 'barcodes', 'attributes'].map(
    (key) => {
      const count = new Map([
        ['attributes', fields.value.length],
        ['barcodes', model.value.barcodes.length],
        ['packs', model.value.packs.length],
      ]).get(key);
      return {
        key,
        label: `${$t(`goods.${key}`)}${count === undefined ? '' : ` (${count})`}`,
      };
    },
  ),
);
watch(tab, () => {
  invalid.value = undefined;
});
const physical = [
  {
    unit: 'sizeUnit',
    type: 'L',
    fields: ['skuLength', 'skuWidth', 'skuHeight'],
  },
  {
    unit: 'weightUnit',
    type: 'W',
    fields: ['convertedNetWeight', 'convertedGrossWeight'],
  },
  { unit: 'areaUnit', type: 'A', fields: ['convertedArea'] },
  { unit: 'volumeUnit', type: 'V', fields: ['convertedVolume'] },
] as const;
function decimal(
  fieldName:
    | 'maxStock'
    | 'minStock'
    | (typeof physical)[number]['fields'][number],
): VbenFormSchema {
  return {
    component: 'InputNumber',
    fieldName,
    label: $t(`goods.${fieldName}`),
    componentProps: {
      class: 'w-full',
      min: 0,
      precision: 6,
      stringMode: true,
      disabled: readonly,
    },
    defaultValue: model.value[fieldName] ?? undefined,
  };
}
const measure: VbenFormSchema[] = physical.flatMap(({ unit, type, fields }) => [
  {
    component: markRaw(UnitSelect),
    modelPropName: 'value',
    fieldName: unit,
    formItemClass: 'col-start-1',
    label: $t(`goods.${unit}`),
    componentProps: { unitType: type, disabled: readonly },
    defaultValue: model.value[unit] ?? undefined,
  },
  ...fields.map((field) => decimal(field)),
]);
const [MeasureForm] = useVbenForm({
  schema: measure,
  handleValuesChange: updateDraft,
});
const specs = {
  skuSpec: 255,
  skuModel: 255,
  hsCode: 20,
  brandName: 100,
  customsRecordNo: 100,
  skuCostType: 30,
};
const customs: VbenFormSchema[] = [
  {
    component: markRaw(CountrySelect),
    modelPropName: 'value',
    fieldName: 'countryCode',
    label: $t('goods.countryCode'),
    componentProps: { disabled: readonly },
    defaultValue: model.value.countryCode ?? undefined,
  },
  ...(Object.keys(specs) as (keyof typeof specs)[]).map(
    (fieldName): VbenFormSchema => ({
      component: 'Input',
      fieldName,
      label: $t(`goods.${fieldName}`),
      componentProps: { maxlength: specs[fieldName], disabled: readonly },
      defaultValue: model.value[fieldName] ?? undefined,
    }),
  ),
];
const [CustomsForm] = useVbenForm({
  schema: customs,
  handleValuesChange: updateDraft,
});
const stock: VbenFormSchema[] = [
  decimal('minStock'),
  decimal('maxStock'),
  {
    component: 'JoeDictSelect',
    fieldName: 'expiryType',
    formItemClass: 'col-start-1',
    label: $t('goods.expiryType'),
    componentProps: {
      dictCode: 'EXPIRY_TYPE',
      allowClear: true,
      disabled: readonly,
      placeholder: $t('goods.noExpiry'),
    },
    defaultValue: model.value.expiryType ?? undefined,
  },
  ...(['expiryDays', 'expiryWarningDays'] as const).map(
    (fieldName): VbenFormSchema => ({
      component: 'InputNumber',
      fieldName,
      label: $t(`goods.${fieldName}`),
      componentProps: {
        class: 'w-full',
        min: fieldName === 'expiryDays' ? 1 : 0,
        precision: 0,
      },
      defaultValue: model.value[fieldName] ?? undefined,
      dependencies: {
        triggerFields: ['expiryType'],
        resolve: ({ values }) => ({
          componentProps: { disabled: readonly || !values.expiryType },
        }),
      },
    }),
  ),
];
const [StockForm, stockForm] = useVbenForm({
  schema: stock,
  handleValuesChange(values, changed) {
    updateDraft(values);
    if (changed.includes('expiryType') && !values.expiryType) {
      void stockForm.setFieldValue('expiryDays', undefined);
      void stockForm.setFieldValue('expiryWarningDays', undefined);
    }
  },
});
const [RemarkForm] = useVbenForm({
  schema: [
    {
      component: 'Textarea',
      fieldName: 'remark',
      formItemClass: 'col-span-full',
      label: $t('common.field.remark'),
      componentProps: { maxlength: 500, rows: 2, disabled: readonly },
      defaultValue: model.value.remark ?? undefined,
    },
  ],
  handleValuesChange: updateDraft,
});
async function leave() {
  if (await canClose()) emit('closed', false, false);
}
async function save(again = false) {
  if (saving.value || failed.value || loading.value) return;
  const { valid } = await form.validate();
  if (!valid) return;
  Object.assign(model.value, await form.getValues());
  for (const field of fields.value) {
    if (field.required && field.controlType === 'SWITCH')
      model.value.skuExtJson[field.fieldName] ??= false;
  }
  const problem = validateSku(model.value, configs.value);
  if (problem) {
    if (problem.tab !== 'basic') tab.value = problem.tab;
    await nextTick();
    invalid.value = problem.index;
    const element = content.value?.querySelector<HTMLElement>(
      `[data-index="${problem.index}"]`,
    );
    element?.scrollIntoView({ block: 'center' });
    element?.querySelector('input')?.focus();
    message.warning(
      [problem.name, $t(`goods.${problem.error}`)].filter(Boolean).join(' · '),
    );
    return;
  }
  await submit(
    () => saveSku(payload(model.value, configs.value)),
    () => emit('closed', true, again),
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
          {{ $t(`goods.sku${mode}`) }}
        </h2>
        <span
          v-if="row"
          class="hidden truncate text-sm text-muted-foreground @[660px]:block"
        >
          {{ row.skuName }}
        </span>
      </div>
      <div v-if="!readonly" class="flex flex-wrap gap-2">
        <Button :disabled="saving" @click="leave">
          {{ $t('goods.cancel') }}
        </Button>
        <Button
          v-if="creating"
          :disabled="saving || loading || failed"
          @click="save(true)"
        >
          {{ $t('goods.again') }}
        </Button>
        <Button
          type="primary"
          :loading="saving"
          :disabled="loading || failed"
          @click="save()"
        >
          {{ $t('common.action.save') }}
        </Button>
      </div>
    </header>
    <div
      ref="content"
      class="min-h-0 flex-1 space-y-3 overflow-y-auto"
      :inert="saving"
    >
      <section class="card-box p-5">
        <h3 class="mb-5 text-sm font-semibold">
          {{ $t('common.field.basic') }}
        </h3>
        <Form />
        <Button v-if="failed" type="link" @click="retry">
          {{ $t('common.message.retryHint') }}
        </Button>
      </section>
      <section class="card-box p-5 pt-1">
        <Tabs v-model:active-key="tab" :items="tabs" />
        <div v-show="tab === 'measure'"><MeasureForm /></div>
        <div v-show="tab === 'customs'"><CustomsForm /></div>
        <div v-show="tab === 'stock'"><StockForm /></div>
        <Packaging
          v-if="tab === 'packs' || tab === 'barcodes'"
          v-model="model"
          :tab="tab"
          :readonly="readonly"
          :invalid="invalid"
        />
        <Spin v-if="tab === 'attributes'" :spinning="loading">
          <Empty
            v-if="!fields.length"
            :description="
              $t(model.entrusterId ? 'goods.noFields' : 'goods.chooseClient')
            "
          />
          <PropertyForm
            v-else
            :key="model.entrusterId"
            v-model="model.skuExtJson"
            :fields="fields"
            :readonly="readonly"
          />
        </Spin>
      </section>
      <div class="card-box p-5">
        <RemarkForm />
      </div>
    </div>
  </div>
</template>
