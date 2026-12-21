<script setup lang="ts">
import {
  computed,
  nextTick,
  onBeforeUnmount,
  onMounted,
  ref,
  watch,
} from 'vue';

import { $t } from '@joeable/core/locales';
export interface MenuEntry {
  key: string;
  label: string;
  shortcut?: string;
  disabled?: boolean;
  danger?: boolean;
  separator?: boolean;
}
const props = defineProps<{ x: number; y: number; items: MenuEntry[] }>();
const emit = defineEmits<{ choose: [key: string]; close: [] }>();
const host = ref<HTMLElement>();
const left = ref(props.x);
const top = ref(props.y);
const index = ref(0);
const previousFocus =
  document.activeElement instanceof HTMLElement
    ? document.activeElement
    : undefined;
let restoreFocus = true;
const enabled = computed(() => props.items.filter((i) => !i.disabled));
function place() {
  if (!host.value) return;
  const r = host.value.getBoundingClientRect();
  left.value = Math.max(4, Math.min(props.x, window.innerWidth - r.width - 4));
  top.value = Math.max(4, Math.min(props.y, window.innerHeight - r.height - 4));
}
function close(event: Event) {
  if (!(event.target instanceof Node) || !host.value?.contains(event.target)) {
    restoreFocus = false;
    emit('close');
  }
}
function keydown(event: KeyboardEvent) {
  event.stopPropagation();
  if (event.key === 'Escape') {
    event.preventDefault();
    emit('close');
  } else if (['ArrowDown', 'ArrowUp', 'End', 'Home'].includes(event.key)) {
    event.preventDefault();
    const list = enabled.value;
    if (event.key === 'Home') index.value = 0;
    else if (event.key === 'End') index.value = list.length - 1;
    else
      index.value =
        (index.value + (event.key === 'ArrowDown' ? 1 : -1) + list.length) %
        list.length;
    host.value
      ?.querySelector<HTMLButtonElement>(
        `button[data-key="${list[index.value]?.key}"]`,
      )
      ?.focus();
  }
}
onMounted(async () => {
  await nextTick();
  place();
  host.value
    ?.querySelector<HTMLButtonElement>('button:not(:disabled)')
    ?.focus();
  document.addEventListener('pointerdown', close);
  window.addEventListener('resize', place);
});
watch(
  () => [props.x, props.y, props.items],
  async () => {
    await nextTick();
    place();
  },
);
onBeforeUnmount(() => {
  if (
    restoreFocus &&
    previousFocus?.isConnected &&
    (host.value?.contains(document.activeElement) ||
      document.activeElement === document.body)
  )
    previousFocus.focus({ preventScroll: true });
  document.removeEventListener('pointerdown', close);
  window.removeEventListener('resize', place);
});
</script>
<template>
  <Teleport to="body">
    <div
      ref="host"
      class="sheet-context-menu"
      role="menu"
      :aria-label="$t('designer.gridActions')"
      :style="{ left: `${left}px`, top: `${top}px` }"
      @keydown="keydown"
      @contextmenu.prevent
    >
      <button
        v-for="item in items"
        :key="item.key"
        :data-key="item.key"
        type="button"
        role="menuitem"
        :disabled="item.disabled"
        :class="{ danger: item.danger, separator: item.separator }"
        @click="
          emit('choose', item.key);
          emit('close');
        "
      >
        <span>{{ item.label }}</span>
        <kbd v-if="item.shortcut">{{ item.shortcut }}</kbd>
      </button>
    </div>
  </Teleport>
</template>
<style scoped>
.sheet-context-menu {
  position: fixed;
  z-index: 1100;
  width: 242px;
  max-height: calc(100vh - 8px);
  overflow: auto;
  padding: 5px;
  border: 1px solid hsl(var(--border, 220 13% 91%));
  border-radius: 5px;
  background: hsl(var(--background, 0 0% 100%));
  color: hsl(var(--foreground, 210 6% 21%));
  box-shadow: 0 5px 24px #0002;
}
button {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
  min-height: 29px;
  padding: 5px 9px;
  font-size: 12px;
  border-radius: 3px;
  text-align: left;
}
button:hover:not(:disabled),
button:focus-visible {
  background: hsl(var(--accent, 240 5% 96%));
  outline: 2px solid hsl(var(--primary, 212 100% 45%));
  outline-offset: -2px;
}
button:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}
.separator {
  border-top: 1px solid hsl(var(--border, 220 13% 91%));
  margin-top: 4px;
  padding-top: 8px;
}
.danger {
  color: #dc2626;
}
kbd {
  font-family: inherit;
  font-size: 11px;
  color: hsl(var(--muted-foreground, 240 3.8% 46.1%));
}
</style>
