<script setup lang="ts">
import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type {
  SysUserDetail,
  SysUserSummary,
} from '../../../../api/rights/sys-user/model';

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
import { message } from 'antdv-next';

import {
  resetSysUserPassword,
  saveSysUser,
} from '../../../../api/rights/sys-user';

export type SysUserEditorProps =
  | { mode: 'create'; user?: never }
  | { mode: 'detail' | 'edit'; user: SysUserDetail }
  | { mode: 'reset'; user: SysUserSummary };

const props = defineProps<SysUserEditorProps>();
const emit = defineEmits<{
  closed: [];
  saved: [created?: SysUserSummary];
}>();
const { mode, user } = props;
const { canManageAccounts } = useSysRights();
const creating = mode === 'create';
const detail = mode === 'detail' ? user : undefined;
const required = z
  .string({ error: $t('common.message.required') })
  .regex(/\S/, $t('common.message.required'));
const basic: Extract<VbenFormSchema, { type: 'group' }>['children'] = [
  {
    component: 'Input',
    componentProps: { maxlength: 50, autocomplete: 'off', disabled: !creating },
    fieldName: 'sysUserCode',
    label: $t('account.field.account'),
    defaultValue: user?.sysUserCode,
    rules: required.max(50),
  },
];
if (mode !== 'reset') {
  basic.push({
    component: 'Input',
    componentProps: { maxlength: 100 },
    fieldName: 'sysUserName',
    label: $t('account.field.name'),
    defaultValue: user?.sysUserName,
    rules: required.max(100),
  });
}
if (creating || mode === 'reset') {
  basic.push({
    component: 'InputPassword',
    componentProps: { autocomplete: 'new-password' },
    fieldName: 'sysUserPwd',
    label: $t(creating ? 'admin.sysUser.pwd' : 'account.field.newPwd'),
    description: $t('account.field.pwdRule'),
    rules: required.refine(
      (value) =>
        [...value].length >= 8 && new TextEncoder().encode(value).length <= 72,
      $t('account.field.pwdRule'),
    ),
  });
}
const schema: VbenFormSchema[] = [
  {
    type: 'group',
    title: $t('common.field.basic'),
    collapsible: false,
    children: basic,
  },
];
if (mode !== 'reset') {
  schema.push(
    {
      type: 'group',
      title: $t('admin.sysUser.contacts'),
      collapsible: false,
      children: [
        {
          component: 'Input',
          componentProps: { maxlength: 30 },
          fieldName: 'sysUserMobile',
          label: $t('account.field.phone'),
          defaultValue: user?.sysUserMobile ?? undefined,
        },
        {
          component: 'Input',
          componentProps: { maxlength: 254 },
          fieldName: 'sysUserEmail',
          label: $t('account.field.email'),
          defaultValue: user?.sysUserEmail ?? undefined,
          rules: z.email().or(z.literal('')).optional(),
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
          componentProps: { disabled: !creating },
          fieldName: 'enabled',
          label: $t('common.status.enabled'),
          defaultValue: user?.enabled ?? true,
        },
        {
          component: 'Textarea',
          componentProps: { maxlength: 500, rows: 3 },
          fieldName: 'remark',
          formItemClass: 'col-span-full',
          label: $t('common.field.remark'),
          defaultValue: user?.remark ?? undefined,
        },
      ],
    },
  );
}
const [Form, form] = useVbenForm({ schema });
const titles = {
  create: 'admin.sysUser.add',
  detail: 'admin.sysUser.detail',
  edit: 'admin.sysUser.edit',
  reset: 'admin.sysUser.resetPwd',
};
const guard = useEditorGuard(form);
const [Drawer, drawer] = useVbenDrawer({
  class: 'w-full sm:w-[480px]',
  contentClass: '@container p-5',
  title: $t(titles[mode]),
  showConfirmButton: !detail,
  cancelText: detail ? $t('common.action.close') : undefined,
  confirmText: $t(
    mode === 'reset' ? 'admin.sysUser.confirmResetPwd' : 'common.action.save',
  ),
  onClosed: () => emit('closed'),
  closeOnPressEscape: true,
  onBeforeClose: guard.onBeforeClose,
  async onConfirm(): Promise<void> {
    if (detail) return;
    await guard.submit(
      drawer,
      async (values) => {
        let created;
        if (mode === 'reset')
          await resetSysUserPassword(
            user.sysUserId,
            values.sysUserPwd,
            formValidation(form),
          );
        else {
          const sysUserId = await saveSysUser(
            {
              ...(creating
                ? {
                    sysUserCode: values.sysUserCode,
                    sysUserPwd: values.sysUserPwd,
                    enabled: values.enabled,
                  }
                : { sysUserId: user.sysUserId }),
              sysUserName: values.sysUserName,
              sysUserMobile: values.sysUserMobile ?? null,
              sysUserEmail: values.sysUserEmail ?? null,
              remark: values.remark ?? null,
            },
            formValidation(form),
          );
          if (creating)
            created = {
              sysUserId,
              sysUserName: values.sysUserName,
              sysUserCode: values.sysUserCode,
            };
        }
        if (!creating)
          message.success(
            $t(
              mode === 'reset'
                ? 'admin.sysUser.resetDone'
                : 'common.message.saved',
            ),
          );
        return created;
      },
      (created) => emit('saved', created),
    );
  },
});
onMounted(() => drawer.open());
</script>
<template>
  <Drawer>
    <div v-if="detail" class="space-y-5">
      <VbenDescriptions
        bordered
        :column="1"
        :title="$t('common.field.basic')"
        :content-style="{ overflowWrap: 'anywhere' }"
      >
        <VbenDescriptionsItem :label="$t('account.field.name')">
          {{ detail.sysUserName }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('account.field.account')">
          {{ detail.sysUserCode }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('common.field.status')">
          {{
            $t(
              detail.enabled
                ? 'common.status.enabled'
                : 'common.status.disabled',
            )
          }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem
          v-if="canManageAccounts"
          :label="$t('account.field.phone')"
        >
          {{ detail.sysUserMobile }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem
          v-if="canManageAccounts"
          :label="$t('account.field.email')"
        >
          {{ detail.sysUserEmail }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem
          v-if="canManageAccounts"
          :label="$t('common.field.remark')"
        >
          {{ detail.remark }}
        </VbenDescriptionsItem>
      </VbenDescriptions>
      <VbenDescriptions
        bordered
        :column="1"
        :title="$t('admin.sysUser.loginInfo')"
      >
        <VbenDescriptionsItem :label="$t('common.field.createTime')">
          {{ detail.createTime }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem
          v-if="canManageAccounts"
          :label="$t('admin.sysUser.lastLogin')"
        >
          {{ detail.lastLoginTime || $t('admin.sysUser.never') }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem
          v-if="canManageAccounts"
          :label="$t('admin.sysUser.ip')"
        >
          {{ detail.lastLoginIp }}
        </VbenDescriptionsItem>
      </VbenDescriptions>
    </div>
    <template v-else>
      <p v-if="mode === 'reset'" class="mb-4 rounded-md bg-muted p-3 text-sm">
        <template v-if="user?.sysUserName">
          <strong class="break-all">{{ user.sysUserName }}</strong> ·
        </template>
        {{ $t('admin.sysUser.reloginHint') }}
      </p>
      <Form />
    </template>
  </Drawer>
</template>
