<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import type { LossSource } from '../locner-count-variance';

import type {
  CountGroup,
  CountReading,
  CountRow,
} from '#/api/locner/count/model';
import type { Amount } from '#/api/shared/amount';

import { computed, onScopeDispose, ref, shallowRef } from 'vue';
import { onBeforeRouteLeave } from 'vue-router';

import {
  confirm,
  VbenDescriptions,
  VbenDescriptionsItem,
} from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { formatDateTime } from '@joeable/core/utils/date-util';
import { JoeDictTag, JoeTableAction } from '@joeable/ui';
import { Button, InputNumber, message, Tag } from 'antdv-next';

import {
  countAction,
  countDetail,
  recordCount,
  recount,
  settle,
} from '#/api/locner/count';
import { decimal, scaled } from '#/utils/decimal';
import { submissionKey } from '#/utils/submission-key';

import { input, permission, title } from '../locner-count-fields';
import { allocations, difference, losses } from '../locner-count-variance';
import ExtraModal from './locner-count-extra-modal.vue';

const props = defineProps<{ initial: CountRow }>();
const emit = defineEmits<{ close: [] }>();
const { hasPermission } = useSysRights();
const doc = shallowRef(props.initial);
const groups = computed(() => doc.value.groups ?? []);
const recorded = computed(
  () =>
    groups.value.filter((g) => g.groupQty !== undefined && g.groupQty !== null)
      .length,
);
const active = computed(() => doc.value.locnerCountStatus === 10);
const blind = computed(
  () => doc.value.locnerCountMethod === 'BLIND' && doc.value.claimed,
);
const canClaim = computed(
  () =>
    active.value &&
    !doc.value.occupied &&
    !doc.value.claimed &&
    hasPermission(permission('Claim')),
);
const recording = computed(
  () =>
    active.value && doc.value.claimed && hasPermission(permission('Record')),
);
const reviewing = computed(
  () => doc.value.locnerCountStatus === 50 && !blind.value,
);
const canReview = computed(
  () => reviewing.value && hasPermission(permission('Settle')),
);
const canRecount = computed(
  () => reviewing.value && hasPermission(permission('Recount')),
);
const pending = ref(false);
const showExtra = ref(false);
type Entries = Record<string, Amount | null | undefined>;
const reads = ref<Entries>({});
const shares = ref<Entries>({});
const reason = ref<string>();
const view = shallowRef<CountGroup[]>();
const displayed = computed(() => view.value ?? groups.value);
const dirty = computed(
  () =>
    [...Object.values(reads.value), ...Object.values(shares.value)].some(
      (n) => n !== undefined && n !== null && n !== '',
    ) || !!reason.value,
);
const sources = computed(() => losses(groups.value));
const variance = computed(() =>
  groups.value.some((g) => {
    const change = difference(g);
    return !!change && change !== '0';
  }),
);
const keyFor = submissionKey();
let query: AbortController | undefined;
onScopeDispose(() => query?.abort());
async function leave() {
  if (pending.value) return false;
  if (dirty.value) {
    try {
      await confirm({
        title: $t('common.message.discardTitle'),
        content: $t('common.message.discardContent'),
        icon: 'warning',
      });
    } catch {
      return false;
    }
  }
  return true;
}
onBeforeRouteLeave(leave);
async function close() {
  if (await leave()) emit('close');
}
const [Reason] = useVbenForm({
  layout: 'horizontal',
  wrapperClass: 'grid-cols-1',
  schema: [input('reason', 500)],
  handleValuesChange: (values) => {
    reason.value = values.reason;
  },
});
const [Scan, scan] = useVbenForm({
  layout: 'horizontal',
  wrapperClass: 'grid-cols-1',
  schema: [
    {
      ...input('barcode', 100),
      componentProps: {
        placeholder: title('filter'),
        allowClear: true,
        maxlength: 100,
        onPressEnter: () => lookup(),
      },
    },
  ],
});
async function lookup() {
  query?.abort();
  query = new AbortController();
  const { signal } = query;
  const values = await scan.getValues();
  const code = values.barcode;
  if (!code) {
    view.value = undefined;
    return;
  }
  const result = await countDetail(doc.value.locnerCountId, signal, code);
  if (signal.aborted) return;
  if (result.version !== doc.value.version) {
    message.warning(title('refreshRequired'));
    return;
  }
  view.value = result.groups ?? [];
  if (view.value.length === 0) message.warning($t('common.message.noMatches'));
  if (!recording.value) return;
  if (view.value.length > 1 && view.value.some((g) => g.scanQty))
    message.info(title('duplicate'));
  const selected = view.value[0];
  if (
    view.value.length === 1 &&
    selected?.scanQty &&
    (selected.groupQty === undefined || selected.groupQty === null)
  ) {
    const id = selected.countGroupId;
    reads.value[id] = decimal(
      scaled(reads.value[id]) + scaled(selected.scanQty),
    );
    await scan.setFieldValue('barcode', undefined, false);
  }
}
async function clear() {
  query?.abort();
  view.value = undefined;
  await scan.reset();
}
async function update(action: () => Promise<CountRow>) {
  if (pending.value) return;
  pending.value = true;
  query?.abort();
  try {
    const changed = await action();
    const previous = doc.value;
    doc.value = changed;
    shares.value = {};
    reads.value = {};
    reason.value = undefined;
    view.value = undefined;
    if (scan.isMounted) await scan.reset();
    if (changed.locnerCountStatus === 10 && previous.locnerCountStatus === 50)
      message.info(title('refreshRequired'));
    else if (
      changed.groups?.some(
        (g) =>
          g.roundNo > 1 && (g.groupQty === null || g.groupQty === undefined),
      )
    )
      message.info(title('recountNeeded'));
    else message.success($t('common.message.saved'));
  } finally {
    pending.value = false;
  }
}
async function claim() {
  await update(async () => {
    await countAction('claim', doc.value);
    return countDetail(doc.value.locnerCountId);
  });
}
async function submit(extra?: CountReading) {
  const items: CountReading[] = [];
  for (const [countGroupId, qty] of Object.entries(reads.value)) {
    if (qty !== undefined && qty !== null && qty !== '')
      items.push({ countGroupId, qty });
  }
  if (extra) items.push(extra);
  if (items.length === 0) {
    message.warning(title('noReading'));
    return;
  }
  await update(async () => {
    const result = await recordCount(doc.value, items, keyFor);
    if (result.locnerCountStatus === 50 && !blind.value)
      return countDetail(result.locnerCountId);
    return result;
  });
}
async function approve() {
  const lines = allocations(groups.value, shares.value);
  if (!lines) {
    message.warning(title('invalidTotal'));
    return;
  }
  if (variance.value && !reason.value?.trim()) {
    message.warning(title('needReason'));
    return;
  }
  await confirm({
    title: title('settle'),
    content: title('settleQuestion'),
    icon: 'warning',
  });
  await update(() => settle(doc.value, lines, reason.value, keyFor));
}
async function repeat(group: CountGroup) {
  if (!(await leave())) return;
  await confirm({
    title: title('recount'),
    content: `${group.wareBinCode} · ${group.skuName || title('empty')}`,
  });
  await update(() => recount(doc.value, [group.countGroupId]));
}
const empty = computed(() =>
  displayed.value.filter(
    (g) => !g.skuId && (g.groupQty === null || g.groupQty === undefined),
  ),
);
async function zero() {
  await confirm({ title: title('zeroMany'), content: title('zeroAsk') });
  for (const g of empty.value) reads.value[g.countGroupId] = '0';
}
function actions(group: CountGroup): JoeTableActionItem[] {
  return [
    {
      key: 'zero',
      text: title('zero'),
      ifShow:
        recording.value &&
        !group.skuId &&
        (group.groupQty === null || group.groupQty === undefined),
      auth: permission('Record'),
      onClick: () => {
        reads.value[group.countGroupId] = '0';
      },
    },
    {
      key: 'recount',
      text: title('recount'),
      auth: permission('Recount'),
      ifShow: canRecount.value,
      onClick: () => repeat(group),
    },
  ];
}
const [Lines] = useVbenVxeGrid<CountGroup>({
  gridClass: 'p-0',
  gridOptions: {
    height: 390,
    border: true,
    pagerConfig: { enabled: false },
    cellConfig: { height: 58 },
    rowConfig: { isHover: true, keyField: 'countGroupId' },
    columns: [
      {
        field: 'wareBinCode',
        title: title('wareBinId'),
        minWidth: 132,
        slots: { default: 'position' },
      },
      {
        field: 'skuName',
        title: title('skuId'),
        minWidth: 188,
        align: 'left',
        slots: { default: 'sku' },
      },
      {
        field: 'groupQty',
        title: title('groupQty'),
        width: 145,
        slots: { default: 'reading' },
      },
      { field: 'qtyUnit', title: title('qtyUnit'), width: 76 },
      {
        field: 'stockQty',
        title: title('stockQty'),
        width: 110,
        visible:
          !blind.value &&
          !(canClaim.value && doc.value.locnerCountMethod === 'BLIND'),
      },
      {
        field: 'delta',
        title: title('difference'),
        width: 105,
        slots: { default: 'variance' },
        visible:
          !blind.value &&
          !(canClaim.value && doc.value.locnerCountMethod === 'BLIND'),
      },
      {
        field: 'roundNo',
        title: title('roundNo'),
        width: 78,
        slots: { default: 'round' },
      },
      { field: 'shipperName', title: title('shipperId'), minWidth: 150 },
      { field: 'entrusterName', title: title('entrusterId'), minWidth: 150 },
      {
        field: 'qcStatus',
        title: title('qcStatus'),
        width: 95,
        slots: { default: 'qc' },
      },
      { field: 'batchNo', title: title('batchNo'), minWidth: 124 },
      { field: 'packName', title: title('packName'), minWidth: 120 },
      { field: 'productionDate', title: title('productionDate'), width: 122 },
      { field: 'expiryDate', title: title('expiryDate'), width: 122 },
      { field: 'countTime', title: title('countTime'), minWidth: 176 },
      {
        field: 'actions',
        title: $t('common.field.operation'),
        fixed: 'right',
        width: 112,
        slots: { default: 'actions' },
        visible: canRecount.value || recording.value || canClaim.value,
      },
    ],
  },
});
const [SourceGrid] = useVbenVxeGrid<LossSource>({
  gridClass: 'p-0',
  gridOptions: {
    height: 240,
    border: true,
    pagerConfig: { enabled: false },
    rowConfig: { keyField: 'locnerCountItemId' },
    columns: [
      { field: 'wareBinCode', title: title('wareBinId'), width: 126 },
      { field: 'skuName', title: title('skuId'), minWidth: 150 },
      { field: 'difference', title: title('difference'), width: 105 },
      { field: 'receiveTime', title: title('receiveTime'), minWidth: 182 },
      { field: 'stockQty', title: title('stockQty'), width: 110 },
      { field: 'maxLossQty', title: title('limit'), width: 110 },
      { field: 'stockOriginId', title: title('stockOriginId'), minWidth: 248 },
      {
        field: 'lossQty',
        title: title('lossQty'),
        width: 150,
        slots: { default: 'loss' },
        fixed: 'right',
      },
    ],
  },
});
const history = computed(
  () =>
    doc.value.history?.flatMap((round) =>
      round.groups.map((group) => ({
        ...group,
        locnerCountNo: round.locnerCountNo,
      })),
    ) ?? [],
);
const [History] = useVbenVxeGrid({
  gridClass: 'p-0',
  gridOptions: {
    height: 220,
    border: true,
    pagerConfig: { enabled: false },
    columns: [
      { field: 'locnerCountNo', title: title('locnerCountNo'), minWidth: 220 },
      { field: 'roundNo', title: title('roundNo'), width: 90 },
      { field: 'wareBinCode', title: title('wareBinId'), minWidth: 132 },
      { field: 'skuName', title: title('skuId'), minWidth: 150 },
      { field: 'batchNo', title: title('batchNo'), minWidth: 128 },
      { field: 'stockQty', title: title('stockQty'), width: 112 },
      { field: 'groupQty', title: title('groupQty'), width: 112 },
      { field: 'countTime', title: title('countTime'), minWidth: 176 },
    ],
  },
});
</script>
<template>
  <div class="flex h-full min-h-0 flex-col gap-3">
    <header
      class="card-box flex shrink-0 flex-wrap items-center gap-3 px-4 py-3"
    >
      <Button type="link" class="px-0" :disabled="pending" @click="close">
        ← {{ $t('goods.back') }}
      </Button>
      <h2 class="text-base font-semibold">{{ doc.locnerCountNo }}</h2>
      <JoeDictTag
        dict-code="LOCNER_COUNT_STATUS"
        :code="doc.locnerCountStatus"
      />
      <div class="ms-auto flex flex-wrap gap-2">
        <Button
          v-if="canClaim"
          type="primary"
          :loading="pending"
          @click="claim"
        >
          {{ title('claim') }}
        </Button>
        <Button
          v-if="recording && hasPermission(permission('Options'))"
          :disabled="pending"
          @click="showExtra = true"
        >
          {{ title('supplement') }}
        </Button>
        <Button
          v-if="recording"
          type="primary"
          :loading="pending"
          @click="submit()"
        >
          {{ title('record') }}
        </Button>
        <Button
          v-if="canReview"
          type="primary"
          :loading="pending"
          @click="approve"
        >
          {{ title('settle') }}
        </Button>
      </div>
    </header>
    <div class="min-h-0 flex-1 space-y-3 overflow-y-auto" :inert="pending">
      <section class="card-box p-4">
        <VbenDescriptions
          :column="{ xs: 1, sm: 2, md: 2, lg: 3, xl: 4, xxl: 4 }"
        >
          <VbenDescriptionsItem :label="title('warehouseId')">
            {{ doc.warehouseName }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="title('locnerCountType')">
            <JoeDictTag
              dict-code="LOCNER_COUNT_TYPE"
              :code="doc.locnerCountType"
            />
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="title('locnerCountMethod')">
            <JoeDictTag
              dict-code="LOCNER_COUNT_METHOD"
              :code="doc.locnerCountMethod"
            />
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="title('freezeScope')">
            {{ title(doc.freezeScope ? 'locked' : 'live') }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="title('progress')">
            <strong class="text-primary">
              {{ recorded }} / {{ groups.length }}
            </strong>
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="title('plannedTime')">
            {{ doc.plannedTime ? formatDateTime(doc.plannedTime) : '—' }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="title('countId')">
            {{ doc.counterName || '—' }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="title('auditName')">
            {{ doc.auditName || '—' }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="title('auditTime')">
            {{ doc.auditTime ? formatDateTime(doc.auditTime) : '—' }}
          </VbenDescriptionsItem>
          <VbenDescriptionsItem :label="title('remark')">
            {{ doc.remark || '—' }}
          </VbenDescriptionsItem>
        </VbenDescriptions>
        <p v-if="canClaim" class="text-muted-foreground">
          {{ title('claimTip') }}
        </p>
        <p v-if="blind" class="text-primary">{{ title('blind') }}</p>
      </section>
      <section v-if="groups.length" class="card-box @container p-4">
        <div class="mb-3 flex flex-wrap items-center gap-2">
          <h3 class="font-semibold">
            {{ title('groups') }} ({{ displayed.length }})
          </h3>
          <Button v-if="recording && empty.length" type="link" @click="zero">
            {{ title('zeroMany') }} ({{ empty.length }})
          </Button>
          <div class="ms-auto min-w-56 flex-1"><Scan /></div>
          <Button @click="lookup">{{ title('scan') }}</Button>
          <Button v-if="view" @click="clear">{{ title('clear') }}</Button>
        </div>
        <Lines :table-data="displayed">
          <template #position="{ row }">
            <div>{{ row.wareBinCode }}</div>
            <div class="truncate text-xs text-muted-foreground">
              {{ row.palletNo }}
            </div>
          </template>
          <template #sku="{ row }">
            <div class="truncate font-medium">
              {{ row.skuName || title('empty') }}
            </div>
            <div class="truncate text-xs text-muted-foreground">
              {{ row.skuCode }}
            </div>
          </template>
          <template #round="{ row }">
            <Tag :color="row.roundNo > 1 ? 'orange' : undefined">
              {{ row.roundNo }}
            </Tag>
          </template>
          <template #qc="{ row }">
            <JoeDictTag
              v-if="row.qcStatus"
              dict-code="QC_STATUS"
              :code="row.qcStatus"
            />
          </template>
          <template #reading="{ row }">
            <InputNumber
              v-if="
                recording &&
                row.skuId &&
                (row.groupQty === null || row.groupQty === undefined)
              "
              v-model:value="reads[row.countGroupId]"
              class="w-full"
              string-mode
              :precision="6"
              :min="0"
              :controls="false"
            />
            <span v-else>{{
              row.groupQty ?? reads[row.countGroupId] ?? '—'
            }}</span>
          </template>
          <template #variance="{ row }">
            <span
              :class="
                difference(row) && difference(row) !== '0'
                  ? 'font-medium text-orange-600'
                  : ''
              "
            >
              {{ difference(row) ?? '—' }}
            </span>
          </template>
          <template #actions="{ row }">
            <JoeTableAction
              :actions="actions(row)"
              :has-permission="hasPermission"
              :max-visible="1"
              :more-text="$t('common.action.more')"
            />
          </template>
        </Lines>
      </section>
      <section
        v-if="canReview || sources.length || groups[0]?.remark"
        class="card-box @container space-y-3 p-4"
      >
        <h3 class="font-semibold">{{ title('approval') }}</h3>
        <p v-if="canReview" class="text-muted-foreground">
          {{ title(variance ? 'varianceTip' : 'auditHint') }}
        </p>
        <SourceGrid v-if="sources.length" :table-data="sources">
          <template #loss="{ row }">
            <InputNumber
              v-if="canReview"
              v-model:value="shares[row.locnerCountItemId]"
              class="w-full"
              string-mode
              :min="0"
              :precision="6"
              :controls="false"
            />
            <span v-else>{{ row.lossQty ?? '—' }}</span>
          </template>
        </SourceGrid>
        <Reason v-if="canReview" />
        <p v-else-if="groups[0]?.remark">{{ groups[0]?.remark }}</p>
      </section>
      <section v-if="history.length" class="card-box space-y-3 p-4">
        <h3 class="font-semibold">{{ title('history') }}</h3>
        <History :table-data="history" />
      </section>
    </div>
    <ExtraModal
      v-if="showExtra"
      :row="doc"
      :save="submit"
      @closed="showExtra = false"
    />
  </div>
</template>
