<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type { Entry } from '../locout-document-draft';

import type { ExtFieldConfigRow } from '#/api/basedata/ext-field-config/model';
import type { SkuCatalogDetail } from '#/api/basedata/sku/model';

import { computed, markRaw, onMounted, onScopeDispose, ref } from 'vue';

import { confirm, useVbenDrawer } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { $t } from '@joeable/core/locales';
import { message, Spin } from 'antdv-next';

import { getProduct } from '#/api/locout/order';
import {
  CountrySelect,
  CurrencySelect,
  SkuSelect,
} from '#/components/basedata';
import PropertyForm from '#/components/basedata/sku-property-form.vue';
import { scaled } from '#/utils/decimal';

import { proportional } from '../locout-document-draft';
import {
  date,
  decimal,
  dictionary,
  label,
  partner,
  text,
} from '../locout-document-fields';

const props = defineProps<{
  row?: Entry;
  warehouseId: string;
  entrusterId: string;
  assigned: boolean;
  job: boolean;
  readonly: boolean;
  fields: ExtFieldConfigRow[];
}>();
const emit = defineEmits<{ save: [line: Entry]; closed: [] }>();
const line = ref<Entry>({
  qcStatus: 'NORMAL',
  ...props.row,
  itemExtJson: { ...props.row?.itemExtJson },
});
const initial = JSON.stringify(line.value);
const product = ref<SkuCatalogDetail>();
const loading = ref(false);
const measures = props.job
  ? ({
      qty: 'taskQty',
      piece: 'taskPiece',
      gross: 'taskGrossWeight',
      net: 'taskNetWeight',
      volume: 'taskVolume',
    } as const)
  : ({
      qty: 'orderQty',
      piece: 'orderPiece',
      gross: 'orderGrossWeight',
      net: 'orderNetWeight',
      volume: 'orderVolume',
    } as const);
