<script setup lang="ts">
import type { VbenFormSchema } from '#/adapter/form';
import type { SysUserRow } from '#/api/rights/sys-user/model';

import { onMounted } from 'vue';

import {
  useVbenDrawer,
  VbenDescriptions,
  VbenDescriptionsItem,
} from '@vben/common-ui';

import { message } from 'antdv-next';

import { formValidation, useVbenForm, z } from '#/adapter/form';
import { resetSysUserPassword, saveSysUser } from '#/api/rights/sys-user';
import { $t } from '#/locales';
const props = defineProps<{
  mode: 'create' | 'detail' | 'edit' | 'reset';
  user?: SysUserRow;
}>();
const emit = defineEmits<{
  closed: [];
  saved: [
    created?: Pick<SysUserRow, 'sysUserCode' | 'sysUserId' | 'sysUserName'>,
  ];
}>();
const { mode, user } = props;
const creating = mode === 'create';
const readonly = mode === 'detail';
const required = z
  .string({ error: $t('resource.required') })
  .regex(/\S/, $t('resource.required'));
const basic: Extract<VbenFormSchema, { type: 'group' }>['children'] = [
  {
    component: 'Input',
    componentProps: { maxlength: 50, autocomplete: 'off', disabled: !creating },
    fieldName: 'sysUserCode',
    label: $t('rights.account'),
    defaultValue: user?.sysUserCode,
    rules: required.max(50),
  },
];
if (mode !== 'reset') {
  basic.push({
    component: 'Input',
    componentProps: { maxlength: 100 },
    fieldName: 'sysUserName',
    label: $t('rights.name'),
    defaultValue: user?.sysUserName,
    rules: required.max(100),
  });
}
if (creating || mode === 'reset') {
  basic.push({
    component: 'InputPassword',
    componentProps: { autocomplete: 'new-password' },
    fieldName: 'sysUserPwd',
    label: $t(creating ? 'rights.pwd' : 'rights.newPwd'),
    description: $t('rights.pwdRule'),
    rules: required.refine(
      (value) =>
        [...value].length >= 8 && new TextEncoder().encode(value).length <= 72,
      $t('rights.pwdRule'),
    ),
  });
}
const schema: VbenFormSchema[] = [
  {
    type: 'group',
    title: $t('business.basic'),
    collapsible: false,
    children: basic,
  },
];
if (mode !== 'reset') {
  schema.push(
    {
      type: 'group',
      title: $t('business.contacts'),
      collapsible: false,
      children: [
        {
          component: 'Input',
          componentProps: { maxlength: 30 },
          fieldName: 'sysUserMobile',
          label: $t('rights.phone'),
          defaultValue: user?.sysUserMobile ?? undefined,
        },
        {
          component: 'Input',
          componentProps: { maxlength: 254 },
          fieldName: 'sysUserEmail',
          label: $t('rights.email'),
          defaultValue: user?.sysUserEmail ?? undefined,
          rules: z.email().or(z.literal('')).optional(),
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
          componentProps: { disabled: !creating },
          fieldName: 'enabled',
          label: $t('resource.enabled'),
          defaultValue: user?.enabled ?? true,
        },
        {
          component: 'Textarea',
          componentProps: { maxlength: 500, rows: 3 },
          fieldName: 'remark',
          formItemClass: 'col-span-full',
          label: $t('resource.remark'),
          defaultValue: user?.remark ?? undefined,
        },
      ],
    },
  );
}
const [Form, form] = useVbenForm({ schema });
const titles = {
  create: 'addUser',
  detail: 'userDetail',
  edit: 'editUser',
  reset: 'resetPwd',
};
const [Drawer, drawer] = useVbenDrawer({
  class: 'w-full sm:w-[480px]',
  contentClass: '@container p-5',
  title: $t(`rights.${titles[mode]}`),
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
      let created;
      if (mode === 'reset' && user)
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
              : { sysUserId: user?.sysUserId }),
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
      message.success($t('resource.saved'));
      await drawer.close();
      emit('saved', created);
    } catch {
      drawer.unlock();
    }
  },
});
onMounted(() => drawer.open());
</script>
<template>
  <Drawer>
    <div v-if="readonly && user" class="space-y-5">
      <VbenDescriptions
        bordered
        :column="1"
        :title="$t('business.basic')"
        :content-style="{ overflowWrap: 'anywhere' }"
      >
        <VbenDescriptionsItem :label="$t('rights.name')">
          {{ user.sysUserName }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('rights.account')">
          {{ user.sysUserCode }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('resource.status')">
          {{ $t(user.enabled ? 'resource.enabled' : 'resource.disabled') }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('rights.phone')">
          {{ user.sysUserMobile || '—' }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('rights.email')">
          {{ user.sysUserEmail || '—' }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('resource.remark')">
          {{ user.remark || '—' }}
        </VbenDescriptionsItem>
      </VbenDescriptions>
      <VbenDescriptions bordered :column="1" :title="$t('business.loginInfo')">
        <VbenDescriptionsItem :label="$t('rights.createTime')">
          {{ user.createTime || '—' }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('rights.lastLogin')">
          {{ user.lastLoginTime || $t('business.never') }}
        </VbenDescriptionsItem>
        <VbenDescriptionsItem :label="$t('business.ip')">
          {{ user.lastLoginIp || '—' }}
        </VbenDescriptionsItem>
      </VbenDescriptions>
    </div>
    <template v-else>
      <p v-if="mode === 'reset'" class="mb-4 rounded-md bg-muted p-3 text-sm">
        <strong class="break-all">{{ user?.sysUserName }}</strong> ·
        {{ $t('rights.revoke') }}
      </p>
      <Form />
    </template>
  </Drawer>
</template>
