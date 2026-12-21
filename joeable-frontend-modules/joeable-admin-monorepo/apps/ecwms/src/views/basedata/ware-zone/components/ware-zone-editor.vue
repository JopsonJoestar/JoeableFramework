<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type { EditorData } from '../../shared/location/warehouse-location-management';

import type { WareZoneRow, WareZoneSave } from '#/api/basedata/ware-zone/model';

import { ref } from 'vue';

import { useVbenForm, z } from '@joeable/core/adapter/form';
import { $t } from '@joeable/core/locales';
import { Button } from 'antdv-next';

import { saveWareZone } from '#/api/basedata/ware-zone';

import { useLocationEditor } from '../../shared/location/warehouse-location-management';

const props = defineProps<EditorData<WareZoneRow> & { warehouseId: string }>();
const emit = defineEmits<{ closed: []; saved: [again: boolean] }>();
const { row, mode } = props;
const detail = mode === 'detail';
const creating = mode === 'create';
const required = z
  .string({ error: $t('common.message.required') })
  .regex(/\S/, $t('common.message.required'));
const changes = ref({});
const schema: VbenFormSchema[] = [
  {
    fieldName: 'wareZoneCode',
    label: $t('warehouse.wareZoneCode'),
    component: 'Input',
    componentProps: { disabled: !creating, maxlength: 50 },
    defaultValue: row?.wareZoneCode,
    rules: required.max(50),
  },
  {
    fieldName: 'wareZoneName',
    label: $t('warehouse.wareZoneName'),
    component: 'Input',
    componentProps: { disabled: detail, maxlength: 100 },
    defaultValue: row?.wareZoneName,
    rules: required.max(100),
  },
  {
    fieldName: 'wareZoneMode',
    label: $t('warehouse.wareZoneMode'),
    component: 'JoeDictSelect',
    componentProps: { disabled: detail, dictCode: 'WARE_ZONE_MODE' },
    defaultValue: row?.wareZoneMode ?? 'GENERAL',
    rules: required,
  },
  {
    fieldName: 'wareZoneType',
    label: $t('warehouse.wareZoneType'),
    component: 'JoeDictSelect',
    componentProps: { disabled: detail, dictCode: 'WARE_ZONE_TYPE' },
    defaultValue: row?.wareZoneType ?? 'STORAGE',
    rules: required,
  },
  {
    fieldName: 'enabled',
    label: $t('warehouse.enabled'),
    component: 'Switch',
    componentProps: { disabled: !creating },
    defaultValue: row?.enabled ?? true,
  },
  {
    fieldName: 'remark',
    label: $t('common.field.remark'),
    component: 'Textarea',
    componentProps: { disabled: detail, maxlength: 500, rows: 3 },
    defaultValue: row?.remark,
  },
];
const [Form, form] = useVbenForm({
  layout: 'horizontal',
  wrapperClass: 'grid-cols-1',
  schema,
  handleValuesChange(values) {
    changes.value = values;
  },
});
const titles = {
  create: 'warehouse.newZone',
  detail: 'warehouse.viewZone',
  edit: 'warehouse.editZone',
};
const { Drawer, busy, submit } = useLocationEditor({
  mode,
  title: $t(titles[mode]),
  width: 'w-full sm:w-[490px]',
  snapshot: () => changes.value,
  closed: () => emit('closed'),
  saved: (again) => emit('saved', again),
  async save() {
    const validation = await form.validate();
    if (!validation.valid) return false;
    const values = await form.getValues<WareZoneSave>();
    await saveWareZone({
      ...values,
      enabled: creating ? values.enabled : undefined,
      warehouseId: props.warehouseId,
      wareZoneId: row?.wareZoneId,
      version: row?.version,
    });
    return true;
  },
});
</script>
<template>
  <Drawer>
    <Form />
    <template v-if="creating" #prepend-footer>
      <Button :disabled="busy" @click="submit(true)">
        {{ $t('warehouse.continue') }}
      </Button>
    </template>
  </Drawer>
</template>
