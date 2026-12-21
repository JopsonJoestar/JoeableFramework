<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';
import type { JoeTableActionItem } from '@joeable/ui';

import type {
  WareBinChanges,
  WareBinSave,
} from '#/api/basedata/ware-bin/model';

import { computed, markRaw, reactive, ref } from 'vue';

import { confirm } from '@vben/common-ui';

import { useVbenForm, z } from '@joeable/core/adapter/form';
import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { $t } from '@joeable/core/locales';
import { JoeTableAction } from '@joeable/ui';
import { Button, Input, InputNumber, message, Pagination } from 'antdv-next';

import { createWareBins } from '#/api/basedata/ware-bin';
import { WareZoneSelect } from '#/components/basedata';

import { useLocationEditor } from '../../shared/location/warehouse-location-management';
import {
  generateBins,
  initialRule,
  rangeCount,
  ranges,
  validatePreview,
  validateRule,
} from '../ware-bin-batch';
import Capacity from './ware-bin-capacity-form.vue';

const props = defineProps<{ warehouseId: string; wareZoneId?: string }>();
const emit = defineEmits<{ closed: []; saved: [] }>();
const rule = reactive(initialRule());
const estimated = computed(() => rangeCount(rule));
const zone = ref(props.wareZoneId);
const type = ref('SHELF');
const defaults = ref<WareBinChanges>({});
const rows = ref<WareBinSave[]>([]);
const preview = ref(false);
const page = ref(1);
const pageSize = 20;
const offset = computed(() => (page.value - 1) * pageSize);
// 预览只交给表格当前页的 20 行。行内输入直接修改草稿，跨页返回时保留编辑结果。
const visible = computed(() =>
  rows.value.slice(offset.value, offset.value + pageSize).map((bin, index) => ({
    bin,
    index: index + offset.value,
    number: index + offset.value + 1,
  })),
);
const textFields = ['wareBinCode', 'wareBinName', 'wareBinBarcode'] as const;
const coordinates = ['wareBinRow', 'wareBinColumn', 'wareBinLayer'] as const;
const sequence = ['putOrder', 'pickOrder'] as const;
const [PreviewGrid] = useVbenVxeGrid<{
  bin: WareBinSave;
  index: number;
  number: number;
}>({
  gridClass: 'p-0',
  gridOptions: {
    height: 'auto',
    border: true,
    showOverflow: false,
    cellConfig: { height: 48 },
    pagerConfig: { enabled: false },
    virtualYConfig: { enabled: false },
    columns: [
      { field: 'number', title: '#', width: 56 },
      ...textFields.map((key) => ({
        field: `bin.${key}`,
        title: $t(`warehouse.${key}`),
        minWidth: 158,
        slots: { default: key },
      })),
      ...coordinates.map((key) => ({
        field: `bin.${key}`,
        title: $t(`warehouse.${key}`),
        minWidth: 62,
      })),
      ...sequence.map((key) => ({
        field: `bin.${key}`,
        title: $t(`warehouse.${key}`),
        minWidth: 109,
        slots: { default: key },
      })),
      {
        field: 'operation',
        title: $t('common.field.operation'),
        width: 100,
        fixed: 'right',
        slots: { default: 'actions' },
      },
    ],
  },
});
const schema: VbenFormSchema[] = [
  {
    fieldName: 'wareZoneId',
    component: markRaw(WareZoneSelect),
    modelPropName: 'value',
    label: $t('warehouse.wareZoneId'),
    defaultValue: zone.value,
    componentProps: {
      warehouseId: props.warehouseId,
      placeholder: $t('warehouse.chooseZone'),
    },
    rules: 'required',
  },
  {
    fieldName: 'wareBinType',
    component: 'JoeDictSelect',
    label: $t('warehouse.wareBinType'),
    defaultValue: type.value,
    componentProps: { dictCode: 'WARE_BIN_TYPE', allowClear: false },
    rules: 'required',
  },
  {
    fieldName: 'prefix',
    component: 'Input',
    label: $t('warehouse.prefix'),
    defaultValue: rule.prefix,
    componentProps: { maxlength: 42, placeholder: $t('warehouse.prefixHint') },
    rules: z
      .string()
      .regex(/^[A-Za-z0-9]{0,42}$/, $t('warehouse.prefixError'))
      .optional(),
  },
  ...ranges.map((key) => ({
    fieldName: key,
    component: 'InputNumber' as const,
    label: $t(`warehouse.${key}`),
  })),
  ...(['startPut', 'startPick'] as const).map((key) => ({
    fieldName: key,
    component: 'InputNumber' as const,
    label: $t(`warehouse.${key}`),
    defaultValue: rule[key],
    componentProps: { class: 'w-full', min: 0, precision: 0 },
    rules: 'required',
  })),
  {
    fieldName: 'sameBarcode',
    component: 'Switch',
    label: $t('warehouse.sameBarcode'),
    defaultValue: rule.sameBarcode,
  },
];
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  wrapperClass: 'grid-cols-1 @[610px]:grid-cols-2 @[940px]:grid-cols-3',
  schema,
  handleValuesChange(values) {
    zone.value = values.wareZoneId;
    type.value = values.wareBinType;
    rule.prefix = values.prefix ?? '';
    rule.startPut = values.startPut;
    rule.startPick = values.startPick;
    rule.sameBarcode = values.sameBarcode;
  },
});
const { Drawer, submit, busy } = useLocationEditor({
  mode: 'create',
  title: $t('warehouse.batchCreate'),
  width: 'w-full lg:w-[1120px] max-w-full',
  snapshot: () => [zone.value, type.value, rule, defaults.value, rows.value],
  closed: () => emit('closed'),
  saved: () => emit('saved'),
  async save() {
    if (!preview.value) return false;
    const invalid = validatePreview(rows.value);
    if (invalid) {
      page.value = Math.floor(invalid.index / pageSize) + 1;
      message.warning(
        $t('warehouse.rowError', {
          row: invalid.index + 1,
          reason: $t(`warehouse.${invalid.reason}`),
        }),
      );
      return false;
    }
    await createWareBins(
      props.warehouseId,
      rows.value.map((row) => ({
        ...row,
        wareBinBarcode: row.wareBinBarcode || undefined,
      })),
    );
    return true;
  },
});
async function generate() {
  const validation = await form.validate();
  if (!validation.valid) return;
  const reason = validateRule(rule);
  if (!zone.value || !type.value || reason) {
    message.warning(
      zone.value
        ? $t(`warehouse.${reason ?? 'required'}`)
        : $t('warehouse.chooseZone'),
    );
    return;
  }
  if (rows.value.length > 0) {
    try {
      await confirm({ title: $t('warehouse.regenerate'), icon: 'warning' });
    } catch {
      return;
    }
  }
  rows.value = generateBins(rule, {
    ...defaults.value,
    warehouseId: props.warehouseId,
    wareZoneId: zone.value,
    wareBinType: type.value,
  });
  page.value = 1;
  preview.value = true;
}
function remove(index: number): JoeTableActionItem[] {
  return [
    {
      key: 'delete',
      type: 'delete',
      text: $t('common.action.delete'),
      onClick: () => {
        rows.value.splice(index, 1);
        page.value = Math.max(
          1,
          Math.min(page.value, Math.ceil(rows.value.length / pageSize)),
        );
      },
    },
  ];
}
</script>
<template>
  <Drawer>
    <div class="mb-5 flex items-center gap-3 border-b pb-3 font-medium">
      <span :class="preview ? 'text-muted-foreground' : 'text-primary'">
        1 · {{ $t('warehouse.batchRule') }}
      </span>
      <span class="h-px w-8 bg-border"> </span>
      <span :class="preview ? 'text-primary' : 'text-muted-foreground'">
        2 · {{ $t('warehouse.batchPreview') }}
      </span>
    </div>
    <div v-show="!preview">
      <Form>
        <template v-for="range in ranges" :key="range" #[range]>
          <div class="flex w-full min-w-0 items-center gap-2">
            <InputNumber
              v-model:value="rule[range][0]"
              :min="1"
              :max="99"
              :precision="0"
              class="min-w-0 flex-1"
              :aria-label="`${$t(`warehouse.${range}`)} 1`"
            />
            <span>–</span>
            <InputNumber
              v-model:value="rule[range][1]"
              :min="1"
              :max="99"
              :precision="0"
              class="min-w-0 flex-1"
              :aria-label="`${$t(`warehouse.${range}`)} 2`"
            />
          </div>
        </template>
      </Form>
      <Capacity v-model="defaults" />
    </div>
    <div v-if="preview">
      <div class="mb-3 flex flex-wrap items-center justify-between gap-2">
        <span class="font-medium">
          {{ $t('warehouse.expected', { count: rows.length }) }}
        </span>
        <Pagination
          size="small"
          :show-size-changer="false"
          :current="page"
          :page-size="pageSize"
          :total="rows.length"
          @change="(next) => (page = next)"
        />
      </div>
      <div class="h-[min(58vh,720px)] min-w-0">
        <PreviewGrid :table-data="visible">
          <template
            v-for="key in textFields"
            :key="key"
            #[key]="{ row: { bin } }"
          >
            <Input
              v-model:value="bin[key]"
              :aria-label="$t(`warehouse.${key}`)"
              :maxlength="key === 'wareBinCode' ? 50 : 100"
            />
          </template>
          <template
            v-for="key in sequence"
            :key="key"
            #[key]="{ row: { bin } }"
          >
            <InputNumber
              v-model:value="bin[key]"
              class="!w-full"
              :aria-label="$t(`warehouse.${key}`)"
              :min="0"
              :precision="0"
            />
          </template>
          <template #actions="{ row }">
            <JoeTableAction
              :actions="remove(row.index)"
              align="center"
              :more-text="$t('common.action.more')"
            />
          </template>
        </PreviewGrid>
      </div>
    </div>
    <template #footer>
      <template v-if="!preview">
        <span
          class="me-auto text-sm"
          :class="validateRule(rule) ? 'text-destructive' : 'text-primary'"
        >
          {{
            validateRule(rule)
              ? $t(`warehouse.${validateRule(rule)}`)
              : $t('warehouse.expected', { count: estimated })
          }}
        </span>
        <Button
          type="primary"
          :disabled="!!validateRule(rule)"
          @click="generate"
        >
          {{ $t('warehouse.preview') }}
        </Button>
      </template>
      <template v-else>
        <Button :disabled="busy" @click="preview = false">
          {{ $t('warehouse.back') }}
        </Button>
        <Button
          type="primary"
          :disabled="!rows.length"
          :loading="busy"
          @click="submit(false)"
        >
          {{ $t('warehouse.saveBatch', { count: rows.length }) }}
        </Button>
      </template>
    </template>
  </Drawer>
</template>
