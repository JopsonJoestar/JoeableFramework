<script lang="ts" setup>
import { computed } from 'vue';
import { RouterLink, useRouter } from 'vue-router';

import { Page } from '@vben/common-ui';
import {
  BookOpenText,
  ChevronRight,
  LayoutGrid,
  LockKeyhole,
  PanelLeft,
  UserRoundPen,
} from '@vben/icons';
import { $te } from '@vben/locales';
import { useAccessStore, useUserStore } from '@vben/stores';

import { $t } from '#/locales';
import { coreRouteNames } from '#/router/routes';

import { workspaceGroups } from './shortcuts';

const users = useUserStore();
const user = computed(() => users.userInfo);
const access = useAccessStore();
const router = useRouter();
const groups = computed(() =>
  workspaceGroups(access.accessMenus, (path) => {
    const route = router.resolve(path);
    return (
      !!route.name &&
      route.name !== 'Workspace' &&
      !coreRouteNames.includes(route.name) &&
      !route.matched.at(-1)?.redirect &&
      !route.meta.hideInMenu
    );
  }),
);
const shortcuts = new Map([
  ['/ops/sys-dict', { icon: BookOpenText, description: 'business.openDicts' }],
  ['/ops/sys-res', { icon: PanelLeft, description: 'business.openResources' }],
  ['/rights/sys-org', { icon: LayoutGrid, description: 'business.openOrgs' }],
  [
    '/rights/sys-role',
    { icon: LockKeyhole, description: 'business.openRoles' },
  ],
  [
    '/rights/sys-user',
    { icon: UserRoundPen, description: 'business.openUsers' },
  ],
]);
function menuTitle(name: string) {
  return $te(name) ? $t(name) : name;
}
</script>

<template>
  <Page>
    <div class="mx-auto max-w-[1600px] space-y-6">
      <section
        v-if="user"
        class="card-box flex flex-wrap items-center justify-between gap-5 p-5 md:px-7 md:py-6"
      >
        <div class="flex min-w-0 items-center gap-4">
          <span
            class="bg-primary/10 text-primary flex size-12 shrink-0 items-center justify-center rounded-full text-xl font-semibold"
            aria-hidden="true"
          >
            {{ [...user.realName][0] }}
          </span>
          <div class="min-w-0 break-all">
            <h1 class="text-xl font-semibold">{{ user.realName }}</h1>
            <p class="text-muted-foreground mt-1 text-sm">
              {{ user.username }}
            </p>
          </div>
        </div>
        <dl
          class="grid w-full grid-cols-2 gap-4 sm:w-auto sm:gap-10 md:min-w-1/2"
        >
          <div
            v-for="item in [
              {
                icon: LayoutGrid,
                label: 'login.sysOrgName',
                value: user.sysOrgName,
              },
              {
                icon: LockKeyhole,
                label: 'login.sysRoleName',
                value: user.sysRoleName,
              },
            ]"
            :key="item.label"
            class="min-w-0"
          >
            <dt class="text-muted-foreground flex items-center gap-1.5 text-sm">
              <component :is="item.icon" class="size-4" />{{ $t(item.label) }}
            </dt>
            <dd class="mt-1.5 break-all font-medium">{{ item.value }}</dd>
          </div>
        </dl>
      </section>
      <section v-for="group in groups" :key="group.name">
        <h2 class="mb-3 flex items-center gap-2 text-base font-semibold">
          <span class="bg-primary h-4 w-[3px] rounded-full"></span>
          {{ group.name ? menuTitle(group.name) : $t('business.shortcuts') }}
        </h2>
        <div class="grid grid-cols-1 gap-3 md:grid-cols-2 xl:grid-cols-3">
          <RouterLink
            v-for="item in group.items"
            :key="item.path"
            :to="{ path: item.path, query: item.query }"
            class="card-box group hover:border-primary/50 focus-visible:ring-primary flex min-w-0 items-center gap-4 p-5 transition-colors focus-visible:ring-2"
          >
            <span
              class="bg-primary/10 text-primary flex size-10 shrink-0 items-center justify-center rounded-lg"
            >
              <component
                :is="shortcuts.get(item.path)?.icon ?? LayoutGrid"
                class="size-5"
              />
            </span>
            <span class="min-w-0 flex-1">
              <span
                class="group-hover:text-primary block break-words font-semibold"
              >
                {{ menuTitle(item.name) }}
              </span>
              <span
                v-if="shortcuts.has(item.path)"
                class="text-muted-foreground mt-1 block text-sm"
              >
                {{ $t(shortcuts.get(item.path)?.description ?? '') }}
              </span>
            </span>
            <ChevronRight
              class="text-muted-foreground group-hover:text-primary size-4 shrink-0"
            />
          </RouterLink>
        </div>
      </section>
      <p
        v-if="groups.length === 0"
        class="text-muted-foreground py-10 text-center text-sm"
      >
        {{ $t('business.noShortcuts') }}
      </p>
    </div>
  </Page>
</template>
