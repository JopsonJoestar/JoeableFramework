<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import type {
  PlanDraft,
  PutDraft,
} from '../../shared/putaway/locin-putaway-draft';

import type { PlanAdvice } from '#/api/locin/job-plan/model';

import { ref } from 'vue';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { JoeTableAction } from '@joeable/ui';
import { Button } from 'antdv-next';

import { decimal, scaled } from '#/utils/decimal';

import { title } from '../../shared/operation/locin-operation-fields';
import PutEditor from '../../shared/putaway/components/locin-putaway-editor.vue';

const props = defineProps<{
  row: PutDraft;
  warehouseId: string;
  advice: PlanAdvice;
  lines: PlanDraft[];
}>();
const emit = defineEmits<{ change: [lines: PlanDraft[]] }>();
const { hasPermission } = useSysRights();
const edit = ref<{ line: PlanDraft; index: number }>();
const [Grid] = useVbenVxeGrid<PlanDraft>({
  gridClass: 'p-0',
  gridOptions: {
    height: 188,
    showOverflow: false,
    border: true,
    pagerConfig: { enabled: false },
    columns: [
      {
        field: 'wareBinId',
        title: title('planWareBinCode'),
        minWidth: 190,
        slots: { default: 'bin' },
      },
      { field: 'qty', title: title('planQty'), width: 120 },
      {
        field: 'actions',
        title: title('actions'),
        width: 138,
        fixed: 'right',
        slots: { default: 'actions' },
      },
    ],
  },
});
function actions(line: PlanDraft, index: number): JoeTableActionItem[] {
  return [
    {
      key: 'edit',
      text: $t('common.action.edit'),
      type: 'edit',
      onClick: () => {
        edit.value = { line, index };
      },
    },
    {
      key: 'remove',
      text: title('remove'),
      type: 'delete',
      onClick: () =>
        emit(
          'change',
          props.lines.filter((_, i) => i !== index),
        ),
    },
  ];
}
function add() {
  const remaining =
    scaled(props.advice.qty) -
    props.lines.reduce((sum, row) => sum + scaled(row.qty), 0n);
  edit.value = {
    index: props.lines.length,
    line: { qty: decimal(remaining > 0n ? remaining : 0n), wareBinId: '' },
  };
}
function save(line: PlanDraft) {
  if (!edit.value) return;
  const next = [...props.lines];
  next.splice(edit.value.index, 1, line);
  emit('change', next);
}
</script>
<template>
  <div class="my-2 flex flex-wrap items-center gap-3">
    <div class="font-semibold">{{ row.source.skuName }}</div>
    <span>{{ advice.ruleName || title('noRule') }}</span>
    <span>{{ title('available') }} {{ advice.qty }}</span>
    <Button class="ms-auto" @click="add">{{ title('addPlan') }}</Button>
  </div>
  <Grid :table-data="lines">
    <template #bin="{ row: line }">
      {{
        advice.allocations.find((item) => item.key === line.wareBinId)?.bin ??
        line.label
      }}
    </template>
    <template #actions="{ row: line, rowIndex }">
      <JoeTableAction
        :has-permission="hasPermission"
        :actions="actions(line, rowIndex)"
        :max-visible="2"
        :more-text="$t('common.action.more')"
      />
    </template>
  </Grid>
  <PutEditor
    v-if="edit"
    :row="row"
    :plan="edit.line"
    :warehouse-id="warehouseId"
    @save-plan="save"
    @closed="edit = undefined"
  />
</template>
