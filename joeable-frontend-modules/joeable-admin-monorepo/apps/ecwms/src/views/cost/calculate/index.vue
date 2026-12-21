<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';
import type { JoeTableActionItem } from '@joeable/ui';

import type { BillTrace } from '#/api/cost/bill/model';
import type {
  CalculationResult,
  ContractPreview,
  ContractRequest,
  PreviewLine,
  PreviewRequest,
} from '#/api/cost/calculate/model';
import type { ContractOption } from '#/api/cost/contract/model';

import { computed, markRaw, onScopeDispose, ref, shallowRef, watch } from 'vue';
import { useRouter } from 'vue-router';

import { Page } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { Button, Empty, message, Steps, Tag } from 'antdv-next';

import { generateCosts, previewCosts } from '#/api/cost/calculate';
import { contractOptions } from '#/api/cost/contract';
import { CustomerSelect } from '#/components/basedata';

import Trace from '../bill/components/cost-bill-trace-drawer.vue';
import {
  billAuth,
  calculateAuth,
  column,
  contractChoices,
  dateField,
  dict,
  label,
  warehouse,
} from '../shared/billing/cost-billing-fields';
import Sources from './components/cost-calculate-source-grid.vue';
import { readyContracts } from './cost-calculate-preview';

defineOptions({ name: 'CostCalculate' });
const { hasPermission } = useSysRights();
const router = useRouter();
const step = ref(0);
const loading = ref(false);
const generating = ref(false);
const contracts = shallowRef<ContractOption[]>([]);
const previews = shallowRef<ContractPreview[]>([]);
const requests = shallowRef<ContractRequest[]>([]);
const results = shallowRef<CalculationResult[]>([]);
const scope = shallowRef<PreviewRequest>();
const active = ref('');
const project = ref<string>();
const trace = shallowRef<BillTrace>();
const steps = ['scope', 'basis', 'preview', 'generate'].map((k) => ({
  title: label(k),
}));
const filters = ref<{
  warehouseId?: string;
  entrusterId?: string;
  costCustomerId?: string;
  ieTag?: number;
}>({});
const filtered = computed(() =>
  contracts.value.filter((c) => {
    const p = filters.value;
    return (
      (!p.entrusterId || c.entrusterId === p.entrusterId) &&
      (!p.costCustomerId || c.costCustomerId === p.costCustomerId) &&
      (!p.ieTag || Number(p.ieTag) === c.ieTag)
    );
  }),
);
function schema(): VbenFormSchema[] {
  return [
    warehouse(true),
    dateField(),
    {
      fieldName: 'entrusterId',
      component: markRaw(CustomerSelect),
      modelPropName: 'value',
      label: label('entrusterId'),
      componentProps: {
        class: 'w-full',
        customerType: 'ENTRUSTER',
        warehouseId: filters.value.warehouseId,
        disabled: !filters.value.warehouseId,
      },
    },
    {
      fieldName: 'costCustomerId',
      component: markRaw(CustomerSelect),
      modelPropName: 'value',
      label: label('costCustomerId'),
      componentProps: {
        class: 'w-full',
        allowClear: true,
        disabled: !filters.value.warehouseId,
      },
    },
    dict('ieTag', 'COST_DIRECTION'),
    {
      fieldName: 'costContractIds',
      component: 'Select',
      label: label('contractIds'),
      rules: 'required',
      componentProps: {
        class: 'w-full',
        mode: 'multiple',
        allowClear: true,
        showSearch: true,
        optionFilterProp: 'label',
        options: contractChoices(filtered.value),
        maxTagCount: 'responsive',
        disabled: !filters.value.warehouseId,
      },
    },
    dict('costRateCode', 'COST_RATE_CODE'),
  ];
}
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  commonConfig: { labelWidth: 112 },
  schema: schema(),
  handleValuesChange(values) {
    filters.value = {
      warehouseId: values.warehouseId,
      entrusterId: values.entrusterId,
      costCustomerId: values.costCustomerId,
      ieTag: values.ieTag,
    };
    project.value = values.costRateCode;
  },
});
watch(
  () => filters.value.warehouseId,
  async (id, _, onCleanup) => {
    let valid = true;
    onCleanup(() => {
      valid = false;
    });
    contracts.value = [];
    await form.setValues(
      {
        entrusterId: undefined,
        costCustomerId: undefined,
        costContractIds: [],
      },
      false,
    );
    if (!id || !valid) return;
    const list = await contractOptions(id);
    if (valid) contracts.value = list;
  },
);
watch(filtered, async (options) => {
  form.setState({ schema: schema() });
  const values = await form.getValues();
  const current = values.costContractIds as string[] | undefined;
  if (current?.some((id) => !options.some((c) => c.costContractId === id))) {
    await form.setFieldValue(
      'costContractIds',
      current.filter((id) => options.some((c) => c.costContractId === id)),
    );
  }
});
const focused = computed(() =>
  previews.value.find((r) => r.costContractId === active.value),
);
const lines = computed(
  () =>
    focused.value?.lines
      .filter((l) => !project.value || l.item.costRateCode === project.value)
      .map((l) => ({ ...l.item, trace: l.trace })) ?? [],
);
const summary = computed(() =>
  previews.value.map((row) => ({
    ...row,
    contractNo:
      row.contractNo ??
      contracts.value.find((c) => c.costContractId === row.costContractId)
        ?.contractNo,
    result: results.value.find((r) => r.costContractId === row.costContractId),
  })),
);
const [Summary] = useVbenVxeGrid<
  ContractPreview & { result?: CalculationResult }
