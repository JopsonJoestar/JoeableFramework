<script setup lang="ts">
import type { MenuProps } from 'antdv-next/dist/menu/index';

import type { JoeTableActionItem, JoeTableActionProps } from './types';

import { computed, h, reactive, ref, useId, useTemplateRef, watch } from 'vue';

import Button from 'antdv-next/dist/button/index';
import Dropdown from 'antdv-next/dist/dropdown/index';
import Tooltip from 'antdv-next/dist/tooltip/index';

import { Icon, resolveLucideIcon } from '../../icon/lucide';
import { actionPresets } from './presets';

const props = withDefaults(defineProps<JoeTableActionProps>(), {
  actions: () => [],
  align: 'center',
  dropdownActions: () => [],
  maxVisible: 4,
  moreText: '更多',
});

const pending = reactive(new Set<string>());

const menuOpen = ref(false);
const menuId = useId();
const popup = useTemplateRef<HTMLElement>('popup');
let keyboardTrigger: HTMLElement | undefined;

function openByKey(event: KeyboardEvent) {
  if (event.currentTarget instanceof HTMLElement) {
    keyboardTrigger = event.currentTarget;
    menuOpen.value = true;
  }
}

function menuEntries() {
  return [
    ...(popup.value?.querySelectorAll<HTMLElement>(
      '[role="menuitem"]:not([aria-disabled="true"])',
    ) ?? []),
  ];
}

// 弹层挂载后再移动焦点，方向键与确认键始终作用于同一个可用项。
watch(
  [menuOpen, popup],
  ([open, element]) => {
    if (!open) {
      keyboardTrigger = undefined;
    } else if (keyboardTrigger && element) {
      menuEntries()[0]?.focus({ preventScroll: true });
    }
  },
  { flush: 'post' },
);

function onMenuKey(event: KeyboardEvent) {
  const entries = menuEntries();
  if (!(event.target instanceof HTMLElement)) return;
  const index = entries.indexOf(event.target);
  switch (event.key) {
    case 'Escape': {
      menuOpen.value = false;
      keyboardTrigger?.focus({ preventScroll: true });
      break;
    }
    case 'ArrowDown':
    case 'ArrowUp': {
      if (entries.length === 0) break;
      const step = event.key === 'ArrowDown' ? 1 : -1;
      entries.at((index + step) % entries.length)?.focus();
      break;
    }
    case ' ':
    case 'Enter': {
      entries[index]?.click();
      break;
    }
    default: {
      return;
    }
  }
  event.preventDefault();
  event.stopPropagation();
}

function visible(item: JoeTableActionItem) {
  if (item.auth !== undefined && !props.hasPermission?.(item.auth))
    return false;
  return typeof item.ifShow === 'function'
    ? item.ifShow()
    : item.ifShow !== false;
}

function resolveAction(item: JoeTableActionItem) {
  const preset = item.type && actionPresets[item.type];
  const danger = item.type === 'delete' || !!item.danger;
  const color = item.color ?? (danger ? 'red' : (preset?.color ?? 'default'));
  return {
    ...item,
    danger,
    loading: item.loading || pending.has(item.key),
    color,
    // Antdv 的第 8 阶色会随主题反转，提高小字号文字在浅色填充上的对比度。
    ink:
      preset && !item.disabled && !item.color
        ? `var(--ant-${color}-8)`
        : undefined,
    icon: resolveLucideIcon(item.icon ?? preset?.icon),
  };
}

const layout = computed(() => {
  const actions = props.actions.filter((item) => visible(item));
  const limit = Math.max(0, Math.floor(props.maxVisible));
  // 标准操作优先占位，补位后仍按页面声明顺序显示。
  const secondary = (item: JoeTableActionItem) =>
    item.type === 'grant' || item.type === 'identity';
  const selected = new Set(
    [
      ...actions.filter((item) => !secondary(item)),
      ...actions.filter((item) => secondary(item)),
    ].slice(0, limit),
  );
  const more = [
    ...actions.filter((item) => !selected.has(item)),
    ...props.dropdownActions.filter((item) => visible(item)),
  ].map((item) => resolveAction(item));
  return {
    inline: actions
      .filter((item) => selected.has(item))
      .map((item) => resolveAction(item)),
    more: [
      ...more.filter((item) => !item.danger),
      ...more.filter((item) => item.danger),
    ],
  };
});

async function run(item: JoeTableActionItem) {
  if (item.disabled || item.loading || pending.has(item.key) || !item.onClick)
    return;
  const result = item.onClick();
  if (!result) return;
  pending.add(item.key);
  try {
    await result;
  } finally {
    pending.delete(item.key);
  }
}

const menu = computed<MenuProps>(() => {
  const items: NonNullable<MenuProps['items']> = [];
  const actions = layout.value.more;
  for (const [i, action] of actions.entries()) {
    if (action.danger && i > 0 && !actions[i - 1]?.danger) {
      items.push({ type: 'divider' });
    }
    items.push({
      key: action.key,
      label: action.text,
      title: action.tooltip,
      danger: action.danger,
      disabled: action.disabled || action.loading,
      icon: action.icon
        ? h(Icon, { icon: action.icon, width: 14, height: 14 })
        : undefined,
    });
  }
  return {
    id: menuId,
    items,
    onClick({ key, domEvent }) {
      domEvent.stopPropagation();
      const item = layout.value.more.find((action) => action.key === key);
      if (item) return run(item);
    },
  };
});
</script>

<template>
  <div
    v-if="layout.inline.length || layout.more.length"
    class="joe-table-action"
    :style="{ justifyContent: align }"
    @click.stop
  >
    <component
      :is="action.tooltip ? Tooltip : 'span'"
      v-for="action in layout.inline"
      :key="action.key"
      :title="action.tooltip"
    >
      <Button
        class="joe-action-button"
        variant="filled"
        :color="action.color"
        :style="{ color: action.ink }"
        :auto-insert-space="false"
        :disabled="action.disabled"
        :loading="action.loading"
        @click="run(action)"
      >
        <template v-if="action.icon" #icon>
          <Icon :icon="action.icon" :width="14" :height="14" />
        </template>
        {{ action.text }}
      </Button>
    </component>
    <Dropdown
      v-if="layout.more.length"
      destroy-on-hidden
      :menu="menu"
      :trigger="['click']"
      placement="bottomRight"
      v-model:open="menuOpen"
    >
      <template #popupRender="node">
        <div :id="menuId" ref="popup" @keydown.capture="onMenuKey">
          <component :is="node" />
        </div>
      </template>
      <Button
        class="joe-action-button"
        color="default"
        variant="filled"
        :auto-insert-space="false"
        aria-haspopup="menu"
        :aria-controls="menuId"
        :aria-expanded="menuOpen"
        @keydown.down.enter.space.prevent="openByKey"
      >
        {{ moreText }}
      </Button>
    </Dropdown>
  </div>
</template>

<style scoped>
.joe-table-action {
  display: flex;
  gap: 6px;
  align-items: center;
  white-space: nowrap;
}

.joe-table-action > span {
  display: inline-flex;
}

.joe-table-action .joe-action-button {
  gap: 4px;
  height: 28px;
  padding-inline: 7px;
  font-size: 13px;
  border-radius: 6px;
}
</style>
