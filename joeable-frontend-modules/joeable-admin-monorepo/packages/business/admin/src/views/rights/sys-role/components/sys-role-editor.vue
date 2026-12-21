<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type { SysRoleRow } from '../../../../api/rights/sys-role/model';

import { onMounted } from 'vue';

import {
  useVbenDrawer,
  VbenDescriptions,
  VbenDescriptionsItem,
} from '@vben/common-ui';

import { formValidation, useVbenForm, z } from '@joeable/core/adapter/form';
import { useEditorGuard } from '@joeable/core/hooks/use-editor-guard';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { buildTreeNodes } from '@joeable/core/utils/tree-util';
import { message } from 'antdv-next';

import { saveSysRole } from '../../../../api/rights/sys-role';

const props = defineProps<{
  parent?: SysRoleRow;
  detail?: SysRoleRow;
  readonly?: boolean;
  rows: SysRoleRow[];
}>();
const emit = defineEmits<{ closed: []; saved: [] }>();
const { detail, parent, readonly } = props;
const { isAdmin } = useSysRights();
const canSelectParent = !detail && isAdmin.value;
const roleLabel = (row: SysRoleRow) =>
  [row.sysRoleName, row.sysRoleCode].filter(Boolean).join(' · ');
const required = z
  .string({ error: $t('common.message.required') })
  .regex(/\S/, $t('common.message.required'));
const schema: VbenFormSchema[] = [
  {
    type: 'group',
    title: $t('common.field.basic'),
    collapsible: false,
    children: [
      ...(detail
        ? [
            {
              component: 'Input' as const,
              fieldName: 'sysRoleCode',
              label: $t('admin.sysRole.code'),
              defaultValue: detail.sysRoleCode,
              disabled: true,
            },
          ]
        : []),
      {
        component: 'Input',
        componentProps: { maxlength: 100 },
        fieldName: 'sysRoleName',
        label: $t('admin.sysRole.name'),
        defaultValue: detail?.sysRoleName,
        rules: required.max(100),
      },
    ],
  },
  {
    type: 'group',
    title: $t('common.field.hierarchy'),
    collapsible: false,
    children: [
      canSelectParent
        ? {
            component: 'TreeSelect',
            componentProps: {
              treeDefaultExpandAll: true,
              treeData: buildTreeNodes(props.rows, {
                getId: (row) => row.sysRoleId,
                getTitle: roleLabel,
              }),
              class: 'w-full',
            },
            label: $t('admin.sysRole.parent'),
            fieldName: 'parentId',
            defaultValue: parent?.sysRoleId,
            rules: 'selectRequired',
          }
        : {
            component: 'Input',
            label: $t('admin.sysRole.parent'),
            fieldName: 'parent',
            defaultValue: parent && roleLabel(parent),
            disabled: true,
          },
    ],
  },
  {
    type: 'group',
    title: $t('common.field.other'),
    collapsible: false,
    children: [
      {
        component: 'InputNumber',
        componentProps: { precision: 0, class: 'w-full' },
        fieldName: 'sortNo',
        label: $t('common.field.sort'),
        defaultValue: detail?.sortNo ?? 0,
        rules: z.number().int(),
      },
      {
        component: 'Switch',
        fieldName: 'enabled',
        label: $t('common.status.enabled'),
        defaultValue: detail?.enabled ?? true,
        disabled: !!detail,
      },
      {
        component: 'Textarea',
        componentProps: { maxlength: 500, rows: 3 },
        fieldName: 'remark',
        formItemClass: 'col-span-full',
        label: $t('common.field.remark'),
        defaultValue: detail?.remark ?? undefined,
      },
    ],
  },
];
const [Form, form] = useVbenForm({ schema });
const editTitle = detail ? 'admin.sysRole.edit' : 'admin.sysRole.add';
const guard = useEditorGuard(form);
const [Drawer, drawer] = useVbenDrawer({
  class: 'w-full sm:w-[500px]',
  contentClass: '@container p-5',
  title: $t(readonly ? 'admin.sysRole.detail' : editTitle),
  showConfirmButton: !readonly,
  cancelText: readonly ? $t('common.action.close') : undefined,
  confirmText: $t('common.action.save'),
  onClosed: () => emit('closed'),
  closeOnPressEscape: true,
  onBeforeClose: guard.onBeforeClose,
  async onConfirm(): Promise<void> {
    if (readonly) return;
    await guard.submit(
      drawer,
      async (values) => {
        await saveSysRole(
          {
            sysRoleName: values.sysRoleName,
            sortNo: values.sortNo,
            remark: values.remark ?? null,
            ...(detail
              ? { sysRoleId: detail.sysRoleId }
              : {
                  parentId: canSelectParent
                    ? values.parentId
                    : parent?.sysRoleId,
                  enabled: values.enabled,
                }),
          },
          formValidation(form),
        );
        message.success($t('common.message.saved'));
      },
      () => emit('saved'),
    );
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
      <VbenDescriptionsItem :label="$t('admin.sysRole.name')">
        {{ detail.sysRoleName }}
      </VbenDescriptionsItem>
      <VbenDescriptionsItem :label="$t('admin.sysRole.code')">
        <span class="font-mono">{{ detail.sysRoleCode }}</span>
      </VbenDescriptionsItem>
      <VbenDescriptionsItem :label="$t('admin.sysRole.parent')">
        {{ parent?.sysRoleName }}
      </VbenDescriptionsItem>

      <VbenDescriptionsItem :label="$t('common.field.sort')">
        {{ detail.sortNo }}
      </VbenDescriptionsItem>
      <VbenDescriptionsItem :label="$t('common.field.status')">
        {{
          $t(
            detail.enabled ? 'common.status.enabled' : 'common.status.disabled',
          )
        }}
      </VbenDescriptionsItem>
      <VbenDescriptionsItem :label="$t('common.field.remark')">
        {{ detail.remark }}
      </VbenDescriptionsItem>
    </VbenDescriptions>
    <Form v-else />
  </Drawer>
</template>
