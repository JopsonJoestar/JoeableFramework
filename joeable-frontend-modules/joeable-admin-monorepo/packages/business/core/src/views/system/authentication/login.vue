<script lang="ts" setup>
import type { VbenFormSchema } from '../../../adapter/form';
import type { LoginResult } from '../../../api/system/login/model';

import { computed, onDeactivated, ref, shallowRef, useTemplateRef } from 'vue';

import { AuthenticationLogin, VbenButton } from '@vben/common-ui';

import { formValidation, z } from '../../../adapter/form';
import { useApplication } from '../../../index';
import { $t } from '../../../locales';
import { useAuthStore } from '../../../store';

defineOptions({ name: 'Login' });

const { login } = useApplication();
const auth = useAuthStore();
const loginForm =
  useTemplateRef<InstanceType<typeof AuthenticationLogin>>('loginForm');
const selection =
  shallowRef<Extract<LoginResult, { status: 'SELECT_RIGHTS' }>>();
const selected = ref('');
const confirmFailed = ref(false);
const retrying = ref(false);

const passwordEncoder = new TextEncoder();

const formSchema = computed((): VbenFormSchema[] => [
  {
    component: 'VbenInput',
    componentProps: {
      'aria-label': $t('account.login.username'),
      autocomplete: 'username',
      class:
        'placeholder:text-muted-foreground h-[46px] rounded-lg px-4 text-base',
      placeholder: $t('account.login.username'),
    },
    fieldName: 'username',
    formFieldProps: { validateOn: ['change'] },
    formItemClass: 'mb-3',
    label: $t('account.login.username'),
    rules: z
      .string($t('account.login.accountRequired'))
      .regex(/\S/, $t('account.login.accountRequired'))
      .max(50, $t('account.login.accountInvalid')),
  },
  {
    component: 'VbenInputPassword',
    componentProps: {
      'aria-label': $t('account.login.password'),
      autocomplete: 'current-password',
      class:
        'placeholder:text-muted-foreground h-[46px] rounded-lg ps-4 pe-12 text-base',
      placeholder: $t('account.login.password'),
    },
    fieldName: 'password',
    formFieldProps: { validateOn: ['change'] },
    formItemClass: 'mb-3',
    label: $t('account.login.password'),
    rules: z
      .string($t('account.login.passwordRequired'))
      .regex(/\S/, $t('account.login.passwordRequired'))
      .refine(
        (value) => passwordEncoder.encode(value).length <= 72,
        $t('account.login.passwordInvalid'),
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
  <div class="joeable-login">
    <div v-if="auth.contextFailed" class="space-y-3">
      <h2 role="alert" class="mb-8 text-2xl font-semibold">
        {{ $t('account.login.loadFailed') }}
      </h2>
      <VbenButton
        class="login-action w-full"
        :loading="retrying"
        @click="retry"
      >
        {{ $t('common.action.retry') }}
      </VbenButton>
      <VbenButton
        variant="ghost"
        class="w-full"
        :disabled="retrying"
        @click="auth.logout"
      >
        {{ $t('account.login.back') }}
      </VbenButton>
    </div>
    <form v-else-if="selection" @submit.prevent="confirmRights">
      <fieldset class="min-w-0" :disabled="auth.loginLoading">
        <legend class="text-2xl font-semibold leading-tight">
          {{ $t('account.login.select') }}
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
        <div class="-mx-1 max-h-[44vh] space-y-3 overflow-y-auto p-1">
          <label
            v-for="identity in selection.rightsOptions"
            :key="identity.sysRightsId"
            class="hover:border-primary/60 focus-within:ring-primary/40 flex cursor-pointer items-center gap-4 rounded-xl border px-4 py-3 transition-colors focus-within:ring-2"
            :class="
              selected === identity.sysRightsId
                ? 'border-primary bg-primary/5 text-primary'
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
            <span class="min-w-0 space-y-1 break-words">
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
        class="login-action mb-2 mt-6 w-full"
        :disabled="!selected"
        :loading="auth.loginLoading"
      >
        {{ $t('account.login.confirm') }}
      </VbenButton>
      <VbenButton
        type="button"
        variant="ghost"
        class="w-full"
        :disabled="auth.loginLoading"
        @click="back"
      >
        {{ $t('account.login.back') }}
      </VbenButton>
    </form>
    <template v-else>
      <p v-if="confirmFailed" role="alert" class="text-destructive mb-3">
        {{ $t('account.login.ticketRetry') }}
      </p>
      <AuthenticationLogin
        ref="loginForm"
        :form-schema="formSchema"
        :loading="auth.loginLoading"
        :show-code-login="false"
        :show-forget-password="false"
        :show-qrcode-login="false"
        :show-register="false"
        :show-third-party-login="false"
        @submit="submit"
      >
        <template #title>
          <header class="mb-8">
            <h1 class="text-3xl font-bold leading-tight tracking-tight">
              {{ $t(login.formTitle) }}
            </h1>
            <p class="text-muted-foreground mt-3 text-sm leading-6">
              {{ $t('account.login.subtitle') }}
            </p>
          </header>
        </template>
      </AuthenticationLogin>
    </template>
  </div>
</template>

<style scoped>
.joeable-login.side-content {
  max-width: 26rem;
  padding-block: 1.5rem;
  margin-top: 0;
}

.joeable-login .login-action,
.joeable-login :deep(button[aria-label='login']) {
  height: 46px;
  font-size: 1rem;
  font-weight: 600;
  border-radius: 0.5rem;
  box-shadow: 0 5px 14px hsl(var(--primary) / 18%);
}
</style>
