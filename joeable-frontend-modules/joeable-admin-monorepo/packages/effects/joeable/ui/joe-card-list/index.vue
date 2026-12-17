<script setup lang="ts" generic="T, K extends number | string">
import { computed } from 'vue';

import Card from 'antdv-next/dist/card/index';
import Spin from 'antdv-next/dist/spin/index';

const props = defineProps<{
  items: readonly T[];
  itemKey: (item: T) => K;
  modelValue?: K;
  loading?: boolean;
  disabled?: boolean;
}>();

const emit = defineEmits<{
  'update:modelValue': [key: K];
}>();

defineSlots<{
  header?(): unknown;
  filters?(): unknown;
  item(props: { item: T; selected: boolean }): unknown;
  'item-actions'?(props: { item: T; selected: boolean }): unknown;
  empty?(): unknown;
  footer?(): unknown;
}>();

const blocked = computed(() => props.disabled || props.loading);
const cards = computed(() =>
  props.items.map((item) => {
    const key = props.itemKey(item);
    return { item, key, selected: key === props.modelValue };
  }),
);
</script>

<template>
  <Card
    class="flex min-h-0 min-w-0 flex-col overflow-hidden"
    :classes="{ body: 'flex min-h-0 flex-1 flex-col' }"
    :styles="{ body: { padding: 0 } }"
    :aria-busy="loading"
  >
    <div v-if="$slots.header" class="shrink-0 px-4 py-3">
      <slot name="header"></slot>
    </div>
    <div
      v-if="$slots.filters"
      class="max-h-[60%] shrink-0 overflow-y-auto border-b px-3 pb-3"
    >
      <slot name="filters"></slot>
    </div>
    <div class="relative min-h-0 flex-1">
      <div :key="cards[0]?.key" class="h-full overflow-y-auto">
        <div class="flex min-w-0 flex-col gap-2 p-3">
          <Card
            v-for="{ item, key, selected } in cards"
            :key="key"
            size="small"
            :styles="{ body: { padding: 0 } }"
            class="min-w-0 transition-colors"
            :class="{
              'border-primary! bg-primary/7! dark:bg-primary/15!': selected,
              'hover:border-primary/50! hover:bg-primary/4!':
                !selected && !blocked,
              'opacity-60': disabled,
            }"
          >
            <button
              type="button"
              :aria-pressed="selected"
              :disabled="blocked"
              class="focus-visible:ring-primary block w-full min-w-0 rounded-[inherit] px-3 pt-3 text-start text-sm outline-none focus-visible:ring-2 focus-visible:ring-inset disabled:cursor-not-allowed"
              :class="$slots['item-actions'] ? 'pb-2' : 'pb-3'"
              @click="!selected && emit('update:modelValue', key)"
            >
              <slot name="item" :item="item" :selected="selected"></slot>
            </button>
            <fieldset
              v-if="$slots['item-actions']"
              :disabled="blocked"
              :inert="blocked"
              class="mx-3 flex min-h-9 min-w-0 items-center justify-end border-t"
            >
              <slot
                name="item-actions"
                :item="item"
                :selected="selected"
              ></slot>
            </fieldset>
          </Card>
          <slot v-if="!loading && cards.length === 0" name="empty"></slot>
        </div>
      </div>
      <div
        v-if="loading"
        class="absolute inset-0 flex items-center justify-center bg-background/50"
      >
        <Spin />
      </div>
    </div>
    <div v-if="$slots.footer" class="shrink-0 border-t px-3 py-2.5">
      <slot name="footer"></slot>
    </div>
  </Card>
</template>
