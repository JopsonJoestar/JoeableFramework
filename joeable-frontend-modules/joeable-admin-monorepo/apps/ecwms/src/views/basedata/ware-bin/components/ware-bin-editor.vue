<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type { EditorData } from '../../shared/location/warehouse-location-management';

import type { WareBinRow, WareBinSave } from '#/api/basedata/ware-bin/model';

import { markRaw, ref } from 'vue';

import { useVbenForm, z } from '@joeable/core/adapter/form';
import { $t } from '@joeable/core/locales';
import { Button } from 'antdv-next';

import { saveWareBin } from '#/api/basedata/ware-bin';
import { WareZoneSelect } from '#/components/basedata';

import { useLocationEditor } from '../../shared/location/warehouse-location-management';
import Capacity from './ware-bin-capacity-form.vue';

const props = defineProps<
  EditorData<WareBinRow> & { warehouseId: string; wareZoneId?: string }
>();
const emit = defineEmits<{
  closed: [];
  saved: [again: boolean, zoneId: string];
}>();
const readOnly = props.mode === 'detail';
const creating = props.mode === 'create';
const row = props.row;
const draft = ref<WareBinSave>({
  warehouseId: props.warehouseId,
  wareZoneId: row?.wareZoneId ?? props.wareZoneId ?? '',
  wareBinId: row?.wareBinId,
  version: row?.version,
  wareBinCode: row?.wareBinCode ?? '',
  wareBinName: row?.wareBinName ?? '',
  wareBinBarcode: row?.wareBinBarcode,
  wareBinType: row?.wareBinType ?? 'SHELF',
  enabled: row?.enabled ?? true,
  remark: row?.remark,
  wareBinRow: row?.wareBinRow,
  wareBinColumn: row?.wareBinColumn,
  wareBinLayer: row?.wareBinLayer,
  putOrder: row?.putOrder,
  pickOrder: row?.pickOrder,
  wareBinLength: row?.wareBinLength,
  wareBinWidth: row?.wareBinWidth,
  wareBinHeight: row?.wareBinHeight,
  maxQty: row?.maxQty,
  maxArea: row?.maxArea,
  maxVolume: row?.maxVolume,
  maxWeight: row?.maxWeight,
  maxPalletQty: row?.maxPalletQty,
  sizeUnit: row?.sizeUnit,
  qtyUnit: row?.qtyUnit,
  volumeUnit: row?.volumeUnit,
  areaUnit: row?.areaUnit,
  weightUnit: row?.weightUnit,
});
const coordinates = [
  'wareBinRow',
  'wareBinColumn',
  'wareBinLayer',
  'putOrder',
  'pickOrder',
] as const;
const required = z
  .string({ error: $t('common.message.required') })
  .regex(/\S/, $t('common.message.required'));
const field = (key: keyof WareBinSave) => ({
  fieldName: key,
  label: $t(`warehouse.${key}`),
  defaultValue: draft.value[key] ?? undefined,
});
const schema: VbenFormSchema[] = [
  {
    type: 'group',
    title: $t('common.field.basic'),
    collapsible: false,
    children: [
      {
        ...field('wareZoneId'),
        component: markRaw(WareZoneSelect),
        modelPropName: 'value',
        componentProps: {
          warehouseId: props.warehouseId,
          disabled: readOnly,
          placeholder: $t('warehouse.chooseZone'),
        },
        rules: required,
      },
      {
        ...field('wareBinType'),
        component: 'JoeDictSelect',
        componentProps: {
          dictCode: 'WARE_BIN_TYPE',
          disabled: readOnly,
          allowClear: false,
        },
        rules: required,
      },
      {
        ...field('wareBinCode'),
        component: 'Input',
        componentProps: { disabled: !creating, maxlength: 50 },
        rules: required.max(50),
      },
      {
        ...field('wareBinName'),
        component: 'Input',
        componentProps: { disabled: readOnly, maxlength: 100 },
        rules: required.max(100),
      },
      {
        ...field('wareBinBarcode'),
        component: 'Input',
        componentProps: {
          disabled: readOnly,
          maxlength: 100,
          allowClear: true,
        },
      },
      {
        ...field('enabled'),
        component: 'Switch',
        componentProps: { disabled: !creating },
      },
      {
        ...field('remark'),
        component: 'Textarea',
        label: $t('common.field.remark'),
        componentProps: { disabled: readOnly, maxlength: 500, rows: 2 },
        formItemClass: 'col-span-full',
      },
    ],
  },
  {
    type: 'group',
    title: $t('warehouse.location'),
    collapsible: false,
    children: coordinates.map((key) => ({
      ...field(key),
      component: 'InputNumber' as const,
      componentProps: {
        min: 0,
        max: 2_147_483_647,
        precision: 0,
        class: 'w-full',
        disabled: readOnly,
      },
    })),
  },
];
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  wrapperClass: 'grid-cols-1 @[610px]:grid-cols-2',
  schema,
  handleValuesChange(values) {
    Object.assign(draft.value, values);
  },
});
const titles = {
  create: 'warehouse.newBin',
  detail: 'warehouse.viewBin',
  edit: 'warehouse.editBin',
};
const { Drawer, busy, submit } = useLocationEditor({
  mode: props.mode,
  title: $t(titles[props.mode]),
  snapshot: () => draft.value,
  closed: () => emit('closed'),
  saved: (again) => emit('saved', again, draft.value.wareZoneId),
  async save() {
    const current = draft.value;
    const validation = await form.validate();
    if (!validation.valid) return false;
    await saveWareBin({
      ...current,
      enabled: creating ? current.enabled : undefined,
      wareBinBarcode: current.wareBinBarcode || undefined,
    });
    return true;
  },
});
</script>
<template>
  <Drawer>
    <Form />
    <Capacity v-model="draft" :disabled="readOnly" />
    <template v-if="creating" #prepend-footer>
      <Button :disabled="busy" @click="submit(true)">
        {{ $t('warehouse.continue') }}
      </Button>
    </template>
  </Drawer>
</template>
