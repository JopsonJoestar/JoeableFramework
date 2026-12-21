<script setup lang="ts">
import type { Merge } from '../../../../api/designer/sys-report/model';

import { ref, watch } from 'vue';

import { IconifyIcon } from '@vben/icons';

import { $t } from '@joeable/core/locales';
import { Button, Input, Popover } from 'antdv-next';
const props = defineProps<{
  label: string;
  selection: Merge;
  icon: string;
  value: string;
  last: string;
  recent: string[];
  mixed: boolean;
}>();
const emit = defineEmits<{ select: [value: string] }>();
const custom = ref(false);
const error = ref('');
const hex = ref('');
const opened = ref(false);
watch(
  () => props.selection,
  () => {
    opened.value = false;
  },
);
const colors = [
  '#ffffff',
  '#f3f4f6',
  '#d1d5db',
  '#9ca3af',
  '#6b7280',
  '#374151',
  '#1f2937',
  '#000000',
  '#fee2e2',
  '#ffedd5',
  '#fef3c7',
  '#fef9c3',
  '#dcfce7',
  '#ccfbf1',
  '#dbeafe',
  '#ede9fe',
  '#fca5a5',
  '#fdba74',
  '#fcd34d',
  '#fde047',
  '#86efac',
  '#5eead4',
  '#93c5fd',
  '#c4b5fd',
  '#ef4444',
  '#f97316',
  '#f59e0b',
  '#ffff00',
  '#22c55e',
  '#14b8a6',
  '#3b82f6',
  '#8b5cf6',
  '#991b1b',
  '#9a3412',
  '#92400e',
  '#854d0e',
  '#166534',
  '#115e59',
  '#1e40af',
  '#5b21b6',
];
watch(opened, (value) => {
  if (value) {
    hex.value = props.value;
    error.value = '';
    custom.value = false;
  }
});
function choose(value: string) {
  emit('select', value.toLowerCase());
  opened.value = false;
}
function applyHex() {
  if (!/^#[\da-f]{6}$/i.test(hex.value)) {
    error.value = $t('designer.useAColorInRrggbbFormat');
    return;
  }
  choose(hex.value);
}
</script>
<template>
  <span class="color-tool">
    <Button
      type="text"
      size="small"
      :title="
        $t('designer.lastColor', [
          label,
          mixed ? $t('designer.mixed') : value,
          last,
        ])
      "
      :aria-label="$t('designer.applyColor', [label])"
      @click="choose(last)"
    >
      <span class="color-mark">
        <IconifyIcon :icon="`lucide:${icon}`" />
        <i :style="{ background: last }"></i>
      </span>
    </Button>
    <Popover v-model:open="opened" trigger="click" placement="bottomLeft">
      <template #content>
        <div class="palette" :aria-label="$t('designer.palette', [label])">
          <div class="palette-title">
            {{ label
            }}<span>{{
              mixed ? $t('designer.mixedColors') : value.toUpperCase()
            }}</span>
          </div>
          <div class="swatches">
            <button
              v-for="color in colors"
              :key="color"
              type="button"
              :aria-label="`${label} ${color}`"
              :aria-pressed="!mixed && value.toLowerCase() === color"
              :style="{ background: color }"
              @click="choose(color)"
            ></button>
          </div>
          <template v-if="recent.length">
            <div class="palette-title">{{ $t('designer.recentColors') }}</div>
            <div class="swatches">
              <button
                v-for="color in recent"
                :key="color"
                type="button"
                :aria-label="$t('designer.recentColor', [label, color])"
                :style="{ background: color }"
                @click="choose(color)"
              ></button>
            </div>
          </template>
          <div class="hex-row">
            <Input
              v-model:value="hex"
              size="small"
              :aria-label="$t('designer.hexColor', [label])"
              placeholder="#RRGGBB"
              @press-enter="applyHex"
            /><Button size="small" @click="applyHex">{{
              $t('designer.apply')
            }}</Button>
          </div>
          <span v-if="error" role="alert" class="color-error">{{ error }}</span>
          <Button type="link" size="small" @click="custom = !custom">
            {{ $t('designer.moreColors') }}
          </Button>
          <input
            v-if="custom"
            type="color"
            :aria-label="$t('designer.customColor', [label])"
            :value="value"
            @change="choose(($event.target as HTMLInputElement).value)"
          />
        </div>
      </template>
      <Button
        type="text"
        size="small"
        class="color-arrow"
        :aria-label="$t('designer.chooseColor', [label])"
        :title="$t('designer.chooseColor', [label])"
      >
        <IconifyIcon icon="lucide:chevron-down" />
      </Button>
    </Popover>
  </span>
</template>
<style scoped>
.color-tool {
  display: inline-flex;
  align-items: center;
}
.color-mark {
  display: flex;
  position: relative;
  padding-bottom: 4px;
}
.color-mark i {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  height: 3px;
  border: 1px solid #0002;
}
.color-arrow {
  min-width: 14px !important;
  width: 14px !important;
  padding: 0 !important;
}
.color-arrow :deep(svg) {
  width: 11px;
}
.palette {
  width: 232px;
}
.palette-title {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #64748b;
  margin: 5px 0 8px;
}
.swatches {
  display: grid;
  grid-template-columns: repeat(8, 1fr);
  gap: 5px;
  margin-bottom: 10px;
}
.swatches button {
  width: 24px;
  height: 23px;
  border: 1px solid #0002;
  border-radius: 2px;
  cursor: pointer;
}
.swatches button:hover,
.swatches button:focus-visible,
.swatches button[aria-pressed='true'] {
  outline: 2px solid #2563eb;
  outline-offset: 1px;
}
.hex-row {
  display: flex;
  gap: 6px;
}
.hex-row :deep(input) {
  width: 150px;
}
.color-error {
  display: block;
  color: #dc2626;
  font-size: 12px;
  margin-top: 5px;
}
</style>
