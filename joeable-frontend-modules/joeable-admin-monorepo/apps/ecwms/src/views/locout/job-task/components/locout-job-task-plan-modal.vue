<script setup lang="ts">
import type {
  LocoutJobTaskItemRow,
  TaskResult,
  TaskSelection,
} from '#/api/locout/job-task/model';

import { computed, onMounted, onScopeDispose, ref } from 'vue';

import { useVbenModal } from '@vben/common-ui';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { $t } from '@joeable/core/locales';
import { Button, Tag } from 'antdv-next';

import { applyPlan, previewPlan } from '#/api/locout/job-task';
import { submissionKey } from '#/utils/submission-key';

import SourceGrid from '../../shared/allocation/components/locout-allocation-source-grid.vue';
import { selectSources } from '../../shared/allocation/locout-allocation-sources';
import { numeric } from '../../shared/document/locout-document-draft';
import { label } from '../../shared/document/locout-document-fields';
import { confirmLines } from '../locout-job-task-selection';

const props = defineProps<{
  selected: LocoutJobTaskItemRow[];
  cancel: boolean;
}>();
const emit = defineEmits<{ closed: []; changed: [] }>();
const rows = ref<TaskResult[]>([]);
const active = ref<string>();
const current = computed(() =>
  rows.value.find((r) => r.locoutJobTaskItemId === active.value),
);
const dirty = ref(false);
const submitted = ref(false);
const busy = ref(false);
const keyFor = submissionKey();
const passing = computed(() => rows.value.filter((row) => row.success).length);
const base = props.selected.map(({ locoutJobTaskItemId, version }) => ({
  locoutJobTaskItemId,
  version,
}));
let pending: AbortController | undefined;
const [Grid] = useVbenVxeGrid<TaskResult>({
  gridClass: 'p-0',
  gridOptions: {
    height: 230,
    pagerConfig: { enabled: false },
    toolbarConfig: { enabled: false },
    rowConfig: { keyField: 'locoutJobTaskItemId', isCurrent: true },
    columns: [
      { field: 'locoutJobNo', title: label('locoutJobNo'), minWidth: 208 },
      { field: 'skuCode', title: label('skuId'), minWidth: 123 },
      {
        field: 'taskQty',
        title: label('taskQty'),
        minWidth: 110,
        slots: { default: 'qty' },
      },
      {
        field: 'ruleName',
        title: label('ruleName'),
        minWidth: 120,
        slots: { default: 'rule' },
      },
      {
        field: 'message',
        title: label('result'),
        minWidth: 180,
        slots: { default: 'message' },
      },
      {
        field: 'operation',
        title: label('sources'),
        fixed: 'right',
        width: 128,
        slots: { default: 'sources' },
      },
    ],
  },
  gridEvents: {
    cellClick: ({ row }: { row: TaskResult }) => {
      active.value = row.locoutJobTaskItemId;
    },
  },
});
const [Dialog, modal] = useVbenModal({
  class: 'w-[1100px] max-w-[96vw]',
  title: label(props.cancel ? 'cancelPlan' : 'planPreview'),
  cancelText: $t('common.action.close'),
  confirmText: label(props.cancel ? 'cancelPlan' : 'confirmPlan'),
  onClosed: () => emit('closed'),
  showConfirmButton: props.cancel,
  async onConfirm() {
    if (submitted.value || dirty.value || busy.value) return;
    const items = props.cancel ? base : confirmLines(rows.value);
    if (items.length === 0) return;
    busy.value = true;
    modal.lock();
    try {
      const result = await applyPlan(
        items,
        keyFor({ items, cancel: props.cancel }),
        props.cancel,
      );
      const byId = new Map(result.map((r) => [r.locoutJobTaskItemId, r]));
      rows.value = rows.value.map(
        (row) => byId.get(row.locoutJobTaskItemId) ?? row,
      );
      submitted.value = true;
      modal.setState({ title: label('result'), showConfirmButton: false });
      if (result.some((row) => row.success)) emit('changed');
    } finally {
      modal.unlock();
      busy.value = false;
    }
  },
});
function invalidate() {
  dirty.value = true;
  modal.setState({ showConfirmButton: false });
}
async function preview() {
  if (busy.value || submitted.value) return;
  const previous = new Map(rows.value.map((r) => [r.locoutJobTaskItemId, r]));
  const items: TaskSelection[] = base.map((line) => {
    const row = previous.get(line.locoutJobTaskItemId);
    return row?.manual
      ? { ...line, stocks: selectSources(row.sources ?? []) }
      : line;
  });
  pending?.abort();
  pending = new AbortController();
  const { signal } = pending;
  busy.value = true;
  invalidate();
  try {
    const result = await previewPlan(items, signal);
    if (signal.aborted) return;
    rows.value = result;
    active.value ??=
      result.find((r) => r.manual)?.locoutJobTaskItemId ??
      result[0]?.locoutJobTaskItemId;
    dirty.value = false;
    modal.setState({ showConfirmButton: passing.value > 0 });
  } finally {
    if (!signal.aborted) busy.value = false;
  }
}
onMounted(() => {
  modal.open();
  if (props.cancel) {
    rows.value = props.selected.map((r) => ({ ...r, success: true }));
  } else void preview();
});
onScopeDispose(() => pending?.abort());
</script>
<template>
  <Dialog>
    <div class="mb-3 flex flex-wrap items-center gap-3">
      <span>{{ $t('warehouse.selected', { count: selected.length }) }}</span>
      <template v-if="!cancel || submitted">
        <Tag color="green">
          {{ label(submitted ? 'success' : 'sufficient') }} {{ passing }}
        </Tag>
        <Tag v-if="rows.length > passing" color="orange">
          {{ label('notPlanned') }} {{ rows.length - passing }}
        </Tag>
      </template>
      <Button
        v-if="!submitted && !cancel"
        :type="dirty ? 'primary' : 'default'"
        :loading="busy"
        @click="preview"
      >
        {{ label('recheck') }}
      </Button>
    </div>
    <Grid :table-data="rows" :loading="busy">
      <template #qty="{ row }">
        {{ numeric(row.taskQty) }} {{ row.qtyUnit }}
      </template>
      <template #rule="{ row }">
        {{ row.ruleName || (row.manual ? label('manual') : '—') }}
      </template>
      <template #message="{ row }">
        <span :class="row.success ? 'text-emerald-600' : 'text-orange-600'">{{
          row.message ||
          label(submitted ? 'success' : cancel ? 'cancelPlan' : 'sufficient')
        }}</span>
        <span v-if="Number(row.remaining) > 0">
          · {{ label('missing') }} {{ numeric(row.remaining) }}
        </span>
      </template>
      <template #sources="{ row }">
        <Button
          v-if="row.sources?.length"
          type="link"
          @click="active = row.locoutJobTaskItemId"
        >
          {{ label(row.manual && !submitted ? 'manual' : 'sources') }}
        </Button>
      </template>
    </Grid>
    <template v-if="current?.sources?.length">
      <div class="my-3 flex flex-wrap items-center gap-3">
        <strong>{{ current.locoutJobNo }} · {{ current.skuCode }}</strong>
        <span>
          {{ label('taskQty') }} {{ numeric(current.taskQty) }}
          {{ current.qtyUnit }}
        </span>
        <span v-if="current.manual && !submitted" class="text-muted-foreground">
          {{ label('manualHint') }}
        </span>
      </div>
      <SourceGrid
        :key="current.locoutJobTaskItemId"
        :rows="current.sources"
        :editable="!!current.manual && !submitted && !busy"
        @changed="invalidate"
      />
    </template>
  </Dialog>
</template>
