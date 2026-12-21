<script setup lang="ts">
import type { LayerOrder } from '../engine/object-commands';

import { computed } from 'vue';

import { IconifyIcon } from '@vben/icons';

import { $t } from '@joeable/core/locales';
import { Button } from 'antdv-next';

import { arrangeLabels } from '../engine/object-commands';

const props = defineProps<{
  top: number;
  left: number;
  bottom: number;
  canUp: boolean;
  canDown: boolean;
}>();
const emit = defineEmits<{
  arrange: [order: LayerOrder];
  more: [event: MouseEvent];
  edit: [];
}>();
const moves = computed(
  () =>
    [
      { key: 'front', icon: 'chevrons-up', enabled: props.canUp },
      { key: 'up', icon: 'chevron-up', enabled: props.canUp },
      { key: 'down', icon: 'chevron-down', enabled: props.canDown },
      { key: 'back', icon: 'chevrons-down', enabled: props.canDown },
    ] as const,
);
</script>
<template>
  <div
    role="toolbar"
    class="object-toolbar"
    :aria-label="$t('designer.layerActions')"
    :style="{
      left: `clamp(4px,${left}px, 100% - 224px)`,
      top: `clamp(4px,${top >= 40 ? top - 38 : bottom + 6}px,100% - 36px)`,
    }"
    @pointerdown.stop
  >
    <Button type="text" size="small" @click="emit('edit')">
      {{ $t('designer.editObject') }}
    </Button>
    <Button
      v-for="move in moves"
      :key="move.key"
      type="text"
      size="small"
      :aria-label="arrangeLabels[move.key]"
      :title="arrangeLabels[move.key]"
      :disabled="!move.enabled"
      @click="emit('arrange', move.key)"
    >
      <IconifyIcon :icon="`lucide:${move.icon}`" />
    </Button>
    <Button
      type="text"
      size="small"
      :aria-label="$t('designer.moreLayerActions')"
      @click="emit('more', $event)"
    >
      {{ $t('designer.more') }}
    </Button>
  </div>
</template>
<style scoped>
.object-toolbar {
  pointer-events: auto;
  position: absolute;
  z-index: 20;
  white-space: nowrap;
  display: flex;
  gap: 2px;
  padding: 3px;
  border: 1px solid hsl(var(--border));
  border-radius: 5px;
  background: hsl(var(--background));
  box-shadow: 0 2px 8px #0f172a1a;
}
.object-toolbar :deep(button[aria-label]:not(:last-child)) {
  width: 26px;
  padding: 0;
}
.object-toolbar :deep(svg) {
  width: 16px;
  height: 16px;
}
</style>
