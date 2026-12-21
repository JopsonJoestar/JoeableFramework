<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type { BillAction, BillItem, BillRow } from '#/api/cost/bill/model';

import { onMounted } from 'vue';

import { useVbenModal } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { useEditorGuard } from '@joeable/core/hooks/use-editor-guard';
import { $t } from '@joeable/core/locales';
import { message } from 'antdv-next';

import { adjustBill, updateStatus } from '#/api/cost/bill';
import { submissionKey } from '#/utils/submission-key';

import {
  dateField,
  label,
  numberField,
  textField,
} from '../../shared/billing/cost-billing-fields';
import { money } from '../cost-bill-actions';

const props = defineProps<{
  bill: BillRow;
  action: 'adjust' | BillAction;
  item?: BillItem;
}>();
const emit = defineEmits<{ closed: []; success: [id?: string] }>();
const { action, bill } = props;
const fields: VbenFormSchema[] = [];
if (action === 'confirm' || action === 'dispute')
  fields.push(textField('contactName', action === 'confirm'));
if (action === 'confirm') fields.push(dateField('confirmDate'));
if (action === 'adjust') {
  fields.push(
    numberField('adjustAmount', bill.decimalPlaces),
    textField('adjustReason', true, 255, true),
  );
} else {
  fields.push(
    textField(
      'remark',
      action === 'cancel' || action === 'dispute' || bill.costStatus === 30,
      action === 'cancel' ? 255 : 500,
      true,
    ),
  );
}
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  wrapperClass: 'grid-cols-1',
  schema: fields,
});
const guard = useEditorGuard(form);
const keyFor = submissionKey();
const [Modal, modal] = useVbenModal({
  title: label(action),
  contentClass: '@container p-5',
  onClosed: () => emit('closed'),
  onBeforeClose: guard.onBeforeClose,
  onConfirm: (): Promise<void> =>
    guard.submit(
      modal,
      async (values) => {
        const ids = {
          costId: bill.costId,
          warehouseId: bill.warehouseId,
          version: bill.version,
        };
        if (action === 'adjust' && props.item) {
          const data = {
            ...ids,
            costItemId: props.item.costItemId,
            adjustAmount: values.adjustAmount,
            adjustReason: values.adjustReason,
          };
          return adjustBill({ ...data, eventKey: keyFor(data) });
        }
        if (action !== 'adjust')
          await updateStatus(action, {
            ...ids,
            remark: values.remark,
            contactName: values.contactName,
            confirmDate: values.confirmDate,
          });
        return undefined;
      },
      (id) => {
        message.success($t('common.message.saved'));
        emit('success', id);
      },
    ),
});
onMounted(() => modal.open());
</script>
<template>
  <Modal>
    <p class="mb-3 font-medium">
      {{ bill.costNo }} ·
      {{
        money(
          props.item?.amount ??
            (bill.ieTag === 1 ? bill.incomeAmount : bill.expenseAmount),
          bill.decimalPlaces,
        )
      }}
      {{ bill.currencyCode }}
    </p>
    <p v-if="action === 'adjust'" class="text-muted-foreground mb-4">
      {{ label('adjustHint') }}
    </p>
    <Form />
  </Modal>
</template>
