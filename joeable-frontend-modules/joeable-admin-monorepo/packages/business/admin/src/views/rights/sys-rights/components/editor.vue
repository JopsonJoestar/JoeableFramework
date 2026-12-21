<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type {
  SysRightsOptions,
  SysRightsRow,
} from '../../../../api/rights/sys-rights/model';

import { onMounted } from 'vue';

import { useVbenModal } from '@vben/common-ui';

import { formValidation, useVbenForm, z } from '@joeable/core/adapter/form';
import { useEditorGuard } from '@joeable/core/hooks/use-editor-guard';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import {
  ADMINISTRATOR_ROLE_CODE,
  ROOT_ORG_CODE,
} from '@joeable/core/utils/hierarchy';
import { buildTreeNodes } from '@joeable/core/utils/tree-util';
import { message } from 'antdv-next';

import { SysDictCode } from '../../../../api/basedata/sys-dict/model';
import { saveSysRights } from '../../../../api/rights/sys-rights';
import { DataScope } from '../../../../api/rights/sys-rights/model';

const props = defineProps<{
  options: SysRightsOptions;
  userId: string;
  detail?: SysRightsRow;
}>();
const emit = defineEmits<{ closed: []; saved: [] }>();
const { options, detail, userId } = props;
const { currentRights, isAdmin } = useSysRights();
const orgs = buildTreeNodes(options.orgs, {
  getId: (row) => row.sysOrgId,
  getTitle: (row) =>
    [row.sysOrgName, row.sysOrgCode].filter(Boolean).join(' · '),
});
function setAvailability(items: typeof orgs) {
  for (const item of items) {
    item.disabled = !item.row.enabled;
    setAvailability(item.children);
  }
}
setAvailability(orgs);
const includeChildren =
  options.dataScope === DataScope.SUBTREE ||
  options.dataScope === DataScope.ALL;
const allowed = (code: string) =>
  includeChildren ||
  (options.dataScope === DataScope.DEPARTMENT &&
    code === currentRights.value?.sysOrgCode) ||
  options.extraOrgCodes.includes(code);
function rootOrganization(id?: string) {
  return options.orgs.some(
    (org) => org.sysOrgId === id && org.sysOrgCode === ROOT_ORG_CODE,
  );
}

