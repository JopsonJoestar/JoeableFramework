<script setup lang="ts">
import type { VbenFormSchema } from '#/adapter/form';
import type { SysOrgRow } from '#/api/rights/sys-org/model';

import { onMounted } from 'vue';

import { useVbenDrawer } from '@vben/common-ui';

import { message } from 'antdv-next';

import { formValidation, useVbenForm, z } from '#/adapter/form';
import { saveOrg } from '#/api/rights/sys-org';
import { OrgType } from '#/api/rights/sys-org/model';
import { $t } from '#/locales';

const props = defineProps<{
  parent?: SysOrgRow;
  detail?: SysOrgRow;
  readonly?: boolean;
}>();
const emit = defineEmits<{ closed: []; saved: [] }>();

const { detail, parent, readonly } = props;

const required = z
  .string({ error: $t('resource.required') })
  .regex(/\S/, $t('resource.required'));
const schema: VbenFormSchema[] = [
  ...(parent
    ? [
        {
          component: 'Input' as const,
          label: $t('rights.orgParent'),
          fieldName: 'parent',
          defaultValue: parent.sysOrgName,
          disabled: true,
        },
      ]
    : []),
  ...(detail
    ? [
        {
          component: 'Input' as const,
          label: $t('rights.orgCode'),
          fieldName: 'sysOrgCode',
          defaultValue: detail.sysOrgCode,
          disabled: true,
        },
      ]
    : []),
  {
    component: 'RadioGroup',
    componentProps: {
      options: Object.values(OrgType).map((value) => ({
        label: $t(`rights.${value}`),
        value,
        disabled:
          value === OrgType.COMPANY
            ? parent?.sysOrgType === OrgType.DEPARTMENT
            : !parent,
      })),
    },
    fieldName: 'sysOrgType',
    label: $t('rights.orgType'),
    disabled: !!detail,
    defaultValue:
      detail?.sysOrgType ?? (parent ? OrgType.DEPARTMENT : OrgType.COMPANY),
  },
  {
    component: 'Input',
    componentProps: { maxlength: 100 },
    fieldName: 'sysOrgName',
    label: $t('rights.orgName'),
    defaultValue: detail?.sysOrgName,
    rules: required.max(100),
  },
  {
    component: 'InputNumber',
    componentProps: { precision: 0, class: 'w-full' },
    fieldName: 'sortNo',
    label: $t('resource.sort'),
    defaultValue: detail?.sortNo ?? 0,
    rules: z.number().int(),
  },
  {
    component: 'Switch',
    fieldName: 'enabled',
    label: $t('resource.enabled'),
    defaultValue: detail?.enabled ?? true,
    disabled: !!detail,
  },
  {
    component: 'Textarea',
    componentProps: { maxlength: 500, rows: 3 },
    fieldName: 'remark',
    label: $t('resource.remark'),
    defaultValue: detail?.remark ?? undefined,
  },
];
const [Form, form] = useVbenForm({
  layout: 'vertical',
  showDefaultActions: false,
  schema: readonly ? schema.map((s) => ({ ...s, disabled: true })) : schema,
});
const editTitle = detail ? 'rights.editOrg' : 'rights.addOrg';
const [Drawer, drawer] = useVbenDrawer({
  class: 'w-full sm:w-[500px]',
  contentClass: 'p-5',
  title: $t(readonly ? 'rights.detail' : editTitle),
  showConfirmButton: !readonly,
  confirmText: $t('resource.save'),
  onClosed: () => emit('closed'),
  async onConfirm() {
    if (readonly) return;

    const { valid } = await form.validate();
    if (!valid) return;
    drawer.lock();
    try {
      const values = await form.getValues();
      await saveOrg(
        {
          sysOrgId: detail?.sysOrgId,
          sysOrgName: values.sysOrgName,
          sortNo: values.sortNo,
          remark: values.remark ?? null,
          ...(!detail && {
            sysOrgType: values.sysOrgType,
            parentId: parent?.sysOrgId,
            enabled: values.enabled,
          }),
        },
        formValidation(form),
      );
      message.success($t('resource.saved'));
      await drawer.close();
      emit('saved');
    } catch {
      drawer.unlock();
    }
  },
});
onMounted(() => drawer.open());
</script>
<template>
  <Drawer><Form /></Drawer>
</template>
