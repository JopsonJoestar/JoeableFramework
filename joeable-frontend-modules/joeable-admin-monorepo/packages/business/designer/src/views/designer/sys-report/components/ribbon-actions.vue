<script lang="ts" setup>
import { IconifyIcon } from '@vben/icons';

import { $t } from '@joeable/core/locales';
import { Button, Dropdown } from 'antdv-next';
export type Tool = {
  key: string;
  label: string;
  icon?: string;
  active?: boolean;
  disabled?: string;
  choices?: { key: string; label: string }[];
};

defineProps<{ items: Tool[] }>();
const emit = defineEmits<{ choose: [tool: Tool, key?: string] }>();
</script>
<template>
  <span
    v-for="item in items"
    :key="item.key"
    class="tool"
    :title="
      item.disabled ||
      (item.key === 'current'
        ? $t('designer.datasetTitle', [item.label])
        : item.label)
    "
  >
    <Dropdown
      v-if="item.choices"
      :trigger="['click']"
      :disabled="!!item.disabled"
      :menu="{
        items: item.choices,
        onClick: ({ key }) => emit('choose', item, String(key)),
      }"
    >
      <Button
        type="text"
        size="small"
        :disabled="!!item.disabled"
        :aria-label="
          item.key === 'current' ? $t('designer.currentDataset') : item.label
        "
      >
        <IconifyIcon v-if="item.icon" :icon="`lucide:${item.icon}`" />
        <span class="caption">
          {{ item.label }}
        </span>
        <IconifyIcon icon="lucide:chevron-down" />
      </Button>
    </Dropdown>
    <Button
      v-else
      type="text"
      size="small"
      :aria-pressed="item.active"
      :class="{ active: item.active }"
      :disabled="!!item.disabled"
      @click="emit('choose', item)"
    >
      <IconifyIcon v-if="item.icon" :icon="`lucide:${item.icon}`" />
      {{ item.label }}
    </Button>
  </span>
</template>
<style scoped>
.tool {
  display: inline-flex;
  align-items: center;
}
.tool :deep(svg) {
  width: 15px;
  height: 15px;
}
.caption {
  display: inline-block;
  max-width: 172px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.active {
  background: hsl(var(--accent));
  color: hsl(var(--primary));
}
</style>
