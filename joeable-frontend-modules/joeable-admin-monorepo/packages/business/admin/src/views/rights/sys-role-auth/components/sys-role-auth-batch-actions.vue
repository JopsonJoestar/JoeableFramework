<script setup lang="ts">
import type { GrantTreeRow } from '../sys-role-auth-grant-tree';

import { computed, ref } from 'vue';

import { ChevronDown } from '@vben/icons';

import { $t } from '@joeable/core/locales';
import { Popover } from 'antdv-next';

import { batchTargets } from '../sys-role-auth-grant-tree';

const props = defineProps<{
  rows: GrantTreeRow[];
  selection: Set<string>;
  selectable: Set<string>;
  scope: string;
  filtered: boolean;
  disabled: boolean;
}>();
const emit = defineEmits<{ batch: [ids: string[], checked: boolean] }>();
const open = ref(false);

const groups = computed(() => {
  const { menus, buttons } = batchTargets(
    props.rows,
    props.selection,
    props.selectable,
  );
  return [
    {
      label: $t('admin.sysRoleAuth.batchGrant'),
      checked: true,
      actions: [
        { label: $t('admin.sysRoleAuth.grantMenus'), ids: menus.add },
        { label: $t('admin.sysRoleAuth.grantButtons'), ids: buttons.add },
        {
          label: $t('admin.sysRoleAuth.grantBoth'),
          ids: [...menus.add, ...buttons.add],
        },
      ],
    },
    {
      label: $t('admin.sysRoleAuth.batchRevoke'),
      checked: false,
      actions: [
        { label: $t('admin.sysRoleAuth.clearMenus'), ids: menus.remove },
        { label: $t('admin.sysRoleAuth.clearActions'), ids: buttons.remove },
        {
          label: $t('admin.sysRoleAuth.clearBoth'),
          ids: [...menus.remove, ...buttons.remove],
        },
      ],
    },
  ];
});

function apply(ids: string[], checked: boolean) {
  open.value = false;
  emit('batch', ids, checked);
}
</script>

<template>
  <Popover v-model:open="open" trigger="click" placement="bottomLeft">
    <button
      type="button"
      class="text-primary inline-flex shrink-0 items-center gap-1 text-xs font-normal hover:underline disabled:opacity-40"
      :disabled="disabled || !rows.length"
    >
      {{ $t('admin.sysRoleAuth.batch') }}
      <ChevronDown class="size-3.5" />
    </button>
    <template #content>
      <div class="max-h-[65vh] w-56 overflow-auto">
        <template v-if="open">
          <div
            class="text-foreground px-2 pb-1 font-semibold [overflow-wrap:anywhere]"
          >
            {{
              filtered ? $t('admin.sysRoleAuth.batchScope', { scope }) : scope
            }}
          </div>
          <section
            v-for="group in groups"
            :key="group.label"
            class="border-t pt-1"
          >
            <div class="text-muted-foreground px-2 py-1 text-xs">
              {{ group.label }}
            </div>
            <button
              v-for="action in group.actions"
              :key="action.label"
              type="button"
              class="enabled:hover:bg-muted flex w-full items-center justify-between rounded px-2 py-1.5 text-start text-sm disabled:cursor-not-allowed disabled:opacity-40"
              :class="{ 'text-destructive': !group.checked }"
              :disabled="disabled || !action.ids.length"
              @click="apply(action.ids, group.checked)"
            >
              <span>{{ action.label }}</span>
              <span class="tabular-nums">{{ action.ids.length }}</span>
            </button>
          </section>
        </template>
      </div>
    </template>
  </Popover>
</template>
