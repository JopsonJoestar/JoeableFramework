<script setup lang="ts">
import type { ProfileDetail } from '../../../api/system/profile/model';

import { computed, onMounted, ref } from 'vue';

import {
  Page,
  VbenAvatar,
  VbenDescriptions,
  VbenDescriptionsItem,
} from '@vben/common-ui';
import { useUserStore } from '@vben/stores';

import { Button, message, Modal, Spin, Tabs } from 'antdv-next';

import { getProfileDetail, resetAvatar } from '../../../api/system/profile';
import { $t } from '../../../locales';
import { useAuthStore } from '../../../store';
import AvatarCropper from './components/profile-avatar-cropper.vue';
import BaseSetting from './components/profile-base-setting.vue';
import PasswordSetting from './components/profile-password-setting.vue';

const auth = useAuthStore();
const users = useUserStore();
const user = computed(() => users.userInfo);
const detail = ref<ProfileDetail>();
const loading = ref(false);
const resetting = ref(false);
const editingAvatar = ref(false);
const tab = ref('basic');
const tabs = computed(() => [
  { key: 'basic', label: $t('account.profile.basic') },
  { key: 'password', label: $t('account.profile.password') },
]);

async function load() {
  loading.value = true;
  try {
    const data = await getProfileDetail();
    detail.value = data;
    auth.updateProfile(data.sysUserName, data.avatarFileId);
  } catch {
    detail.value = undefined;
  } finally {
    loading.value = false;
  }
}

function confirmReset() {
  Modal.confirm({
    title: $t('account.profile.reset'),
    content: $t('account.profile.resetHint'),
    async onOk() {
      resetting.value = true;
      try {
        await resetAvatar();
        if (user.value) auth.updateProfile(user.value.realName, null);
        message.success($t('account.profile.resetDone'));
      } catch {
        // 请求层已提示，继续显示原头像。
      } finally {
        resetting.value = false;
      }
    },
  });
}

onMounted(load);
</script>

<template>
  <Page>
    <div
      v-if="user"
      class="mx-auto grid max-w-6xl items-start gap-4 md:grid-cols-[minmax(260px,30%)_1fr]"
    >
      <section class="card-box min-w-0 p-5">
        <div class="flex flex-col items-center text-center">
          <div
            class="rounded-full border bg-muted/30 p-1"
            :aria-label="$t('account.profile.avatar')"
          >
            <VbenAvatar
              :src="user.avatar"
              :alt="user.realName"
              :size="96"
              class="text-2xl"
            />
          </div>
          <h1 class="mt-3 max-w-full break-all text-lg font-semibold">
            {{ user.realName }}
          </h1>
          <p
            class="mt-1 max-w-full break-all font-mono text-sm text-muted-foreground"
          >
            {{ user.username }}
          </p>
          <div class="mt-5 flex flex-wrap justify-center gap-2">
            <Button
              :disabled="!detail || resetting"
              @click="editingAvatar = true"
            >
              <span>{{ $t('account.profile.replace') }}</span>
            </Button>
            <Button
              v-if="auth.avatarFileId"
              :disabled="!detail"
              :loading="resetting"
              type="text"
              @click="confirmReset"
            >
              <span>{{ $t('account.profile.reset') }}</span>
            </Button>
          </div>
          <Button
            v-if="auth.avatarFailed"
            type="link"
            @click="auth.loadAvatar(auth.avatarFileId)"
          >
            <span>{{ $t('account.profile.retry') }}</span>
          </Button>
        </div>
        <div class="mt-5 border-t pt-4">
          <VbenDescriptions :column="1">
            <VbenDescriptionsItem :label="$t('common.field.organization')">
              <span class="break-all">{{ user.sysOrgName }}</span>
            </VbenDescriptionsItem>
            <VbenDescriptionsItem :label="$t('common.field.currentRole')">
              <span class="break-all">{{ user.sysRoleName }}</span>
            </VbenDescriptionsItem>
          </VbenDescriptions>
        </div>
      </section>
      <section class="card-box min-w-0 px-4 pb-6 pt-1 sm:px-6">
        <Tabs v-model:active-key="tab" :items="tabs" />
        <div class="max-w-xl pt-3">
          <div v-show="tab === 'basic'">
            <Spin v-if="loading" class="my-12 w-full" />
            <BaseSetting v-else-if="detail" :detail="detail" />
            <Button v-else @click="load">
              {{ $t('common.message.retryHint') }}
            </Button>
          </div>
          <PasswordSetting v-if="tab === 'password'" />
        </div>
      </section>
    </div>
    <AvatarCropper v-if="editingAvatar" @closed="editingAvatar = false" />
  </Page>
</template>
