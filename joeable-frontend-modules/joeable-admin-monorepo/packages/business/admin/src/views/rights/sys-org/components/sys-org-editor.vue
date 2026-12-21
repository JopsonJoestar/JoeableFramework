<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type { SysOrgRow } from '../../../../api/rights/sys-org/model';

import { onMounted } from 'vue';

import {
  useVbenDrawer,
  VbenDescriptions,
  VbenDescriptionsItem,
} from '@vben/common-ui';

import { formValidation, useVbenForm, z } from '@joeable/core/adapter/form';
import { useEditorGuard } from '@joeable/core/hooks/use-editor-guard';
import { $t } from '@joeable/core/locales';
import { useJoeDict } from '@joeable/ui';
import { message } from 'antdv-next';

import { SysDictCode } from '../../../../api/basedata/sys-dict/model';
import { saveSysOrg } from '../../../../api/rights/sys-org';
import { OrgType } from '../../../../api/rights/sys-org/model';

const props = defineProps<{
  parent?: SysOrgRow;
  detail?: SysOrgRow;
  readonly?: boolean;
}>();
const emit = defineEmits<{ closed: []; saved: [] }>();

const { detail, parent, readonly } = props;

const orgTypes = useJoeDict(SysDictCode.SYS_ORG_TYPE);
const required = z
  .string({ error: $t('common.message.required') })
  .regex(/\S/, $t('common.message.required'));
const schema: VbenFormSchema[] = [
  {
    type: 'group',
    title: $t('common.field.basic'),
    collapsible: false,
    children: [
      ...(parent
        ? [
            {
              component: 'Input' as const,
              label: $t('admin.sysOrg.parent'),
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
              label: $t('admin.sysOrg.code'),
              fieldName: 'sysOrgCode',
              defaultValue: detail.sysOrgCode,
              disabled: true,
            },
          ]
        : []),
      {
        component: 'RadioGroup',
        componentProps: () => ({
          options: orgTypes.options.value.map(({ value, label }) => ({
            label,
            value,
            disabled:
              value === OrgType.COMPANY &&
              parent?.sysOrgType === OrgType.DEPARTMENT,
          })),
        }),
        fieldName: 'sysOrgType',
        label: $t('admin.sysOrg.type'),
        disabled: !!detail,
        defaultValue: detail?.sysOrgType ?? OrgType.DEPARTMENT,
      },
      {
        component: 'Input',
        componentProps: { maxlength: 100 },
        fieldName: 'sysOrgName',
        label: $t('admin.sysOrg.name'),
        defaultValue: detail?.sysOrgName,
        rules: required.max(100),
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
const editTitle = detail ? 'admin.sysOrg.edit' : 'admin.sysOrg.add';
const guard = useEditorGuard(form);
const [Drawer, drawer] = useVbenDrawer({
  class: 'w-full sm:w-[500px]',
  contentClass: '@container p-5',
  title: $t(readonly ? 'admin.sysOrg.detail' : editTitle),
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
        await saveSysOrg(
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
      <VbenDescriptionsItem :label="$t('admin.sysOrg.name')">
        {{ detail.sysOrgName }}
      </VbenDescriptionsItem>
      <VbenDescriptionsItem :label="$t('admin.sysOrg.code')">
        <span class="font-mono">{{ detail.sysOrgCode }}</span>
      </VbenDescriptionsItem>
      <VbenDescriptionsItem :label="$t('admin.sysOrg.parent')">
        {{ parent?.sysOrgName }}
      </VbenDescriptionsItem>
      <VbenDescriptionsItem :label="$t('admin.sysOrg.type')">
        {{ orgTypes.getLabel(detail.sysOrgType) }}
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
