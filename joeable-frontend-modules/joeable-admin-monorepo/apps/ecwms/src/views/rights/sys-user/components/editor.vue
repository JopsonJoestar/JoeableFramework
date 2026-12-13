<script setup lang="ts">
import type { VbenFormSchema } from '#/adapter/form';
import type { SysUserRow } from '#/api/rights/sys-user/model';

import { onMounted } from 'vue';

import { useVbenDrawer } from '@vben/common-ui';

import { message } from 'antdv-next';

import { formValidation, useVbenForm, z } from '#/adapter/form';
import { resetPassword, saveUser } from '#/api/rights/sys-user';
import { $t } from '#/locales';
const props = defineProps<{
  mode: 'create' | 'detail' | 'edit' | 'reset';
  user?: SysUserRow;
}>();
const emit = defineEmits<{
  closed: [];
  saved: [created?: Pick<SysUserRow, 'sysUserId' | 'sysUserName'>];
}>();
const { mode, user } = props;
const creating = mode === 'create';
const readonly = mode === 'detail';
const required = z
  .string({ error: $t('resource.required') })
  .regex(/\S/, $t('resource.required'));
const schema: VbenFormSchema[] = [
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
  schema.push({
    component: 'Input',
    componentProps: { maxlength: 100 },
    fieldName: 'sysUserName',
    label: $t('rights.name'),
    defaultValue: user?.sysUserName,
    rules: required.max(100),
  });
}
if (creating || mode === 'reset') {
  schema.push({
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
if (mode !== 'reset') {
  schema.push(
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
      label: $t('resource.remark'),
      defaultValue: user?.remark ?? undefined,
    },
  );
}
const [Form, form] = useVbenForm({
  layout: 'vertical',
  showDefaultActions: false,
  schema: readonly
    ? schema.map((field) => ({ ...field, disabled: true }))
    : schema,
});
const titles = {
  create: 'addUser',
  detail: 'userDetail',
  edit: 'editUser',
  reset: 'resetPwd',
};
const [Drawer, drawer] = useVbenDrawer({
  class: 'w-full sm:w-[480px]',
  contentClass: 'p-5',
  title: $t(`rights.${titles[mode]}`),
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
      let created;
      if (mode === 'reset' && user)
        await resetPassword(
          user.sysUserId,
          values.sysUserPwd,
          formValidation(form),
        );
      else {
        const sysUserId = await saveUser(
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
        if (creating) created = { sysUserId, sysUserName: values.sysUserName };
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
    <Form />
    <p v-if="mode === 'reset'" class="text-sm text-muted-foreground">
      {{ $t('rights.revoke') }}
    </p>
    <p v-if="readonly" class="text-sm text-muted-foreground">
      {{ $t('rights.lastLogin') }} · {{ user?.lastLoginTime || '—' }}
      {{ user?.lastLoginIp }}
    </p>
  </Drawer>
</template>
