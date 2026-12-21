<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type { VehicleRow } from '#/api/basedata/vehicle/model';
import type { EditorMode } from '#/components/basedata/use-catalog-editor';

import { markRaw, onMounted, ref } from 'vue';

import { useVbenDrawer } from '@vben/common-ui';

import { formValidation, useVbenForm, z } from '@joeable/core/adapter/form';
import { useEditorGuard } from '@joeable/core/hooks/use-editor-guard';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { Button, message } from 'antdv-next';

import { getVehicleIdentity, saveVehicle } from '#/api/basedata/vehicle';
import { UnitSelect } from '#/components/basedata';
import SecureNumber from '#/views/basedata/customer/components/customer-secure-number.vue';

const { mode, row = undefined } = defineProps<{
  mode: EditorMode;
  row?: VehicleRow;
}>();
const emit = defineEmits<{ closed: [again: boolean]; saved: [] }>();
const { hasPermission } = useSysRights();
const readonly = mode === 'detail';
const creating = mode === 'create';
const titles = {
  create: 'partner.vehicleCreate',
  edit: 'partner.vehicleEdit',
  detail: 'partner.vehicleDetail',
};
const again = ref(false);
const required = z
  .string({ error: $t('common.message.required') })
  .regex(/\S/, $t('common.message.required'));
const schema: VbenFormSchema[] = [
  {
    type: 'group',
    title: $t('common.field.basic'),
    collapsible: false,
    children: [
      {
        component: 'Input',
        fieldName: 'vehicleNo',
        label: $t('partner.vehicleNo'),
        defaultValue: row?.vehicleNo,
        rules: required.max(50),
        componentProps: { maxlength: 50, disabled: readonly },
      },
      {
        component: 'JoeDictSelect',
        fieldName: 'vehicleType',
        label: $t('partner.vehicleType'),
        defaultValue: row?.vehicleType,
        rules: 'selectRequired',
        componentProps: { dictCode: 'VEHICLE_TYPE', disabled: readonly },
      },
      {
        component: 'Input',
        fieldName: 'companyName',
        label: $t('partner.companyName'),
        formItemClass: 'col-span-full',
        defaultValue: row?.companyName,
        componentProps: { maxlength: 255, disabled: readonly },
      },
      {
        component: 'InputNumber',
        fieldName: 'vehicleWeight',
        label: $t('partner.vehicleWeight'),
        defaultValue: row?.vehicleWeight,
        rules: z
          .union([z.string(), z.number()])
          .nullish()
          .refine(
            (value) =>
              value === undefined ||
              value === null ||
              value === '' ||
              /^\d{1,12}(?:\.\d{1,6})?$/.test(String(value)),
            $t('partner.invalidWeight'),
          ),
        componentProps: {
          class: 'w-full',
          min: 0,
          precision: 6,
          stringMode: true,
          disabled: readonly,
        },
      },
      {
        component: markRaw(UnitSelect),
        modelPropName: 'value',
        fieldName: 'weightUnit',
        label: $t('partner.weightUnit'),
        defaultValue: row?.weightUnit,
        dependencies: {
          triggerFields: ['vehicleWeight'],
          resolve: ({ values }) => ({
            rules: z
              .string()
              .nullish()
              .refine(
                (unit) =>
                  !!unit ||
                  values.vehicleWeight === undefined ||
                  values.vehicleWeight === null ||
                  values.vehicleWeight === '',
                $t('partner.weightRequired'),
              ),
          }),
        },
        componentProps: { unitType: 'W', allowClear: true, disabled: readonly },
      },
    ],
  },
  {
    type: 'group',
    title: $t('partner.driver'),
    collapsible: false,
    children: [
      {
        component: 'Input',
        fieldName: 'driverName',
        label: $t('partner.driverName'),
        defaultValue: row?.driverName,
        componentProps: { maxlength: 100, disabled: readonly },
      },
      {
        component: 'Input',
        fieldName: 'driverPhone',
        label: $t('partner.driverPhone'),
        defaultValue: row?.driverPhone,
        componentProps: { maxlength: 50, disabled: readonly },
      },
      {
        component: markRaw(SecureNumber),
        modelPropName: 'value',
        fieldName: 'driverIdCard',
        label: $t('partner.driverIdCard'),
        formItemClass: 'col-span-full',
        defaultValue: row?.driverIdCard,
        componentProps: {
          maxlength: 50,
          disabled: readonly,
          existing: !!row,
          reveal:
            row && hasPermission('Ecwms:BaseData:Vehicle:Identity')
              ? () => getVehicleIdentity(row.vehicleId)
              : undefined,
        },
      },
    ],
  },
  {
    component: 'Switch',
    fieldName: 'enabled',
    label: $t('common.status.enabled'),
    defaultValue: row?.enabled ?? true,
    componentProps: { disabled: !creating },
  },
  {
    component: 'Textarea',
    fieldName: 'remark',
    label: $t('common.field.remark'),
    formItemClass: 'col-span-full',
    defaultValue: row?.remark,
    componentProps: { maxlength: 500, rows: 3, disabled: readonly },
  },
];
const [Form, form] = useVbenForm({ layout: 'horizontal', schema });
const guard = useEditorGuard(form);

async function save(continuous = false) {
  if (readonly) return;
  await guard.submit(
    drawer,
    async (values) => {
      const { enabled, driverIdCard, ...data } = values;
      await saveVehicle(
        {
          ...data,
          ...(row
            ? { vehicleId: row.vehicleId, version: row.version }
            : { enabled }),
          driverIdCard: driverIdCard?.includes('*') ? undefined : driverIdCard,
        },
        formValidation(form),
      );
      again.value = continuous;
    },
    () => {
      message.success($t('common.message.saved'));
      emit('saved');
    },
  );
}
const [Drawer, drawer] = useVbenDrawer({
  class: 'w-full sm:w-[640px]',
  contentClass: '@container p-5',
  title: $t(titles[mode]),
  showConfirmButton: !readonly,
  confirmText: $t('common.action.save'),
  cancelText: readonly ? $t('common.action.close') : undefined,
  onConfirm: () => save(),
  onBeforeClose: guard.onBeforeClose,
  onClosed: () => emit('closed', again.value),
});
onMounted(() => drawer.open());
</script>
<template>
  <Drawer>
    <Form />
    <template #prepend-footer>
      <Button v-if="creating" class="me-auto" @click="save(true)">
        {{ $t('partner.continue') }}
      </Button>
    </template>
  </Drawer>
</template>
