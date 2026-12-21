<script setup lang="ts">
import type { ObjectItem } from '../engine/object-commands';

import { computed, ref } from 'vue';

import { IconifyIcon } from '@vben/icons';

import { $t } from '@joeable/core/locales';
import { Input } from 'antdv-next';

const props = defineProps<{ items: ObjectItem[]; selected?: string }>();
const emit = defineEmits<{
  pick: [item: ObjectItem, locate: boolean];
  context: [event: MouseEvent, item: ObjectItem];
}>();
const search = ref('');
const host = ref<HTMLElement>();
const groups = computed(() => {
  const match = search.value.trim().toLowerCase();
  const filtered = props.items.filter((o) =>
    `${o.label} ${o.location}`.toLowerCase().includes(match),
  );
  return [
    { key: 'regions', label: $t('designer.dataRegion') },
    { key: 'layers', label: $t('designer.layer') },
    { key: 'links', label: $t('designer.clickAction') },
    { key: 'relations', label: $t('designer.datasetRelations') },
  ]
    .map((group) => ({
      ...group,
      items: filtered.filter(
        (o) => (o.relation ? 'relations' : o.kind) === group.key,
      ),
    }))
    .filter((g) => g.items.length);
});
function step(event: KeyboardEvent, direction: number) {
  const nodes = [
    ...(host.value?.querySelectorAll<HTMLButtonElement>(
      'details[open] button',
    ) ?? []),
  ];
  const target =
    nodes[nodes.indexOf(event.currentTarget as HTMLButtonElement) + direction];
  target?.focus();
  target?.click();
}
</script>
<template>
  <section
    ref="host"
    class="object-tree"
    :aria-label="$t('designer.sheetObjects')"
  >
    <Input
      v-model:value="search"
      allow-clear
      :aria-label="$t('designer.findObject')"
      :placeholder="$t('designer.findByLocation')"
    />
    <p v-if="!groups.length">
      {{ search ? $t('designer.noObjectMatches') : $t('designer.noObjects') }}
    </p>
    <details v-for="group in groups" :key="group.key" open>
      <summary>
        {{ group.label }} <small>{{ group.items.length }}</small>
      </summary>
      <button
        v-for="o in group.items"
        type="button"
        :key="o.id"
        :aria-pressed="o.id === selected"
        :title="[o.label, o.location].join(' ')"
        @click="emit('pick', o, false)"
        @dblclick="emit('pick', o, true)"
        @keydown.up.prevent="step($event, -1)"
        @keydown.down.prevent="step($event, 1)"
        @keydown.enter.prevent="emit('pick', o, true)"
        @contextmenu.prevent="emit('context', $event, o)"
      >
        <IconifyIcon :icon="`lucide:${o.icon}`" />
        <span>
          {{ o.label }}
        </span>
        <small>
          {{ o.location }}
        </small>
      </button>
    </details>
  </section>
</template>
<style scoped>
.object-tree {
  padding: 10px 8px;
  font-size: 12px;
}
details {
  margin-top: 10px;
}
summary {
  padding: 5px;
  cursor: pointer;
  font-weight: 600;
}
p {
  margin: 14px 4px;
  line-height: 1.8;
  color: hsl(var(--muted-foreground));
}
button {
  display: flex;
  align-items: center;
  text-align: left;
  width: 100%;
  gap: 6px;
  padding: 7px 6px;
  border-radius: 4px;
}
button:hover {
  background: hsl(var(--accent));
}
button[aria-pressed='true'] {
  background: hsl(var(--primary) / 10%);
  color: hsl(var(--primary));
}
button:focus-visible {
  outline: 1px solid hsl(var(--primary));
}
button span {
  flex: 1;
  white-space: nowrap;
  text-overflow: ellipsis;
  overflow: hidden;
}
button :deep(svg) {
  width: 15px;
  height: 15px;
}
small {
  font-variant-numeric: tabular-nums;
  font-size: 11px;
  color: hsl(var(--muted-foreground));
}
</style>
