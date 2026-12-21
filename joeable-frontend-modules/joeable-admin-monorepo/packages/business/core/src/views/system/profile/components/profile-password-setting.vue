<script setup lang="ts">
import type { ProfileChangePwdParam } from '../../../../api/system/profile/model';

import { ref } from 'vue';

import { LockKeyhole } from '@vben/icons';

import { Button, message } from 'antdv-next';

import { formValidation, useVbenForm, z } from '../../../../adapter/form';
import { changePassword } from '../../../../api/system/profile';
import { $t } from '../../../../locales';
import { useAuthStore } from '../../../../store';

const auth = useAuthStore();
const saving = ref(false);
const required = z
  .string({ error: $t('common.message.required') })
  .regex(/\S/, $t('common.message.required'));
const [Form, form] = useVbenForm({
  wrapperClass: 'grid-cols-1',
  schema: [
    {
      component: 'InputPassword',
      fieldName: 'oldPassword',
      componentProps: { autocomplete: 'current-password' },
      label: $t('account.profile.oldPassword'),
      rules: required,
    },
    {
      component: 'InputPassword',
      fieldName: 'newPassword',
      componentProps: { autocomplete: 'new-password' },
      label: $t('account.field.newPwd'),
      description: $t('account.field.pwdRule'),
      rules: required.refine(
        (value) =>
          [...value].length >= 8 &&
          new TextEncoder().encode(value).length <= 72,
        $t('account.field.pwdRule'),
      ),
    },
    {
      component: 'InputPassword',
      fieldName: 'confirmPassword',
      componentProps: { autocomplete: 'new-password' },
      label: $t('account.profile.confirm'),
      dependencies: {
        triggerFields: ['newPassword'],
        rules: (values) =>
          required.refine(
            (value) => value === values.newPassword,
            $t('account.profile.mismatch'),
          ),
      },
    },
  ],
});

async function save() {
  if (saving.value) return;
  saving.value = true;
  try {
    const { valid } = await form.validate();
    if (!valid) return;
    const { oldPassword, newPassword } =
      await form.getValues<ProfileChangePwdParam>();
    await changePassword({ oldPassword, newPassword }, formValidation(form));
    message.success($t('account.profile.passwordDone'));
    await auth.expire();
  } catch {
    // 验密失败时保留当前登录，允许在原表单修正。
  } finally {
    saving.value = false;
  }
}
</script>

<template>
  <Form />
  <div
    class="mb-5 flex gap-2 rounded-md bg-muted/60 p-3 text-sm text-muted-foreground"
  >
    <LockKeyhole class="mt-0.5 size-4 shrink-0" />
    {{ $t('account.profile.passwordHint') }}
  </div>
  <div class="flex justify-end">
    <Button type="primary" :loading="saving" @click="save">
      <span>{{ $t('account.profile.password') }}</span>
    </Button>
  </div>
</template>
