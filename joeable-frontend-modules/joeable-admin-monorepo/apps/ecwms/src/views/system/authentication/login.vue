<script lang="ts" setup>
import type { VbenFormSchema } from '#/adapter/form';
import type { LoginResult } from '#/api/system/login/model';

import { computed, onDeactivated, ref, shallowRef, useTemplateRef } from 'vue';

import { AuthenticationLogin, VbenButton } from '@vben/common-ui';

import { formValidation, z } from '#/adapter/form';
import { $t } from '#/locales';
import { useAuthStore } from '#/store';

defineOptions({ name: 'Login' });

const auth = useAuthStore();
const loginForm =
  useTemplateRef<InstanceType<typeof AuthenticationLogin>>('loginForm');
const selection =
  shallowRef<Extract<LoginResult, { status: 'SELECT_RIGHTS' }>>();
const selected = ref('');
const confirmFailed = ref(false);
const retrying = ref(false);

const formSchema = computed((): VbenFormSchema[] => [
  {
    component: 'VbenInput',
    componentProps: {
      autocomplete: 'username',
      placeholder: $t('admin.login.username'),
    },
    fieldName: 'username',
    label: $t('admin.login.username'),
    rules: z
      .string()
      .max(50, $t('admin.login.accountInvalid'))
      .regex(/\S/, $t('admin.login.accountInvalid')),
  },
  {
    component: 'VbenInputPassword',
    componentProps: {
      autocomplete: 'current-password',
      placeholder: $t('admin.login.password'),
    },
    fieldName: 'password',
    label: $t('admin.login.password'),
    rules: z
      .string()
      .refine(
        (value) =>
          /\S/.test(value) && new TextEncoder().encode(value).length <= 72,
        $t('admin.login.passwordInvalid'),
      ),
  },
]);

async function submit(values: Record<string, string>) {
  if (auth.loginLoading || !loginForm.value) return;
  const formApi = loginForm.value.getFormApi();
  confirmFailed.value = false;
  try {
    selection.value = await auth.authLogin(
      {
        sysUserCode: values.username as string,
        sysUserPwd: values.password as string,
      },
      formValidation(formApi, {
        sysUserCode: 'username',
        sysUserPwd: 'password',
      }),
    );
  } catch {
    // 请求拦截器已显示服务端提示，保留账号供用户修正。
    selection.value = undefined;
  }
}

function back() {
  selection.value = undefined;
  selected.value = '';
}

onDeactivated(back);

async function confirmRights() {
  if (!selection.value || !selected.value || auth.loginLoading) return;
  try {
    await auth.authLogin({
      loginTicket: selection.value.loginTicket,
      sysRightsId: selected.value,
    });
  } catch {
    confirmFailed.value = true;
  } finally {
    // 即使响应丢失，服务端也可能已经消费票据。
    back();
  }
}

async function retry() {
  retrying.value = true;
  try {
    await auth.enter();
  } finally {
    retrying.value = false;
  }
}
</script>

<template>
  <div>
    <div v-if="auth.contextFailed" class="space-y-5">
      <h2 class="text-xl font-semibold">{{ $t('admin.login.loadFailed') }}</h2>
      <VbenButton class="w-full" :loading="retrying" @click="retry">
        {{ $t('common.action.retry') }}
      </VbenButton>
      <VbenButton variant="ghost" class="w-full" @click="auth.logout">
        {{ $t('admin.login.back') }}
      </VbenButton>
    </div>
    <form v-else-if="selection" @submit.prevent="confirmRights">
      <fieldset :disabled="auth.loginLoading">
        <legend class="text-2xl font-bold">
          {{ $t('admin.login.select') }}
        </legend>
        <p class="text-muted-foreground mb-6 mt-2 break-words">
          {{
            [
              selection.rightsOptions[0]?.sysUserName,
              selection.rightsOptions[0]?.sysUserCode,
            ]
              .filter(Boolean)
              .join(' · ')
          }}
        </p>
        <div class="max-h-[44vh] space-y-3 overflow-y-auto p-1">
          <label
            v-for="identity in selection.rightsOptions"
            :key="identity.sysRightsId"
            class="hover:border-primary/60 focus-within:ring-primary flex cursor-pointer items-center gap-4 rounded-lg border px-4 py-3 transition-colors focus-within:ring-2"
            :class="
              selected === identity.sysRightsId
                ? 'border-primary bg-primary/5'
                : 'border-border'
            "
          >
            <input
              v-model="selected"
              name="identity"
              class="accent-primary size-4 shrink-0"
              type="radio"
              :value="identity.sysRightsId"
            />
            <span class="min-w-0 break-words">
              <span class="block font-medium">{{ identity.sysOrgName }}</span>
              <span class="text-muted-foreground block text-sm">{{
                identity.sysRoleName
              }}</span>
              <span
                v-if="
                  selection.rightsOptions.some(
                    (item) =>
                      item.sysRightsId !== identity.sysRightsId &&
                      item.sysOrgName === identity.sysOrgName &&
                      item.sysRoleName === identity.sysRoleName,
                  )
                "
                class="text-muted-foreground block text-xs"
              >
                {{
                  [identity.sysOrgCode, identity.sysRoleCode]
                    .filter(Boolean)
                    .join(' · ')
                }}
              </span>
            </span>
          </label>
        </div>
      </fieldset>
      <VbenButton
        type="submit"
        class="mb-2 mt-6 w-full"
        :disabled="!selected"
        :loading="auth.loginLoading"
      >
        {{ $t('admin.login.confirm') }}
      </VbenButton>
      <VbenButton
        type="button"
        variant="ghost"
        class="w-full"
        :disabled="auth.loginLoading"
        @click="back"
      >
        {{ $t('admin.login.back') }}
      </VbenButton>
    </form>
    <template v-else>
      <p v-if="confirmFailed" role="alert" class="text-destructive mb-3">
        {{ $t('admin.login.ticketRetry') }}
      </p>
      <AuthenticationLogin
        ref="loginForm"
        :title="$t('admin.login.title')"
        :sub-title="$t('admin.login.subtitle')"
        :form-schema="formSchema"
        :loading="auth.loginLoading"
        :show-code-login="false"
        :show-forget-password="false"
        :show-qrcode-login="false"
        :show-register="false"
        :show-third-party-login="false"
        @submit="submit"
      />
    </template>
  </div>
</template>
