<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type { ReceiptDraft } from '../locin-job-act-measure';

import type { Measures } from '#/api/locin/job-act/model';
import type { Quality } from '#/api/locin/shared/operation/model';
import type { Amount } from '#/api/shared/amount';

import { computed, markRaw, onMounted, reactive } from 'vue';

import { useVbenDrawer } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { useEditorGuard } from '@joeable/core/hooks/use-editor-guard';
import { $t } from '@joeable/core/locales';
import { message } from 'antdv-next';

import { CountrySelect } from '#/components/basedata';
import { decimal, left, scaled } from '#/utils/decimal';

import {
  numberField,
  textField,
  title,
} from '../../shared/operation/locin-operation-fields';
import { estimate, pieceFor, qtyFor, total } from '../locin-job-act-measure';

const props = defineProps<{ row: ReceiptDraft }>();
const emit = defineEmits<{ closed: []; saved: [row: ReceiptDraft] }>();
const draft = reactive({ ...props.row });
const current = computed(() =>
  draft.quality === 'NORMAL' ? 'normal' : 'defective',
);
const quantity = computed(() => draft[current.value]);
const fieldPiece = computed(() =>
  draft.quality === 'NORMAL' ? 'normalPiece' : 'defectivePiece',
);
const before = computed(
  () =>
    scaled(draft.actQty) +
    (draft.quality === 'NORMAL' ? 0n : scaled(draft.normal)),
);
const pieces = computed(
  () =>
    pieceFor(draft, quantity.value, before.value) ?? draft[fieldPiece.value],
);
const gross = computed(() =>
  estimate(draft, total(draft), draft.taskGrossWeight),
);
const volume = computed(() => estimate(draft, total(draft), draft.taskVolume));
const net = computed(() => estimate(draft, total(draft), draft.taskNetWeight));
const qtyField = numberField(
  'qty',
  quantity.value,
  draft.decimalPlaces,
  true,
  (value: Amount | null) => {
    draft[current.value] = String(value ?? 0);
    if (pieceFor(draft, quantity.value) !== undefined)
      void form.setFieldValue('piece', pieces.value);
  },
);
const pieceField = numberField(
  'piece',
  pieces.value,
  6,
  true,
  (value: Amount | null) => {
    if (value === null) return;
    const qty = qtyFor(draft, value);
    if (qty === undefined) {
      draft[fieldPiece.value] = String(value);
    } else {
      draft[current.value] = qty;
      void form.setFieldValue('qty', qty);
    }
  },
);
const dates: VbenFormSchema[] = (['productionDate', 'expiryDate'] as const).map(
  (fieldName) => ({
    component: 'DatePicker',
    fieldName,
    label: title(fieldName),
    defaultValue: draft[fieldName],
    componentProps: { valueFormat: 'YYYY-MM-DD', class: 'w-full' },
  }),
);
const dimensions = ['grossWeight', 'netWeight', 'volume', 'area'] as const;
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  wrapperClass: 'grid-cols-1 @2xl:grid-cols-2',
  schema: [
    {
      component: 'JoeDictSelect',
      fieldName: 'qcStatus',
      label: title('qcStatus'),
      defaultValue: draft.quality,
      componentProps: { dictCode: 'QC_STATUS', allowClear: false },
      rules: 'required',
    },
    qtyField,
    pieceField,
    textField('palletNo', draft.palletNo),
    textField('batchNo', draft.batchNo),
    {
      component: markRaw(CountrySelect),
      fieldName: 'countryCode',
      label: title('countryCode'),
      defaultValue: draft.countryCode,
      modelPropName: 'value',
      componentProps: { allowClear: true },
    },
    ...dates,
    ...dimensions.map((key) => numberField(key, draft.measured[key])),
  ],
  async handleValuesChange(values, changed) {
    if (
      changed.includes('qcStatus') &&
      values.qcStatus &&
      values.qcStatus !== draft.quality
    ) {
      const opposite = quantity.value;
      draft.quality = values.qcStatus as Quality;
      if (!scaled(quantity.value))
        draft[current.value] = left(draft.quantity, opposite);
      await form.setValues({ qty: quantity.value, piece: pieces.value });
    }
  },
});
const guard = useEditorGuard(form);
const [Drawer, drawer] = useVbenDrawer({
  title: title('editReceipt'),
  class: 'w-full max-w-full sm:w-[760px]',
  contentClass: '@container p-5',
  onClosed: () => emit('closed'),
  onBeforeClose: guard.onBeforeClose,
  confirmText: $t('common.action.save'),
  onConfirm: (): Promise<void> =>
    guard.submit(
      drawer,
      async (values) => {
        draft[current.value] = String(values.qty);
        draft[fieldPiece.value] = String(values.piece);
        if (total(draft) <= 0n) {
          message.warning(title('positive'));
          throw new Error('Empty receipt');
        }
        const measured: Measures = {};
        for (const name of dimensions) {
          if (
            values[name] !== undefined &&
            values[name] !== null &&
            values[name] !== ''
          )
            measured[name] = String(values[name]);
        }
        return {
          ...draft,
          measured,
          palletNo: values.palletNo || undefined,
          batchNo: values.batchNo || undefined,
          productionDate: values.productionDate || undefined,
          expiryDate: values.expiryDate || undefined,
          countryCode: values.countryCode || undefined,
        };
      },
      (row) => emit('saved', row),
    ),
});
onMounted(() => drawer.open());
</script>
<template>
  <Drawer>
    <p class="mb-1 font-semibold">
      {{ draft.skuName }} · {{ draft.skuCode }} · {{ draft.shipperName }}
    </p>
    <p class="mb-3 text-sm text-muted-foreground">{{ title('splitHint') }}</p>
    <div class="mb-4 flex flex-wrap gap-4 rounded-md bg-muted p-3">
      <span>{{ title('scanned') }} {{ draft.quantity }}</span>
      <span>{{ title('normal') }} {{ draft.normal }}</span>
      <span>{{ title('defective') }} {{ draft.defective }}</span>
      <strong>{{ title('actual') }} {{ decimal(total(draft)) }}</strong>
    </div>
    <Form />
    <p class="text-xs text-muted-foreground">{{ title('measuredHint') }}</p>
    <p class="mt-2 text-sm">
      {{ title('estimated') }} · {{ title('grossWeight') }} {{ gross ?? '—' }} ·
      {{ title('netWeight') }} {{ net ?? '—' }} · {{ title('volume') }}
      {{ volume ?? '—' }}
    </p>
  </Drawer>
</template>
