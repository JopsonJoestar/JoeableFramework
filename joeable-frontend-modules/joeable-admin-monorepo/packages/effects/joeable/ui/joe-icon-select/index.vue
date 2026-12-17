<script setup lang="ts">
import type { InputRef } from 'antdv-next/dist/input/index';

import type { JoeIconSelectProps } from '../../icon/types';

import { computed, ref, useId, useTemplateRef, watch } from 'vue';

import Button from 'antdv-next/dist/button/index';
import Empty from 'antdv-next/dist/empty/index';
import Input from 'antdv-next/dist/input/index';
import Pagination from 'antdv-next/dist/pagination/index';
import Popover from 'antdv-next/dist/popover/index';

import {
  Icon,
  lucideIcons,
  resolveLucideIcon,
  searchLucideIcons,
} from '../../icon/lucide';

const props = withDefaults(defineProps<JoeIconSelectProps>(), {
  labels: () => ({
    clear: '清空图标',
    search: '搜索图标名称或中文关键词',
    total: (count: number) => `共 ${count} 个`,
    unsupported: '此图标不可用，请重新选择或清空。',
  }),
});
const emit = defineEmits<{ change: [value: string | undefined] }>();
const model = defineModel<string>();
const pageSize = 48;
const panelId = useId();
const trigger = useTemplateRef<InputRef>('trigger');
const search = useTemplateRef<InputRef>('search');
const grid = useTemplateRef('grid');
const open = ref(false);
const keyword = ref('');
const page = ref(1);
const preview = ref<string>();
const selected = computed(() => resolveLucideIcon(model.value));
const matches = computed(() => searchLucideIcons(keyword.value));
const visible = computed(() => {
  const start = (page.value - 1) * pageSize;
  return matches.value.slice(start, start + pageSize);
});

watch(
  keyword,
  () => {
    page.value = 1;
  },
  { flush: 'sync' },
);
watch(visible, () => {
  preview.value = undefined;
});
watch(
  () => props.disabled,
  (disabled) => {
    if (disabled) open.value = false;
  },
);

function setOpen(value: boolean) {
  open.value = value && !props.disabled;
  if (open.value) {
    keyword.value = '';
    const index = selected.value ? lucideIcons.indexOf(selected.value) : 0;
    page.value = Math.floor(index / pageSize) + 1;
    preview.value = undefined;
  }
}

function close() {
  open.value = false;
  trigger.value?.focus();
}

function choose(value?: string) {
  if (props.disabled) return;
  if (value !== model.value) {
    model.value = value;
    emit('change', value);
  }
  close();
}

function move(event: KeyboardEvent) {
  const buttons = grid.value?.querySelectorAll('button');
  if (!buttons?.length) return;
  const index =
    event.target instanceof HTMLButtonElement
      ? [...buttons].indexOf(event.target)
      : -1;
  if (index === -1 && event.key !== 'ArrowDown') return;
  const offsets: Record<string, number> = {
    ArrowDown: 8,
    ArrowLeft: -1,
    ArrowRight: 1,
    ArrowUp: -8,
  };
  const offset = offsets[event.key];
  if (!offset) return;
  event.preventDefault();
  if (index === -1)
    buttons[Math.max(0, visible.value.indexOf(selected.value ?? ''))]?.focus();
  else if (index < 8 && event.key === 'ArrowUp') search.value?.focus();
  else buttons[index + offset]?.focus();
}
</script>

<template>
  <div class="w-full min-w-0">
    <Popover
      trigger="click"
      placement="bottomLeft"
      :arrow="false"
      :open="open"
      destroy-on-hidden
      :after-open-change="(shown) => shown && search?.focus()"
      @update:open="setOpen"
    >
      <Input
        ref="trigger"
        :value="model ?? ''"
        :disabled="disabled"
        :placeholder="placeholder"
        readonly
        role="combobox"
        aria-haspopup="dialog"
        :aria-expanded="open"
        :aria-controls="open ? panelId : undefined"
        class="cursor-pointer"
        @keydown.enter.prevent="setOpen(true)"
        @keydown.space.prevent="setOpen(true)"
        @keydown.down.prevent="setOpen(true)"
        @keydown.esc.stop="close"
      >
        <template v-if="selected" #prefix>
          <Icon :icon="selected" class="me-1 size-4" />
        </template>
        <template #suffix>
          <Button
            v-if="allowClear && model && !disabled"
            type="text"
            size="small"
            :aria-label="labels.clear"
            @click.stop="choose()"
          >
            <template #icon>
              <Icon
                icon="lucide:circle-x"
                class="text-muted-foreground size-4"
              />
            </template>
          </Button>
          <Icon
            icon="lucide:chevron-down"
            class="text-muted-foreground size-4"
          />
        </template>
      </Input>
      <template #content>
        <div
          :id="panelId"
          role="dialog"
          :aria-label="labels.search"
          class="max-h-[70dvh] w-[min(22rem,calc(100vw-3rem))] space-y-3 overflow-y-auto"
          @keydown.esc.stop.prevent="close"
          @keydown="move"
        >
          <Input
            ref="search"
            v-model:value="keyword"
            :placeholder="labels.search"
            :aria-label="labels.search"
            allow-clear
            @press-enter.prevent="visible[0] && choose(visible[0])"
          >
            <template #prefix>
              <Icon
                icon="lucide:search"
                class="text-muted-foreground me-1 size-4"
              />
            </template>
          </Input>
          <div
            v-if="visible.length"
            ref="grid"
            class="grid grid-cols-8 gap-1"
            @mouseleave="preview = undefined"
          >
            <button
              v-for="code in visible"
              :key="code"
              type="button"
              :title="code"
              :aria-label="code"
              :aria-pressed="selected === code"
              class="hover:bg-accent focus-visible:ring-primary flex aspect-square min-w-0 items-center justify-center rounded-md outline-none focus-visible:ring-2 focus-visible:ring-inset"
              :class="{
                'bg-primary/10! text-primary ring-primary ring-1 ring-inset':
                  selected === code,
              }"
              @focus="preview = code"
              @mouseenter="preview = code"
              @click="choose(code)"
            >
              <Icon :icon="code" class="size-5" />
            </button>
          </div>
          <Empty v-else />
          <div
            class="text-muted-foreground min-h-5 truncate text-center font-mono text-xs"
          >
            {{ preview ?? selected }}
          </div>
          <div
            class="flex flex-wrap items-center justify-between gap-1 border-t pt-2"
          >
            <span class="text-muted-foreground text-xs">{{
              labels.total(matches.length)
            }}</span>
            <Pagination
              v-if="matches.length > pageSize"
              v-model:current="page"
              :page-size="pageSize"
              :total="matches.length"
              size="small"
              :simple="{ readOnly: true }"
              :show-size-changer="false"
            />
          </div>
        </div>
      </template>
    </Popover>
    <p
      v-if="model && !selected"
      class="text-destructive mt-1 text-xs"
      role="alert"
    >
      {{ labels.unsupported }}
    </p>
  </div>
</template>
