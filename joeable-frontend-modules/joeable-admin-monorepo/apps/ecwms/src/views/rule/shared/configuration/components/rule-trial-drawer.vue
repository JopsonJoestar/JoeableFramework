<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import type {
  Fields,
  Kind,
  RuleConfig,
  Trial,
} from '#/api/rule/shared/configuration/model';

import { computed, onMounted, ref, shallowRef } from 'vue';

import { confirm, useVbenDrawer } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { $t } from '@joeable/core/locales';
import { JoeTableAction } from '@joeable/ui';
import { Button, message, Pagination } from 'antdv-next';

import { getBaseOptions } from '#/api/basedata/shared/options';
import { ruleApis } from '#/views/rule/shared/configuration/rule-apis';

import { samples } from '../rule-config';
import { sampleField, scopeFields, title } from '../rule-forms';
import { commonFields, required, sample } from '../rule-samples';
import SampleEditor from './rule-sample-editor.vue';
import TrialResult from './rule-trial-result.vue';
const props = defineProps<{
  kind: Kind;
  warehouseId?: string;
  draft?: RuleConfig;
}>();
const emit = defineEmits<{ closed: [] }>();
const { kind, draft } = props;
const result = shallowRef<Trial>();
const busy = ref(false);
const rows = shallowRef<Fields[]>([]);
const single = shallowRef<{
  index: number;
  row: Fields;
  warehouseId: string;
}>();
const names = ref<Record<string, string>>({});
const page = ref(1);
const visible = computed(() =>
  rows.value
    .slice((page.value - 1) * 10, page.value * 10)
    .map((row, i) => ({ ...row, index: (page.value - 1) * 10 + i })),
);
const wave = kind === 'wave';
const schema = scopeFields(
  kind,
  draft ?? { warehouseId: props.warehouseId },
  !!draft,
  true,
);
if (!wave) {
  const data: Fields = {
    qty: kind === 'put' ? 100 : 55,
    shipperId: 'OWNER',
    qcStatus: 'NORMAL',
    bonded: false,
  };
  for (const name of [
    ...commonFields,
    ...(kind === 'put' ? ['area'] : ['countryCode', 'piece', 'net']),
  ])
    schema.push(sampleField(name, data, required.has(name)));
}
let request = 0;
let client = draft?.entrusterId;
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  schema,
  handleValuesChange(v, fields) {
    result.value = undefined;
    request++;
    if (fields.includes('warehouseId')) {
      if (!draft) {
        void form.setFieldValue('entrusterId', undefined);
      }
      rows.value = [];
      names.value = {};
      page.value = 1;
    }
    if (!wave && fields.includes('entrusterId') && v.entrusterId !== client) {
      client = v.entrusterId;
      void form.setFieldValue('skuId', undefined);
    }
  },
});
const columns = {
  wave: ['orderNo', 'platform', 'locoutType', 'created'],
  put: ['wareBinId', 'planned', 'qty', 'volume', 'area'],
  pick: ['source', 'wareBinId', 'qty', 'usedQty', 'frozenQty', 'cartons'],
}[kind];
const [Grid] = useVbenVxeGrid<Fields>({
  gridClass: 'p-0',
  gridOptions: {
    height: 'auto',
    border: true,
    pagerConfig: { enabled: false },
    virtualYConfig: { enabled: false },
    columns: [
      ...columns.map((name) => ({
        field: name,
        title: title(name),
        minWidth: name === 'wareBinId' || name === 'created' ? 174 : 106,
        slots: { default: name },
      })),
      {
        field: 'actions',
        title: title('action'),
        width: 138,
        fixed: 'right',
        slots: { default: 'actions' },
      },
    ],
  },
});
function display(name: string, value: Fields[string]) {
  if (name === 'wareBinId') return names.value[String(value)] ?? value;
  if (typeof value === 'boolean') return title(value ? 'YES' : 'NO');
  return value ?? '—';
}
function actions(i: number): JoeTableActionItem[] {
  return [
    {
      key: 'edit',
      type: 'edit',
      text: $t('common.action.edit'),
      onClick: () => open(i),
    },
    {
      key: 'delete',
      type: 'delete',
      text: $t('common.action.delete'),
      onClick: () => {
        rows.value = rows.value.filter((_, j) => j !== i);
        page.value = Math.max(
          1,
          Math.min(page.value, Math.ceil(rows.value.length / 10)),
        );
        result.value = undefined;
        request++;
      },
    },
  ];
}
async function open(index: number) {
  const values = await form.getValues<Fields>();
  if (!values.warehouseId) {
    message.warning(title('needWarehouse'));
    return;
  }
  if (index >= { pick: 1000, wave: 2000, put: 3000 }[kind]) {
    message.warning(title('limit'));
    return;
  }
  single.value = {
    index,
    row: rows.value[index] ?? sample(kind, values, index + 1),
    warehouseId: String(values.warehouseId),
  };
}
async function changed(row: Fields) {
  if (!single.value) return;
  const { index, warehouseId } = single.value;
  const all = [...rows.value];
  all[index] = row;
  rows.value = all;
  result.value = undefined;
  request++;
  page.value = Math.floor(index / 10) + 1;
  const id = String(row.wareBinId);
  if (!wave && !names.value[id]) {
    const result = await getBaseOptions('ware-bin', {
      warehouseId,
      value: id,
      page: 1,
      pageSize: 1,
    });
    names.value[id] = result.items?.[0]?.label ?? id;
  }
}
async function load(clear = false) {
  if (rows.value.length > 0) {
    try {
      await confirm({
        title: title(clear ? 'clear' : 'sampleConfirm'),
        icon: 'warning',
      });
    } catch {
      return;
    }
  }
  if (clear) {
    rows.value = [];
    page.value = 1;
    result.value = undefined;
    request++;
    return;
  }
  const validation = await form.validate();
  if (!validation.valid) return;
  const values = await form.getValues<Fields>();
  if (wave && (!values.entrusterId || !values.carrierId)) {
    message.warning(title('waveHint'));
    return;
  }
  busy.value = true;
  try {
    const seq = ++request;
    if (wave)
      rows.value = Array.from({ length: 150 }, (_, i) =>
        sample(kind, values, i + 1),
      );
    else {
      const options = await getBaseOptions('ware-bin', {
        warehouseId: String(values.warehouseId),
        page: 1,
        pageSize: 10,
      });
      if (seq !== request) return;
      const bin = options.items?.find((b) => b.enabled);
      if (!bin) {
        message.warning(title('needBin'));
        return;
      }
      names.value[bin.value] = bin.label;
      rows.value = [sample(kind, values, 1, bin.value)];
    }
    result.value = undefined;
    page.value = 1;
  } finally {
    busy.value = false;
  }
}
async function run() {
  if (busy.value) return;
  const validation = await form.validate();
  if (!validation.valid) return;
  const context = await form.getValues<Fields>();
  const seq = ++request;
  busy.value = true;
  result.value = undefined;
  try {
    const data = await ruleApis[kind].simulate({
      ...(wave ? {} : context),
      warehouseId: String(context.warehouseId),
      draft,
      [samples[kind]]: rows.value,
    });
    if (seq === request) result.value = data;
  } finally {
    busy.value = false;
  }
}
const [Drawer, drawer] = useVbenDrawer({
  class: 'w-full sm:w-[1060px]',
  contentClass: '@container p-4',
  title: `${title(kind)} · ${title(draft ? 'specified' : 'auto')}`,
  onClosed: () => emit('closed'),
  showConfirmButton: false,
  cancelText: $t('common.action.close'),
});
onMounted(() => drawer.open());
</script>
<template>
  <Drawer>
    <p class="mb-4 text-sm text-muted-foreground">
      {{ draft?.ruleName }} {{ title('sampleHint') }}
    </p>
    <Form />
    <div class="mb-2 flex flex-wrap items-center gap-2">
      <h3 class="me-auto font-semibold">
        {{ title(samples[kind]) }} ({{ rows.length }})
      </h3>
      <Button :disabled="busy" @click="load()">{{ title('sample') }}</Button>
      <Button :disabled="busy" @click="open(rows.length)">
        {{ title('addRow') }}
      </Button>
      <Button
        v-if="rows.length"
        type="text"
        :disabled="busy"
        @click="load(true)"
      >
        {{ title('clear') }}
      </Button>
    </div>
    <p class="mb-2 text-xs text-muted-foreground">{{ title(`${kind}Hint`) }}</p>
    <div
      v-if="rows.length"
      :style="{
        height: `${Math.max(190, Math.min(342, visible.length * 46 + 54))}px`,
      }"
    >
      <Grid :table-data="visible">
        <template v-for="name in columns" :key="name" #[name]="{ row }">
          {{ display(name, row[name]) }}
        </template>
        <template #actions="{ row }">
          <JoeTableAction :actions="actions(Number(row.index))" />
        </template>
      </Grid>
    </div>
    <Pagination
      v-if="rows.length > 10"
      v-model:current="page"
      class="my-2"
      size="small"
      :page-size="10"
      :show-size-changer="false"
      :total="rows.length"
    />
    <TrialResult v-if="result" :result="result" :kind="kind" />
    <template #prepend-footer>
      <Button type="primary" :loading="busy" @click="run">
        {{ title('run') }}
      </Button>
    </template>
  </Drawer>
  <SampleEditor
    v-if="single"
    :kind="kind"
    :row="single.row"
    :warehouse-id="single.warehouseId"
    :creating="single.index >= rows.length"
    @saved="changed"
    @closed="single = undefined"
  />
</template>