>({
  gridClass: 'p-0',
  gridOptions: {
    height: 246,
    border: true,
    pagerConfig: { enabled: false },
    toolbarConfig: { enabled: false },
    rowConfig: { keyField: 'costContractId', isCurrent: true },
    columns: [
      column('contractNo', 218, 'contract'),
      column('period', 225, 'period'),
      column('basis', 240, 'basis'),
      column('total', 146, 'total'),
      column('checks', 255, 'checks'),
      column('costNo', 208, 'bill'),
    ],
  },
  gridEvents: {
    cellClick: ({ row }: { row: ContractPreview }) => {
      active.value = row.costContractId;
    },
  },
});
type Line = PreviewLine['item'] & { trace: BillTrace };
const [Lines] = useVbenVxeGrid<Line>({
  gridClass: 'p-0',
  gridOptions: {
    height: 300,
    toolbarConfig: { enabled: false },
    pagerConfig: { enabled: false },
    columns: [
      column('costRateCode', 165, 'code'),
      column('businessNode', 142, 'node'),
      column('locJobNo', 205),
      column('locoutLoadNo', 205),
      column('costBasis', 130, 'basis'),
      column('costValue'),
      column('costUnit', 96),
      column('price'),
      column('amount'),
      { ...column('trace', 145, 'action'), fixed: 'right' },
    ],
  },
});
function traceActions(row: Line): JoeTableActionItem[] {
  return [
    {
      type: 'view',
      key: 'trace',
      text: label('trace'),
      auth: calculateAuth('Preview'),
      onClick: () => {
        trace.value = row.trace;
      },
    },
  ];
}
function billActions(result: CalculationResult): JoeTableActionItem[] {
  return [
    {
      type: 'view',
      key: 'open',
      text: result.costNo ?? label('view'),
      auth: billAuth('GetById'),
      onClick: async () => {
        await router.push({
          path: '/cost/bill',
          query: { costId: result.costId },
        });
      },
    },
  ];
}
let request: AbortController | undefined;
onScopeDispose(() => request?.abort());
async function preview() {
  if (loading.value) return;
  const { valid } = await form.validate();
  if (!valid) return;
  const values = await form.getValues();
  if (!values.costContractIds?.length || values.costContractIds.length > 100) {
    message.warning(label('selectContracts'));
    return;
  }
  const params = {
    warehouseId: values.warehouseId,
    date: values.date,
    costContractIds: [...values.costContractIds],
  };
  request?.abort();
  request = new AbortController();
  const { signal } = request;
  loading.value = true;
  try {
    const rows = await previewCosts(params, signal);
    if (signal.aborted) return;
    scope.value = params;
    previews.value = rows;
    requests.value = readyContracts(rows, params.date);
    results.value = [];
    active.value = rows[0]?.costContractId ?? '';
    step.value = 1;
  } finally {
    loading.value = false;
  }
}
async function generate() {
  if (!scope.value || generating.value || requests.value.length === 0) return;
  generating.value = true;
  try {
    results.value = await generateCosts(
      scope.value.warehouseId,
      requests.value,
    );
    step.value = 3;
  } finally {
    generating.value = false;
  }
}
function back() {
  if (step.value === 1 || step.value === 3) {
    step.value = 0;
    trace.value = undefined;
  } else step.value--;
}
</script>
<template>
  <Page>
    <section class="card-box @container space-y-5 p-4 md:p-6">
      <Steps :current="step" :items="steps" size="small" />
      <div v-show="step === 0">
        <Form />
        <p class="text-muted-foreground mt-2 text-sm">
          {{ label('wholeContract') }}
        </p>
      </div>
      <template v-if="step > 0">
        <div class="flex flex-wrap items-center gap-3">
          <strong>{{ label('contracts') }} {{ summary.length }}</strong>
          <Tag color="green">{{ label('ready') }} {{ requests.length }}</Tag>
          <Tag>
            {{ label('blocked') }} {{ summary.length - requests.length }}
          </Tag>
          <div v-if="step === 3" class="text-muted-foreground">
            {{ label('success') }}
            {{ results.filter((r) => !r.error).length }}
          </div>
        </div>
        <Summary :table-data="summary">
          <template #contract="{ row }">
            <div
              class="cursor-pointer"
              :class="{
                'text-primary font-semibold': row.costContractId === active,
              }"
            >
              {{ row.contractNo }}
              <span v-if="row.revisionNo">V{{ row.revisionNo }}</span>
            </div>
          </template>
          <template #period="{ row }">
            {{ row.start ?? '—' }} · {{ row.end ?? '—' }}
          </template>
          <template #basis="{ row }">
            {{ label('sourceCount') }} {{ row.sources.length }} ·
            {{ label('rentDays') }} {{ row.rentDays ?? 0 }}
          </template>
          <template #total="{ row }">
            <div v-if="step > 1">
              {{ row.total ?? '—' }} {{ row.currencyCode }}
            </div>
            <div v-else>—</div>
          </template>
          <template #checks="{ row }">
            <div
              v-if="row.result?.error || row.errors.length"
              class="text-destructive"
            >
              {{ row.result?.error || row.errors.join(' · ') }}
            </div>
            <Tag v-else-if="row.result" color="green">
              {{ label(row.result.existing ? 'existing' : 'generated') }}
            </Tag>
            <Tag v-else-if="!row.closed" color="orange">
              {{ label('openPeriod') }}
            </Tag>
            <Tag v-else-if="!row.lines.length && !row.costNo">
              {{ label('noBasis') }}
            </Tag>
            <Tag v-else color="green">{{ label('checked') }}</Tag>
          </template>
          <template #bill="{ row }">
            <JoeTableAction
              v-if="row.result?.costId"
              :actions="billActions(row.result)"
              :has-permission="hasPermission"
              :more-text="$t('common.action.more')"
            />
            <span v-else>{{ row.costNo ?? '—' }}</span>
          </template>
        </Summary>
        <div v-if="focused" class="space-y-2">
          <div class="flex flex-wrap items-center gap-2">
            <strong>{{ focused.contractName || focused.contractNo }}</strong>
            <JoeDictTag
              v-if="focused.ieTag"
              dict-code="COST_DIRECTION"
              :code="focused.ieTag"
            />
            <JoeDictTag
              v-if="focused.costStatus != null"
              dict-code="COST_STATUS"
              :code="focused.costStatus"
            />
            <div v-if="focused.costNo">
              {{ focused.costNo }} ·
              {{ label(focused.costStatus === 0 ? 'regenerate' : 'delta') }}
            </div>
          </div>
          <p
            v-for="error in focused.errors"
            :key="error"
            class="text-destructive break-words"
          >
            {{ error }}
          </p>
          <Sources
            v-if="step === 1"
            :key="focused.costContractId"
            :rows="focused.sources"
          />
          <template v-else>
            <p v-if="project" class="text-muted-foreground">
              {{ label('wholeContract') }}
            </p>
            <Lines v-if="lines.length" :table-data="lines">
              <template #code="{ row }">
                <JoeDictTag
                  dict-code="COST_RATE_CODE"
                  :code="row.costRateCode"
                />
              </template>
              <template #node="{ row }">
                <JoeDictTag dict-code="COST_NODE" :code="row.businessNode" />
              </template>
              <template #basis="{ row }">
                <JoeDictTag dict-code="COST_BASIS" :code="row.costBasis" />
              </template>
              <template #action="{ row }">
                <JoeTableAction
                  :actions="traceActions(row)"
                  :has-permission="hasPermission"
                  :more-text="$t('common.action.more')"
                />
              </template>
            </Lines>
            <Empty v-else :description="label('noBasis')" />
          </template>
        </div>
      </template>
      <div class="flex flex-wrap justify-end gap-3 border-t pt-4">
        <Button v-if="step > 0" :disabled="generating" @click="back">
          {{ label(step === 3 ? 'again' : 'previous') }}
        </Button>
        <Button
          v-if="step === 0 && hasPermission(calculateAuth('Preview'))"
          type="primary"
          :loading="loading"
          @click="preview"
        >
          {{ label('basis') }}
        </Button>
        <Button v-if="step === 1" type="primary" @click="step = 2">
          {{ label('preview') }}
        </Button>
        <Button
          v-if="step === 2 && hasPermission(calculateAuth('Generate'))"
          type="primary"
          :loading="generating"
          :disabled="!requests.length"
          @click="generate"
        >
          {{ label('generate') }} ({{ requests.length }})
        </Button>
      </div>
    </section>
    <Trace v-if="trace" :trace="trace" @closed="trace = undefined" />
  </Page>
</template>
