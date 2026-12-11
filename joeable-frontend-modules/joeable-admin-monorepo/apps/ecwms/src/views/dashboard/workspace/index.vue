<script lang="ts" setup>
import { VbenAvatar } from '@vben/common-ui';
import { useUserStore } from '@vben/stores';

import { $t } from '#/locales';

const userStore = useUserStore();
</script>

<template>
  <div class="p-5">
    <section class="card-box flex items-center gap-4 p-6">
      <VbenAvatar
        v-if="userStore.userInfo?.avatar"
        :src="userStore.userInfo.avatar"
        class="size-12"
      />
      <div>
        <h1 class="text-lg font-semibold">
          {{ $t('page.dashboard.workspace') }}
        </h1>
        <p
          v-if="userStore.userInfo?.realName"
          class="mt-1 text-sm text-muted-foreground"
        >
          {{ userStore.userInfo.realName }}
        </p>
      </div>
    </section>
  </div>
</template>
