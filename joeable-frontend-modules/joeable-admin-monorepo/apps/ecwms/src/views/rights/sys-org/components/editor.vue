<script setup lang="ts">
import type { VbenFormSchema } from '#/adapter/form';
import type { SysOrgRow } from '#/api/rights/sys-org/model';

import { onMounted } from 'vue';

import {
  useVbenDrawer,
  VbenDescriptions,
  VbenDescriptionsItem,
} from '@vben/common-ui';

import { useJoeDict } from '@joeable/ui';
import { message } from 'antdv-next';

import { formValidation, useVbenForm, z } from '#/adapter/form';
import { SysDictCode } from '#/api/basedata/sys-dict/model';
import { saveSysOrg } from '#/api/rights/sys-org';
import { OrgType } from '#/api/rights/sys-org/model';
import { $t } from '#/locales';

const props = defineProps<{
  parent?: SysOrgRow;
  detail?: SysOrgRow;
  readonly?: boolean;
}>();
const emit = defineEmits<{ closed: []; saved: [] }>();

const { detail, parent, readonly } = props;

const orgTypes = useJoeDict(SysDictCode.SYS_ORG_TYPE);
const required = z
  .string({ error: $t('resource.required') })
  .regex(/\S/, $t('resource.required'));
const schema: VbenFormSchema[] = [
  {
    type: 'group',
    title: $t('business.basic'),
    collapsible: false,
    children: [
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
        componentProps: () => ({
          options: orgTypes.options.value.map(({ value, label }) => ({
            label,
            value,
            disabled:
              value === OrgType.COMPANY
                ? parent?.sysOrgType === OrgType.DEPARTMENT
                : !parent,
          })),
        }),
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
const editTitle = detail ? 'rights.editOrg' : 'rights.addOrg';
const [Drawer, drawer] = useVbenDrawer({
  class: 'w-full sm:w-[500px]',
  contentClass: '@container p-5',
  title: $t(readonly ? 'business.orgDetail' : editTitle),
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
      <VbenDescriptionsItem :label="$t('rights.orgName')">
        {{ detail.sysOrgName }}
      </VbenDescriptionsItem>
      <VbenDescriptionsItem :label="$t('rights.orgCode')">
        <span class="font-mono">{{ detail.sysOrgCode }}</span>
      </VbenDescriptionsItem>
      <VbenDescriptionsItem :label="$t('rights.orgParent')">
        {{ parent?.sysOrgName || '—' }}
      </VbenDescriptionsItem>
      <VbenDescriptionsItem :label="$t('rights.orgType')">
        {{ orgTypes.getLabel(detail.sysOrgType) }}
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
