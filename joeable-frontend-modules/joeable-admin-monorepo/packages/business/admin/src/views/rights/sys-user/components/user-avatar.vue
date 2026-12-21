<script setup lang="ts">
import type { SysUserRow } from '../../../../api/rights/sys-user/model';

import { computed, useTemplateRef } from 'vue';

import { useUserStore } from '@vben/stores';

import { useListImage } from '@joeable/core/hooks/use-list-image';
import { useAuthStore } from '@joeable/core/store';

import { avatarColor, loadUserAvatar } from '../utils/avatar-util';

const props = defineProps<{ user: SysUserRow }>();
const auth = useAuthStore();
const users = useUserStore();
const element = useTemplateRef<HTMLElement>('element');
const mine = computed(() => props.user.sysUserId === users.userInfo?.userId);
const initial = computed(() => {
  const name = props.user.sysUserName?.trim() || props.user.sysUserCode;
  return [...name][0]?.toUpperCase();
});
const color = computed(() => avatarColor(props.user.sysUserId));
const { picture, failed } = useListImage(
  element,
  () => (mine.value ? undefined : props.user.avatarFileId),
  (_id, signal) => loadUserAvatar(props.user.sysUserId, signal),
);
const source = computed(() => {
  if (!mine.value) return picture.value;
  const own = users.userInfo?.avatar;
  return auth.avatarFileId &&
    auth.avatarFileId === props.user.avatarFileId &&
    own?.startsWith('blob:')
    ? own
    : undefined;
});
</script>

<template>
  <span
    ref="element"
    aria-hidden="true"
    class="inline-flex size-9 items-center justify-center overflow-hidden rounded-full align-middle font-medium text-white"
    :style="{ backgroundColor: color }"
  >
    <img
      v-if="source && source !== failed"
      :key="source"
      :src="source"
      alt=""
      class="size-full object-cover"
      @error="failed = source"
    />
    <template v-else>{{ initial }}</template>
  </span>
</template>