function availableScopes(orgId?: string) {
  const org = options.orgs.find((o) => o.sysOrgId === orgId);
  const choices: string[] = [DataScope.SELF];
  if (org && allowed(org.sysOrgCode)) choices.push(DataScope.DEPARTMENT);
  if (includeChildren) choices.push(DataScope.SUBTREE);
  if (
    options.dataScope === DataScope.ALL &&
    (isAdmin.value || currentRights.value?.sysOrgCode === ROOT_ORG_CODE)
  )
    choices.push(DataScope.ALL);

  return choices;
}
const schema: VbenFormSchema[] = [
  {
    type: 'group',
    title: $t('admin.sysRights.identity'),
    collapsible: false,
    children: [
      {
        component: 'TreeSelect',
        fieldName: 'sysOrgId',
        label: $t('common.field.organization'),
        defaultValue: detail?.sysOrgId ?? undefined,
        componentProps: {
          treeDefaultExpandAll: true,
          showSearch: { treeNodeFilterProp: 'title' },
          treeData: orgs,
          disabled: !!detail,
          class: 'w-full',
        },
        rules: 'selectRequired',
      },
      {
        component: 'Select',
        fieldName: 'sysRoleId',
        dependencies: {
          triggerFields: ['sysOrgId'],
          resolve: ({ values }) => {
            const root = rootOrganization(values.sysOrgId);
            return {
              componentProps: {
                disabled: !!detail,
                class: 'w-full',
                showSearch: { optionFilterProp: 'label' },
                options: options.roles.map((r) => ({
                  label: [r.sysRoleName, r.sysRoleCode]
                    .filter(Boolean)
                    .join(' · '),
                  value: r.sysRoleId,
                  disabled:
                    !r.enabled ||
                    (!root && r.sysRoleCode === ADMINISTRATOR_ROLE_CODE),
                })),
              },
              rules: z
                .string()
                .min(1)
                .refine(
                  (value) =>
                    root ||
                    !options.roles.some(
                      (r) =>
                        r.sysRoleId === value &&
                        r.sysRoleCode === ADMINISTRATOR_ROLE_CODE,
                    ),
                  $t('admin.sysRights.rootRequired'),
                ),
            };
          },
        },
        label: $t('common.field.role'),
        defaultValue: detail?.sysRoleId ?? undefined,
        rules: 'selectRequired',
      },
    ],
  },
  {
    type: 'group',
    title: $t('admin.sysRights.scope'),
    collapsible: false,
    children: [
      {
        component: 'JoeDictSelect',
        componentProps: { dictCode: SysDictCode.DATA_SCOPE },
        fieldName: 'dataScope',
        label: $t('admin.sysRights.dataScope'),
        defaultValue: detail ? (detail.dataScope ?? undefined) : DataScope.SELF,
        rules: 'selectRequired',
        dependencies: {
          triggerFields: ['sysOrgId'],
          resolve: ({ values }) => {
            const choices = availableScopes(values.sysOrgId);
            return {
              rules: z
                .string()
                .refine(
                  (value) => choices.includes(value),
                  $t('admin.sysRights.chooseScope'),
                ),
              componentProps: {
                class: 'w-full',
                dictCode: SysDictCode.DATA_SCOPE,
                allowedCodes: choices,
              },
            };
          },
        },
      },
      {
        component: 'Select',
        fieldName: 'extraOrgIds',
        formItemClass: 'col-span-full',
        label: $t('admin.sysRights.extra'),
        defaultValue: detail?.extraOrgIds ?? [],
        componentProps: {
          class: 'w-full',
          mode: 'multiple',
          showSearch: { optionFilterProp: 'label' },
          allowClear: true,
          options: options.orgs
            .filter((o) => allowed(o.sysOrgCode))
            .map((o) => ({
              value: o.sysOrgId,
              label: [o.sysOrgName, o.sysOrgCode].filter(Boolean).join(' · '),
              disabled: !o.enabled,
            })),
        },
      },
    ],
  },
  {
    type: 'group',
    title: $t('common.field.other'),
    collapsible: false,
    children: [
      {
        component: 'Switch',
        fieldName: 'enabled',
        label: $t('common.status.enabled'),
        defaultValue: detail?.enabled ?? true,
        componentProps: { disabled: !!detail },
      },
    ],
  },
];
const [Form, form] = useVbenForm({
  schema,
  handleValuesChange(values, fields) {
    if (detail || !fields.includes('sysOrgId')) return;
    const role = options.roles.find((r) => r.sysRoleId === values.sysRoleId);
    if (
      values.sysRoleId &&
      (!role?.enabled ||
        (role.sysRoleCode === ADMINISTRATOR_ROLE_CODE &&
          !rootOrganization(values.sysOrgId)))
    ) {
      void form.setFieldValue('sysRoleId', undefined);
    }
    if (
      values.dataScope &&
      !availableScopes(values.sysOrgId).includes(values.dataScope)
    ) {
      void form.setFieldValue('dataScope', undefined);
    }
  },
});
const guard = useEditorGuard(form);
const [Dialog, modal] = useVbenModal({
  title: $t(detail ? 'admin.sysRights.edit' : 'admin.sysRights.add'),
  class: 'w-full sm:w-[470px]',
  confirmText: $t('common.action.save'),
  onClosed: () => emit('closed'),
  closeOnPressEscape: true,
  onBeforeClose: guard.onBeforeClose,
  async onConfirm(): Promise<void> {
    await guard.submit(
      modal,
      async (values) => {
        await saveSysRights(
          {
            ...(detail
              ? { sysRightsId: detail.sysRightsId }
              : {
                  sysUserId: userId,
                  sysOrgId: values.sysOrgId,
                  sysRoleId: values.sysRoleId,
                  enabled: values.enabled,
                }),
            dataScope: values.dataScope,
            extraOrgIds: values.extraOrgIds ?? [],
          },
          formValidation(form),
        );
        message.success($t('common.message.saved'));
      },
      () => emit('saved'),
    );
  },
});
onMounted(() => modal.open());
</script>
<template>
  <Dialog>
    <div class="@container p-2"><Form /></div>
  </Dialog>
</template>
