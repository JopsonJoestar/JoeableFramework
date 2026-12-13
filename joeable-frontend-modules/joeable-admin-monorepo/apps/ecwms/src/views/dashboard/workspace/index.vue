<script lang="ts" setup>
import { computed } from 'vue';

import { Page, VbenAvatar } from '@vben/common-ui';
import { useUserStore } from '@vben/stores';

import { $t } from '#/locales';

const users = useUserStore();
const user = computed(() => users.userInfo);
</script>

<template>
  <Page :title="$t('page.dashboard.workspace')">
    <section v-if="user" class="card-box flex flex-wrap items-center gap-6 p-6">
      <div class="flex min-w-0 flex-1 items-center gap-4">
        <VbenAvatar :src="user.avatar" class="size-14 shrink-0" />
        <div class="min-w-0 break-words">
          <h2 class="text-lg font-semibold">{{ user.realName }}</h2>
          <p class="text-muted-foreground mt-1">{{ user.username }}</p>
        </div>
      </div>
      <dl class="grid w-full grid-cols-2 gap-6 sm:w-auto sm:gap-12">
        <div>
          <dt class="text-muted-foreground text-sm">
            {{ $t('login.sysOrgName') }}
          </dt>
          <dd class="mt-1 font-medium">{{ user.sysOrgName }}</dd>
        </div>
        <div>
          <dt class="text-muted-foreground text-sm">
            {{ $t('login.sysRoleName') }}
          </dt>
          <dd class="mt-1 font-medium">{{ user.sysRoleName }}</dd>
        </div>
      </dl>
    </section>
  </Page>
</template>
