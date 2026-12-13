<script setup lang="ts">
import type { VbenFormSchema } from '#/adapter/form';
import type { SysRoleRow } from '#/api/rights/sys-role/model';

import { onMounted } from 'vue';

import { useVbenDrawer } from '@vben/common-ui';

import { message } from 'antdv-next';

import { formValidation, useVbenForm, z } from '#/adapter/form';
import { useRightsAccess } from '#/adapter/rights';
import { saveRole } from '#/api/rights/sys-role';
import { $t } from '#/locales';

import { buildTree } from '../../tree';
const props = defineProps<{
  parent?: SysRoleRow;
  detail?: SysRoleRow;
  readonly?: boolean;
  rows: SysRoleRow[];
}>();
const emit = defineEmits<{ closed: []; saved: [] }>();
const { detail, parent, readonly } = props;
const { admin } = useRightsAccess();
const parents = buildTree(
  props.rows,
  (r) => r.sysRoleId,
  (r) => `${r.sysRoleName} · ${r.sysRoleCode}`,
  undefined,
  detail?.sysRoleId,
);
const required = z
  .string({ error: $t('resource.required') })
  .regex(/\S/, $t('resource.required'));
const schema: VbenFormSchema[] = [
  {
    component: 'TreeSelect',
    componentProps: {
      treeDefaultExpandAll: true,
      treeData: parents,
      class: 'w-full',
    },
    label: $t('rights.roleParent'),
    fieldName: 'parentId',
    defaultValue: parent?.sysRoleId,
    disabled: !admin.value,
    rules: 'selectRequired',
  },
  {
    component: 'Input',
    componentProps: { maxlength: 50 },
    fieldName: 'sysRoleCode',
    label: $t('rights.roleCode'),
    defaultValue: detail?.sysRoleCode,
    disabled: !!detail,
    rules: required.max(50).regex(/^(?!ROLE_)/, $t('rights.roleError')),
  },
  {
    component: 'Input',
    componentProps: { maxlength: 100 },
    fieldName: 'sysRoleName',
    label: $t('rights.roleName'),
    defaultValue: detail?.sysRoleName,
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
const editTitle = detail ? 'rights.editRole' : 'rights.addRole';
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
      await saveRole(
        {
          sysRoleId: detail?.sysRoleId,
          sysRoleName: values.sysRoleName,
          sortNo: values.sortNo,
          remark: values.remark ?? null,
          parentId: admin.value ? values.parentId : parent?.sysRoleId,
          ...(!detail && {
            sysRoleCode: values.sysRoleCode,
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
