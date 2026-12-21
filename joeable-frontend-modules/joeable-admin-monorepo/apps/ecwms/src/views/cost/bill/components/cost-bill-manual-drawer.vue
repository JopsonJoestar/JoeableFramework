<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type { BillRow, ManualOption } from '#/api/cost/bill/model';
import type { ContractOption } from '#/api/cost/contract/model';

import { computed, markRaw, onMounted, ref, shallowRef, watch } from 'vue';

import { useVbenDrawer } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { useEditorGuard } from '@joeable/core/hooks/use-editor-guard';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { message } from 'antdv-next';

import { addManual, manualOptions } from '#/api/cost/bill';
import { contractOptions } from '#/api/cost/contract';
import { CustomerSelect } from '#/components/basedata';
import { submissionKey } from '#/utils/submission-key';

import {
  billAuth,
  contractChoices,
  dateField,
  dict,
  label,
  numberField,
  textField,
  warehouse,
} from '../../shared/billing/cost-billing-fields';

const props = defineProps<{ bill?: BillRow; warehouseId?: string }>();
const emit = defineEmits<{ closed: []; success: [id: string] }>();
const { bill } = props;
const { hasPermission } = useSysRights();
const canAgree = hasPermission(billAuth('ManualAmount'));
const canUseRate = hasPermission(billAuth('ManualOptions'));
const wh = ref(bill?.warehouseId ?? props.warehouseId);
const date = ref(bill?.costStartTime.slice(0, 10));
const contractId = ref(bill?.costContractId);
const rateId = ref<string>();
const agreed = ref(canAgree && !canUseRate);
const contracts = shallowRef<ContractOption[]>([]);
const rates = shallowRef<ManualOption[]>([]);
const selected = computed(() =>
  rates.value.find((option) => option.costContractRateId === rateId.value),
);
const contract = computed(
  () =>
    bill ??
    contracts.value.find((row) => row.costContractId === contractId.value),
);
function schema(): VbenFormSchema[] {
  const list: VbenFormSchema[] = [
    warehouse(true, bill?.warehouseId ?? props.warehouseId, !!bill),
    {
      fieldName: 'costContractId',
      label: label('contractNo'),
      component: 'Select',
      defaultValue: bill?.costContractId,
      componentProps: {
        class: 'w-full',
        showSearch: true,
        optionFilterProp: 'label',
        options: bill
          ? [{ value: bill.costContractId, label: bill.contractName }]
          : contractChoices(contracts.value),
        disabled: !!bill || !wh.value,
      },
      rules: 'required',
    },
    dateField('serviceDate', true, bill?.costStartTime.slice(0, 10)),
  ];
  if (canAgree && canUseRate)
    list.push({
      fieldName: 'agreed',
      component: 'Switch',
      label: label('agreed'),
      defaultValue: false,
    });
  if (agreed.value) {
    list.push(
      dict('costRateCode', 'COST_RATE_CODE', true),
      dict('costBasis', 'COST_BASIS', true),
      numberField('amount'),
    );
  } else {
    list.push({
      fieldName: 'costContractRateId',
      component: 'Select',
      label: label('rateName'),
      rules: 'required',
      componentProps: {
        class: 'w-full',
        disabled: !date.value || !contractId.value,
        options: rates.value.map((r) => ({
          value: r.costContractRateId,
          label: r.rateName,
        })),
      },
    });
  }
  list.push(
    dict('businessNode', 'COST_NODE', true),
    numberField('costValue'),
    dict('locJobType', 'COST_JOB_TYPE'),
    textField('locJobNo', false, 80),
    {
      fieldName: 'providerId',
      component: markRaw(CustomerSelect),
      modelPropName: 'value',
      label: label('providerId'),
      defaultValue: bill?.ieTag === -1 ? bill.costCustomerId : undefined,
      componentProps: {
        class: 'w-full',
        allowClear: true,
        disabled: contract.value?.ieTag === -1,
      },
      rules: contract.value?.ieTag === -1 ? 'required' : undefined,
    },
    textField('manualReason', true, 255, true),
    textField('remark', true, 500, true),
  );
  return list;
}
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  wrapperClass: 'grid-cols-1 @[640px]:grid-cols-2',
  commonConfig: { labelWidth: 118 },
  schema: schema(),
  handleValuesChange(v) {
    wh.value = v.warehouseId;
    contractId.value = v.costContractId;
    date.value = v.serviceDate;
    rateId.value = v.costContractRateId;
    if (canAgree && canUseRate) agreed.value = !!v.agreed;
  },
});
watch([contracts, rates, agreed, contract, date, wh], () =>
  form.setState({ schema: schema() }),
);
watch(
  wh,
  async (id, _, onCleanup) => {
    if (bill) return;
    let valid = true;
    onCleanup(() => {
      valid = false;
    });
    contracts.value = [];
    if (form.isMounted) await form.setFieldValue('costContractId', undefined);
    if (!id || !valid) return;
    const list = await contractOptions(id);
    if (valid) contracts.value = list;
  },
  { immediate: true },
);
watch(contract, async (c) => {
  await form.setFieldValue(
    'providerId',
    c?.ieTag === -1 ? c.costCustomerId : undefined,
  );
});
watch(
  [contractId, date, agreed],
  async ([id, when, manual], _, onCleanup) => {
    const pending = new AbortController();
    onCleanup(() => pending.abort());
    rates.value = [];
    if (form.isMounted)
      await form.setFieldValue('costContractRateId', undefined);
    if (!id || !when || manual || !canUseRate || pending.signal.aborted) return;
    const choices = await manualOptions(id, when, pending.signal);
    if (!pending.signal.aborted) rates.value = choices;
  },
  { immediate: true },
);
watch(selected, async (rate) => {
  if (rate) await form.setFieldValue('businessNode', rate.nodes[0]);
});
const guard = useEditorGuard(form);
const keyFor = submissionKey();
const [Drawer, drawer] = useVbenDrawer({
  title: label(bill ? 'manual' : 'newManual'),
  class: 'w-full md:w-[820px]',
  contentClass: '@container p-5',
  onClosed: () => emit('closed'),
  onBeforeClose: guard.onBeforeClose,
  onConfirm: (): Promise<void> =>
    guard.submit(
      drawer,
      async (v) => {
        const opt = agreed.value ? undefined : selected.value;
        if (!agreed.value && !opt) {
          message.warning(label('selectRate'));
          throw new Error('rate');
        }
        const data = {
          warehouseId: v.warehouseId,
          costContractId: v.costContractId,
          date: v.serviceDate,
          costId: bill?.costId,
          version: bill?.version,
          costContractRateId: opt?.costContractRateId,
          costRateCode: opt?.costRateCode ?? v.costRateCode,
          costBasis: opt?.costBasis ?? v.costBasis,
          businessNode: v.businessNode,
          costValue: v.costValue,
          amount: agreed.value ? v.amount : undefined,
          providerId: v.providerId || undefined,
          locJobType: v.locJobType,
          locJobNo: v.locJobNo || undefined,
          manualReason: v.manualReason,
          remark: v.remark,
        };
        return addManual({ ...data, eventKey: keyFor(data) });
      },
      (id) => {
        message.success($t('common.message.saved'));
        emit('success', id);
      },
    ),
});
onMounted(() => drawer.open());
</script>
<template>
  <Drawer>
    <div class="text-muted-foreground mb-4">{{ label('manualHint') }}</div>
    <Form />
  </Drawer>
</template>
