<script setup lang="ts">
import type { VbenFormSchema } from '#/adapter/form';
import type {
  SysRightsOptions,
  SysRightsRow,
} from '#/api/rights/sys-rights/model';

import { onMounted } from 'vue';

import { useVbenModal } from '@vben/common-ui';

import { message } from 'antdv-next';

import { formValidation, useVbenForm, z } from '#/adapter/form';
import { SysDictCode } from '#/api/basedata/sys-dict/model';
import { saveSysRights } from '#/api/rights/sys-rights';
import { DataScope } from '#/api/rights/sys-rights/model';
import { useSysRights } from '#/hooks/use-sys-rights';
import { $t } from '#/locales';
import { buildTreeNodes } from '#/utils/tree-util';

const props = defineProps<{
  options: SysRightsOptions;
  userId: string;
  detail?: SysRightsRow;
}>();
const emit = defineEmits<{ closed: []; saved: [] }>();
const { options, detail, userId } = props;
const { currentRights } = useSysRights();
const orgs = buildTreeNodes(options.orgs, {
  getId: (row) => row.sysOrgId,
  getTitle: (row) => `${row.sysOrgName} · ${row.sysOrgCode}`,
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
const schema: VbenFormSchema[] = [
  {
    type: 'group',
    title: $t('business.identity'),
    collapsible: false,
    children: [
      {
        component: 'TreeSelect',
        fieldName: 'sysOrgId',
        label: $t('rights.org'),
        defaultValue: detail?.sysOrgId,
        componentProps: {
          treeDefaultExpandAll: true,
          treeData: orgs,
          disabled: !!detail,
          class: 'w-full',
        },
        rules: 'selectRequired',
      },
      {
        component: 'Select',
        fieldName: 'sysRoleId',
        label: $t('rights.role'),
        defaultValue: detail?.sysRoleId,
        componentProps: {
          disabled: !!detail,
          class: 'w-full',
          options: options.roles.map((r) => ({
            label: `${r.sysRoleName} · ${r.sysRoleCode}`,
            value: r.sysRoleId,
            disabled: !r.enabled,
          })),
        },
        rules: 'selectRequired',
      },
    ],
  },
  {
    type: 'group',
    title: $t('business.scope'),
    collapsible: false,
    children: [
      {
        component: 'JoeDictSelect',
        componentProps: { dictCode: SysDictCode.DATA_SCOPE },
        fieldName: 'dataScope',
        label: $t('rights.dataScope'),
        defaultValue: detail?.dataScope ?? DataScope.SELF,
        rules: 'selectRequired',
        dependencies: {
          triggerFields: ['sysOrgId'],
          resolve: ({ values }) => {
            const org = options.orgs.find(
              (o) => o.sysOrgId === values.sysOrgId,
            );
            const choices: string[] = [DataScope.SELF];
            if (org && allowed(org.sysOrgCode))
              choices.push(DataScope.DEPARTMENT);
            if (includeChildren) choices.push(DataScope.SUBTREE);
            if (options.dataScope === DataScope.ALL)
              choices.push(DataScope.ALL);
            return {
              rules: z
                .string()
                .refine(
                  (value) => choices.includes(value),
                  $t('rights.chooseScope'),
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
        label: $t('rights.extra'),
        defaultValue: detail?.extraOrgIds ?? [],
        componentProps: {
          class: 'w-full',
          mode: 'multiple',
          allowClear: true,
          options: options.orgs
            .filter((o) => allowed(o.sysOrgCode))
            .map((o) => ({
              value: o.sysOrgId,
              label: `${o.sysOrgName} · ${o.sysOrgCode}`,
              disabled: !o.enabled,
            })),
        },
      },
    ],
  },
  {
    type: 'group',
    title: $t('business.other'),
    collapsible: false,
    children: [
      {
        component: 'Switch',
        fieldName: 'enabled',
        label: $t('resource.enabled'),
        defaultValue: detail?.enabled ?? true,
        componentProps: { disabled: !!detail },
      },
    ],
  },
];
const [Form, form] = useVbenForm({ schema });
const [Dialog, modal] = useVbenModal({
  title: $t(detail ? 'rights.editIdentity' : 'rights.newIdentity'),
  class: 'w-full sm:w-[470px]',
  confirmText: $t('resource.save'),
  onClosed: () => emit('closed'),
  async onConfirm() {
    const { valid } = await form.validate();
    if (!valid) return;
    modal.lock();
    try {
      const values = await form.getValues();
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
      message.success($t('resource.saved'));
      await modal.close();
      emit('saved');
    } catch {
      modal.unlock();
    }
  },
});
onMounted(() => modal.open());
</script>
<template>
  <Dialog>
    <div class="@container p-2"><Form /></div>
  </Dialog>
</template>
