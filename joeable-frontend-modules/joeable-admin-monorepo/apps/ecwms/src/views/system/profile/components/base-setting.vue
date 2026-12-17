<script setup lang="ts">
import type {
  ProfileDetail,
  ProfileUpdateParam,
} from '#/api/system/profile/model';

import { ref } from 'vue';

import { Button, message } from 'antdv-next';

import { formValidation, useVbenForm, z } from '#/adapter/form';
import { updateProfile } from '#/api/system/profile';
import { $t } from '#/locales';
import { useAuthStore } from '#/store';

const { detail } = defineProps<{ detail: ProfileDetail }>();
const auth = useAuthStore();
const saving = ref(false);
const [Form, form] = useVbenForm({
  wrapperClass: 'grid-cols-1',
  schema: [
    {
      component: 'Input',
      fieldName: 'sysUserCode',
      label: $t('admin.sysUser.account'),
      componentProps: { disabled: true },
      defaultValue: detail.sysUserCode,
    },
    {
      component: 'Input',
      fieldName: 'sysUserName',
      label: $t('admin.sysUser.name'),
      componentProps: { maxlength: 100, autocomplete: 'name' },
      defaultValue: detail.sysUserName,
      rules: z
        .string({ error: $t('common.message.required') })
        .regex(/\S/, $t('common.message.required'))
        .max(100),
    },
    {
      component: 'Input',
      fieldName: 'sysUserMobile',
      label: $t('admin.sysUser.phone'),
      componentProps: { maxlength: 30, autocomplete: 'tel' },
      defaultValue: detail.sysUserMobile ?? undefined,
    },
    {
      component: 'Input',
      fieldName: 'sysUserEmail',
      label: $t('admin.sysUser.email'),
      componentProps: { maxlength: 254, autocomplete: 'email' },
      defaultValue: detail.sysUserEmail ?? undefined,
      rules: z
        .email($t('admin.profile.emailInvalid'))
        .or(z.literal(''))
        .optional(),
    },
  ],
});

async function save() {
  if (saving.value) return;
  saving.value = true;
  try {
    const { valid } = await form.validate();
    if (!valid) return;
    const values = await form.getValues<ProfileUpdateParam>();
    const param = {
      sysUserEmail: values.sysUserEmail || null,
      sysUserMobile: values.sysUserMobile || null,
      sysUserName: values.sysUserName,
    };
    await updateProfile(param, formValidation(form));
    auth.updateProfile(param.sysUserName, auth.avatarFileId);
    message.success($t('common.message.saved'));
  } catch {
    // 保留输入，字段错误由 formValidation 回填。
  } finally {
    saving.value = false;
  }
}
</script>

<template>
  <Form />
  <div class="flex justify-end">
    <Button type="primary" :loading="saving" @click="save">
      <span>{{ $t('admin.profile.save') }}</span>
    </Button>
  </div>
</template>
