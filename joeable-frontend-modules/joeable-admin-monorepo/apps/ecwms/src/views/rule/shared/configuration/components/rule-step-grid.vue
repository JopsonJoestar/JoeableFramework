<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import type { BaseOption } from '#/api/basedata/shared/options/model';
import type {
  Definition,
  Fields,
  Kind,
  Step,
} from '#/api/rule/shared/configuration/model';

import { ref, shallowRef, watch } from 'vue';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { JoeTableAction, useJoeDict } from '@joeable/ui';
import { Button, message, Tag } from 'antdv-next';

import { getBaseOptions } from '#/api/basedata/shared/options';

import { reorder } from '../rule-config';
import { dictionaries, title } from '../rule-forms';
import StepEditor from './rule-step-editor.vue';
const props = defineProps<{
  kind: Kind;
  steps: Step[];
  warehouseId?: string;
  catalog: Definition[];
  editable: boolean;
}>();
const emit = defineEmits<{ change: [steps: Step[]] }>();
const { hasPermission } = useSysRights();
const dict = Object.fromEntries(
  Object.entries(dictionaries).map(([key, value]) => [key, useJoeDict(value)]),
);
const zones = shallowRef<BaseOption[]>([]);
const index = ref<number>();
const from = ref(-1);
watch(
  () => props.warehouseId,
  async (id, _, cleanup) => {
    zones.value = [];
    if (!id || !hasPermission('Ecwms:BaseData:WareZone:Options')) return;
    const controller = new AbortController();
    cleanup(() => controller.abort());
    try {
      const all: BaseOption[] = [];
      for (let page = 1; ; page++) {
        const data = await getBaseOptions(
          'ware-zone',
          { warehouseId: id, page, pageSize: 50 },
          controller.signal,
        );
        if (controller.signal.aborted) return;
        const items = data.items ?? [];
        all.push(...items);
        if (items.length === 0 || all.length >= data.total) break;
      }
      zones.value = all.filter((v) => v.enabled);
    } catch {
      /* 已由请求层提示 */
    }
  },
  { immediate: true },
);
function params(row: Step) {
  const fields: Fields = {
    ...row.ruleParams,
    measureDimension: row.measureDimension,
    missingExpiryPolicy: row.missingExpiryPolicy,
  };
  return (
    Object.entries(fields)
      .filter(([, value]) => value !== null && value !== undefined)
      .map(([key, value]) => {
        const formatted = (Array.isArray(value) ? value : [value]).map((v) => {
          if (key === 'wareZoneIds')
            return zones.value.find((z) => z.value === v)?.label ?? v;
          if (typeof v === 'boolean') return title(v ? 'YES' : 'NO');
          if (
            ['end', 'start'].includes(key) ||
            (key === 'values' && row.ruleCode !== 'TYPE')
          )
            return v;
          return dict[key]?.getLabel(String(v)) ?? title(String(v));
        });
        return `${title(key)} · ${formatted.join(' / ') || title('all')}`;
      })
      .join('  ·  ') || '—'
  );
}
const [Grid] = useVbenVxeGrid<Step>({
  gridClass: 'p-0',
  gridOptions: {
    height: 'auto',
    border: true,
    showOverflow: false,
    pagerConfig: { enabled: false },
    virtualYConfig: { enabled: false },
    rowConfig: { keyField: 'ruleCode' },
    columns: [
      {
        field: 'ruleOrder',
        title: title('ruleOrder'),
        width: 100,
        slots: { default: 'order' },
      },
      {
        field: 'ruleCode',
        title: title('ruleCode'),
        minWidth: 140,
        slots: { default: 'code' },
      },
      {
        field: 'ruleParams',
        title: title('param'),
        minWidth: 208,
        slots: { default: 'params' },
      },
      {
        field: 'enabled',
        title: title('enabled'),
        width: 98,
        slots: { default: 'status' },
      },
      {
        field: 'actions',
        title: title('action'),
        width: 185,
        fixed: 'right',
        visible: props.editable,
        slots: { default: 'actions' },
      },
    ],
  },
});
function open(i: number) {
  if (!props.warehouseId) {
    message.warning(title('needWarehouse'));
    return;
  }
  index.value = i;
}
function save(item: Step, i: number) {
  const copy = [...props.steps];
  copy.splice(i, 1, item);
  emit(
    'change',
    copy.toSorted((a, b) => a.ruleOrder - b.ruleOrder),
  );
}
function move(i: number, to: number) {
  emit('change', reorder(props.steps, i, to));
}
function actions(i: number): JoeTableActionItem[] {
  const item = props.steps[i];
  if (!item) return [];
  const toggle = item.enabled ? 'disable' : 'enable';
  return [
    {
      key: 'edit',
      type: 'edit',
      text: $t('common.action.edit'),
      onClick: () => open(i),
    },
    {
      key: 'up',
      text: title('up'),
      disabled: i === 0,
      onClick: () => move(i, i - 1),
    },
    {
      key: 'down',
      text: title('down'),
      disabled: i === props.steps.length - 1,
      onClick: () => move(i, i + 1),
    },
    {
      key: toggle,
      type: toggle,
      text: $t(`common.action.${toggle}`),
      onClick: () => save({ ...item, enabled: !item.enabled }, i),
    },
    {
      key: 'delete',
      type: 'delete',
      text: $t('common.action.delete'),
      onClick: () =>
        emit(
          'change',
          props.steps.filter((_, j) => i !== j),
        ),
    },
  ];
}
</script>
<template>
  <div class="mb-2 flex flex-wrap items-center gap-2">
    <p class="me-auto text-xs text-muted-foreground">{{ title('sortHint') }}</p>
    <Button
      v-if="editable"
      :disabled="!catalog.length || steps.length >= catalog.length"
      @click="open(steps.length)"
    >
      ＋ {{ title('addStep') }}
    </Button>
  </div>
  <div
    v-if="steps.length"
    :style="{
      height: `${Math.max(190, Math.min(490, steps.length * 52 + 54))}px`,
    }"
  >
    <Grid :table-data="steps">
      <template #order="{ rowIndex, row }">
        <span
          class="block p-1"
          :class="editable ? 'cursor-grab' : ''"
          :title="editable ? title('drag') : undefined"
          :draggable="editable"
          @dragstart="from = rowIndex"
          @dragover.prevent
          @drop.prevent="editable && move(from, rowIndex)"
          @dragend="from = -1"
        >
          {{ editable ? '⠿ ' : '' }}{{ row.ruleOrder }}
        </span>
      </template>
      <template #code="{ row }">{{ title(`code${row.ruleCode}`) }}</template>
      <template #params="{ row }">
        <span class="break-words">{{ params(row) }}</span>
        <span v-if="row.remark" class="block text-xs text-muted-foreground">{{
          row.remark
        }}</span>
      </template>
      <template #status="{ row }">
        <Tag :color="row.enabled ? 'green' : undefined">
          {{
            $t(row.enabled ? 'common.status.enabled' : 'common.status.disabled')
          }}
        </Tag>
      </template>
      <template #actions="{ rowIndex }">
        <JoeTableAction
          :has-permission="hasPermission"
          :actions="actions(rowIndex)"
          :max-visible="2"
          :more-text="$t('common.action.more')"
        />
      </template>
    </Grid>
  </div>
  <p
    v-else
    class="rounded-md border border-dashed p-8 text-center text-sm text-muted-foreground"
  >
    {{ title('emptyStep') }}
  </p>
  <StepEditor
    v-if="index != null"
    :kind="kind"
    :catalog="catalog"
    :index="index"
    :steps="steps"
    :zones="zones"
    @saved="save($event, index)"
    @closed="index = undefined"
  />
</template>
