<script setup lang="ts">
import type { VbenFormSchema } from '#/adapter/form';
import type { SysRoleRow } from '#/api/rights/sys-role/model';

import { onMounted } from 'vue';

import {
  useVbenDrawer,
  VbenDescriptions,
  VbenDescriptionsItem,
} from '@vben/common-ui';

import { message } from 'antdv-next';

import { formValidation, useVbenForm, z } from '#/adapter/form';
import { saveSysRole } from '#/api/rights/sys-role';
import { useSysRights } from '#/hooks/use-sys-rights';
import { $t } from '#/locales';
import { buildTreeNodes } from '#/utils/tree-util';

const props = defineProps<{
  parent?: SysRoleRow;
  detail?: SysRoleRow;
  readonly?: boolean;
  rows: SysRoleRow[];
}>();
const emit = defineEmits<{ closed: []; saved: [] }>();
const { detail, parent, readonly } = props;
const { isAdmin } = useSysRights();
const parents = buildTreeNodes(props.rows, {
  getId: (row) => row.sysRoleId,
  getTitle: (row) => `${row.sysRoleName} · ${row.sysRoleCode}`,
  excludeId: detail?.sysRoleId,
});
const required = z
  .string({ error: $t('resource.required') })
  .regex(/\S/, $t('resource.required'));
const schema: VbenFormSchema[] = [
  {
    type: 'group',
    title: $t('business.basic'),
    collapsible: false,
    children: [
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
    ],
  },
  {
    type: 'group',
    title: $t('business.hierarchy'),
    collapsible: false,
    children: [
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
        disabled: !isAdmin.value,
        rules: 'selectRequired',
      },
    ],
  },
  {
    type: 'group',
    title: $t('business.other'),
    collapsible: false,
    children: [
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
        formItemClass: 'col-span-full',
        label: $t('resource.remark'),
        defaultValue: detail?.remark ?? undefined,
      },
    ],
  },
];
const [Form, form] = useVbenForm({ schema });
const editTitle = detail ? 'rights.editRole' : 'rights.addRole';
const [Drawer, drawer] = useVbenDrawer({
  class: 'w-full sm:w-[500px]',
  contentClass: '@container p-5',
  title: $t(readonly ? 'business.roleDetail' : editTitle),
  showConfirmButton: !readonly,
  cancelText: readonly ? $t('rights.close') : undefined,
  confirmText: $t('resource.save'),
  onClosed: () => emit('closed'),
  async onConfirm() {
    if (readonly) return;

    const { valid } = await form.validate();
    if (!valid) return;
    drawer.lock();
    try {
      const values = await form.getValues();
      await saveSysRole(
        {
          sysRoleId: detail?.sysRoleId,
          sysRoleName: values.sysRoleName,
          sortNo: values.sortNo,
          remark: values.remark ?? null,
          parentId: isAdmin.value ? values.parentId : parent?.sysRoleId,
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
  <Drawer>
    <VbenDescriptions
      v-if="readonly && detail"
      bordered
      :column="1"
      size="middle"
      :content-style="{ overflowWrap: 'anywhere' }"
    >
      <VbenDescriptionsItem :label="$t('rights.roleName')">
        {{ detail.sysRoleName }}
      </VbenDescriptionsItem>
      <VbenDescriptionsItem :label="$t('rights.roleCode')">
        <span class="font-mono">{{ detail.sysRoleCode }}</span>
      </VbenDescriptionsItem>
      <VbenDescriptionsItem :label="$t('rights.roleParent')">
        {{ parent?.sysRoleName || '—' }}
      </VbenDescriptionsItem>

      <VbenDescriptionsItem :label="$t('resource.sort')">
        {{ detail.sortNo }}
      </VbenDescriptionsItem>
      <VbenDescriptionsItem :label="$t('resource.status')">
        {{ $t(detail.enabled ? 'resource.enabled' : 'resource.disabled') }}
      </VbenDescriptionsItem>
      <VbenDescriptionsItem :label="$t('resource.remark')">
        {{ detail.remark || '—' }}
      </VbenDescriptionsItem>
    </VbenDescriptions>
    <Form v-else />
  </Drawer>
</template>
