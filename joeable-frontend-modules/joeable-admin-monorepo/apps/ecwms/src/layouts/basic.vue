<script lang="ts" setup>
import { computed, watch } from 'vue';

import { useWatermark } from '@vben/hooks';
import { BasicLayout, LockScreen, UserDropdown } from '@vben/layouts';
import { preferences, usePreferences } from '@vben/preferences';
import { useUserStore } from '@vben/stores';

import { useAuthStore } from '#/store';

const userStore = useUserStore();
const authStore = useAuthStore();
const { destroyWatermark, updateWatermark } = useWatermark();
const { isDark } = usePreferences();
const user = computed(() => userStore.userInfo);
const avatar = computed(
  () => user.value?.avatar || preferences.app.defaultAvatar,
);

watch(
  () => ({
    enable: preferences.app.watermark,
    content: preferences.app.watermarkContent,
    isDark: isDark.value,
  }),
  async ({ enable, content, isDark: isDarkValue }) => {
    if (enable) {
      const watermarkColor = isDarkValue
        ? 'rgba(255, 255, 255, 0.12)'
        : 'rgba(0, 0, 0, 0.12)';

      await updateWatermark({
        advancedStyle: {
          colorStops: [
            {
              color: watermarkColor,
              offset: 0,
            },
            {
              color: watermarkColor,
              offset: 1,
            },
          ],
          type: 'linear',
        },
        content:
          content ||
          `${userStore.userInfo?.username} - ${userStore.userInfo?.realName}`,
      });
    } else {
      destroyWatermark();
    }
  },
  {
    immediate: true,
  },
);
</script>

<template>
  <BasicLayout
    v-if="user"
    :key="authStore.permissionRevision"
    :avatar
    :text="user.realName"
    @clear-preferences-and-logout="authStore.logout"
    @logout="authStore.logout"
  >
    <template #user-dropdown>
      <UserDropdown
        :avatar
        :menus="[]"
        :text="user.realName"
        :description="[user.username, user.sysOrgName].join(' · ')"
        :tag-text="user.sysRoleName"
        @clear-preferences-and-logout="authStore.logout"
        @logout="authStore.logout"
      />
    </template>
    <template #lock-screen>
      <LockScreen :avatar @to-login="authStore.logout" />
    </template>
  </BasicLayout>
</template>