const pack = computed(
  () =>
    product.value?.packs.find((p) => p.packId === line.value.packId) ??
    line.value.packSnapshot,
);
const levels = computed(() => {
  const p = pack.value;
  if (!p) return [];
  return [
    { value: p.mainUnit, ratio: '1' },
    { value: p.innerUnit, ratio: p.innerQty },
    { value: p.outerUnit, ratio: p.outerQty },
    { value: p.palletUnit, ratio: p.palletQty },
  ]
    .filter(
      (level, index, all) =>
        level.value && all.findIndex((x) => x.value === level.value) === index,
    )
    .map((level) => ({ ...level, label: `${level.value} × ${level.ratio}` }));
});
function schema(): VbenFormSchema[] {
  const fixed = props.readonly || props.assigned;
  const data = product.value ?? line.value;
  const list: VbenFormSchema[] = [
    {
      component: markRaw(SkuSelect),
      label: label('skuId'),
      fieldName: 'skuId',
      modelPropName: 'value',
      rules: 'selectRequired',
      componentProps: {
        warehouseId: props.warehouseId,
        entrusterId: props.entrusterId,
        disabled: fixed,
      },
    },
    {
      ...partner(
        'shipperId',
        'SHIPPER',
        props.warehouseId,
        props.entrusterId,
        fixed,
        (option) => {
          line.value.shipperName = option.label;
        },
      ),
      rules: 'selectRequired',
    },
    partner('supplierId', 'SUPPLIER', props.warehouseId, props.entrusterId),
    {
      fieldName: 'packId',
      label: label('packId'),
      component: 'Select',
      rules: 'selectRequired',
      componentProps: {
        disabled: fixed,
        options: product.value?.packs.map((p) => ({
          label: p.packName,
          value: p.packId,
        })) ?? [{ label: line.value.packName, value: line.value.packId }],
      },
    },
    dictionary('qcStatus', 'QC_STATUS', true),
    text('barcode'),
    text('batchNo', 50),
    text('palletNo', 50),
    date('productionDate'),
    date('expiryDate'),
    {
      fieldName: 'countryCode',
      label: label('countryCode'),
      component: markRaw(CountrySelect),
      modelPropName: 'value',
    },
    {
      fieldName: 'pieceUnit',
      label: label('pieceUnit'),
      component: 'Select',
      componentProps: { options: levels.value, allowClear: true },
    },
    decimal(measures.piece),
    {
      ...decimal(measures.qty),
      rules: 'required',
      label: label(measures.qty) + (data.qtyUnit ? ` (${data.qtyUnit})` : ''),
    },
    decimal(measures.net),
    decimal(measures.gross),
    decimal(measures.volume),
    decimal('price'),
    {
      fieldName: 'currencyCode',
      label: label('currencyCode'),
      component: markRaw(CurrencySelect),
      modelPropName: 'value',
    },
    text('remark', 500),
  ];
  return list.map(
    (field) =>
      ('fieldName' in field && field.fieldName
        ? {
            ...field,
            defaultValue: Reflect.get(line.value, field.fieldName) ?? undefined,
            componentProps: {
              ...field.componentProps,
              ...(props.readonly ? { disabled: true } : {}),
            },
          }
        : field) as VbenFormSchema,
  );
}
let pending: AbortController | undefined;
let saved = false;
async function load(id: string | undefined, changed: boolean) {
  pending?.abort();
  product.value = undefined;
  if (!id) {
    loading.value = false;
    return;
  }
  pending = new AbortController();
  const { signal } = pending;
  loading.value = true;
  try {
    const sku = await getProduct(
      props.warehouseId,
      props.entrusterId,
      id,
      signal,
    );
    if (signal.aborted) return;
    product.value = sku;
    if (changed) {
      const selected =
        sku.packs.find((p) => p.packId === sku.packId) ?? sku.packs[0];
      Object.assign(line.value, {
        skuId: id,
        skuCode: sku.skuCode,
        skuName: sku.skuName,
        packId: selected?.packId,
        packSnapshot: selected,
        countryCode: sku.countryCode,
        barcode: undefined,
        pieceUnit: undefined,
      });
    }
    form.setState({ schema: schema() });
    if (changed)
      await form.setValues({
        packId: line.value.packId,
        countryCode: sku.countryCode,
        barcode: undefined,
        pieceUnit: undefined,
      });
  } finally {
    if (!signal.aborted) loading.value = false;
  }
}
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  schema: schema(),
  handleValuesChange(values, changed) {
    Object.assign(line.value, values);
    if (
      changed.includes('skuId') &&
      line.value.skuId !== product.value?.skuId
    ) {
      void load(line.value.skuId, true);
    }
    if (changed.includes('packId')) {
      form.setState({ schema: schema() });
      if (!levels.value.some((l) => l.value === line.value.pieceUnit))
        void form.setFieldValue('pieceUnit', undefined);
    }
    const previous = props.row;
    const qty = line.value[measures.qty];
    if (props.assigned && previous?.taskQty && changed.includes(measures.qty)) {
      for (const field of [
        'taskVolume',
        'taskNetWeight',
        'taskGrossWeight',
      ] as const) {
        if (previous[field])
          void form.setFieldValue(
            field,
            proportional(previous[field], qty, previous.taskQty),
          );
      }
      if (
        previous.taskPiece &&
        previous.pieceUnit === line.value.pieceUnit &&
        previous.packId === line.value.packId
      ) {
        void form.setFieldValue(
          'taskPiece',
          proportional(previous.taskPiece, qty, previous.taskQty),
        );
        return;
      }
    }
    if (changed.includes(measures.qty) || changed.includes('pieceUnit')) {
      const ratio = levels.value.find(
        (l) => l.value === line.value.pieceUnit,
      )?.ratio;
      if (ratio)
        void form.setFieldValue(
          measures.piece,
          proportional(line.value[measures.qty], '1', ratio),
        );
    }
  },
});
const [Drawer, drawer] = useVbenDrawer({
  title: label(props.job ? 'tasks' : 'items'),
  class: 'w-full sm:w-[920px] max-w-full',
  contentClass: '@container p-5',
  showConfirmButton: !props.readonly,
  confirmText: $t('common.action.save'),
  onClosed: () => emit('closed'),
  async onBeforeClose() {
    if (props.readonly || saved || JSON.stringify(line.value) === initial)
      return true;
    try {
      await confirm({
        title: $t('common.message.discardTitle'),
        content: $t('common.message.discardContent'),
        icon: 'warning',
      });
      return true;
    } catch {
      return false;
    }
  },
  async onConfirm(): Promise<void> {
    if (saved) return;
    const validation = await form.validate();
    if (loading.value || !product.value || !pack.value || !validation.valid)
      return;
    const sku = product.value;
    const p = pack.value;
    const qty = line.value[measures.qty];
    if (
      !qty ||
      scaled(qty) <= 0n ||
      (props.assigned &&
        line.value.availableQty &&
        scaled(qty) > scaled(line.value.availableQty))
    ) {
      message.warning(label('quantityHint'));
      return;
    }
    const missing = props.fields.find(
      (f) =>
        f.required &&
        ['', null, undefined].includes(
          line.value.itemExtJson[f.fieldName] as null | string | undefined,
        ),
    );
    if (missing) {
      message.warning($t('ui.formRules.required', [missing.displayName]));
      return;
    }
    const result = {
      ...line.value,
      skuCode: sku.skuCode,
      skuName: sku.skuName,
      skuModel: sku.skuModel,
      skuSpec: sku.skuSpec,
      hsCode: sku.hsCode,
      qtyUnit: sku.qtyUnit,
      volumeUnit: sku.volumeUnit,
      weightUnit: sku.weightUnit,
      packName: p.packName,
      packSnapshot: p,
      customerSkuCode: sku.customerSkuCode,
      totalAmount: proportional(line.value.price, qty, '1'),
    };
    if (saved) return;
    saved = true;
    emit('save', result);
    await drawer.close();
  },
});
onMounted(() => {
  drawer.open();
  if (!props.readonly && line.value.skuId) void load(line.value.skuId, false);
});
onScopeDispose(() => pending?.abort());
</script>
<template>
  <Drawer>
    <Spin :spinning="loading">
      <div
        v-if="product || line.skuName"
        class="mb-5 flex flex-wrap gap-4 rounded-md bg-muted p-3 text-sm"
      >
        <strong>{{ product?.skuName || line.skuName }}</strong>
        <span>{{ product?.skuCode || line.skuCode }}</span>
        <span>{{ product?.skuSpec || line.skuSpec }}</span>
        <span>{{ product?.skuModel || line.skuModel }}</span>
        <div>
          {{ label('hsCode') }}
          {{ product?.hsCode || line.hsCode || '—' }}
        </div>
        <div>
          {{ label('customsRecordNo') }}
          {{ product?.customsRecordNo || line.customsRecordNo || '—' }}
        </div>
        <div>
          {{ label('weightUnit') }}
          {{ product?.weightUnit || line.weightUnit || '—' }}
        </div>
        <div>
          {{ label('volumeUnit') }}
          {{ product?.volumeUnit || line.volumeUnit || '—' }}
        </div>
      </div>
      <Form />
      <PropertyForm
        v-if="fields.length"
        v-model="line.itemExtJson"
        :fields="fields"
        :readonly="readonly"
      />
    </Spin>
  </Drawer>
</template>
