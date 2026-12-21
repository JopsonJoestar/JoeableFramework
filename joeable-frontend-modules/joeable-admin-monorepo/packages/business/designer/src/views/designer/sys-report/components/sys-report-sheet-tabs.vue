<script setup lang="ts">
import type { ReportSheet } from '../../../../api/designer/sys-report/model';

import { nextTick, ref } from 'vue';

import { IconifyIcon } from '@vben/icons';

import { $t } from '@joeable/core/locales';
import { Button, Input, message } from 'antdv-next';

import { validateSheetName } from '../engine/commands';
import ContextMenu from './sys-report-context-menu.vue';
const props = defineProps<{ sheets: ReportSheet[]; selected: string }>();
const emit = defineEmits<{
  select: [id: string];
  add: [];
  copy: [];
  remove: [];
  move: [delta: number];
  reorder: [from: string, to: string];
  rename: [id: string, name: string];
}>();
const draft = ref('');
const dragged = ref('');
const editing = ref('');
const host = ref<HTMLElement>();
const menu = ref<{ x: number; y: number }>();
async function rename(id: string) {
  const sheet = props.sheets.find((s) => s.sysReportSheetId === id);
  if (!sheet) return;
  editing.value = id;
  draft.value = sheet.sheetName;
  await nextTick();
  host.value?.querySelector<HTMLInputElement>('input')?.select();
}
function accept() {
  if (!editing.value) return;
  try {
    const name = draft.value.trim();
    validateSheetName(name, props.sheets, editing.value);
    emit('rename', editing.value, name);
    editing.value = '';
  } catch (error) {
    message.error(
      error instanceof Error
        ? error.message
        : $t('designer.couldNotRenameSheet'),
    );
  }
}
function context(event: MouseEvent, id: string) {
  event.preventDefault();
  emit('select', id);
  menu.value = { x: event.clientX, y: event.clientY };
}
function keyboardContext(event: KeyboardEvent, id: string) {
  event.preventDefault();
  const rect =
    event.currentTarget instanceof Element
      ? event.currentTarget.getBoundingClientRect()
      : undefined;
  emit('select', id);
  menu.value = { x: rect?.left ?? 0, y: rect?.bottom ?? 0 };
}
function action(key: string) {
  if (key === 'rename') void rename(props.selected);
  else if (key === 'left') emit('move', -1);
  else if (key === 'right') emit('move', 1);
  else if (key === 'add') emit('add');
  else if (key === 'copy') emit('copy');
  else if (key === 'remove') emit('remove');
}
function start(event: DragEvent, id: string) {
  dragged.value = id;
  event.dataTransfer?.setData('application/x-report-sheet', id);
  if (event.dataTransfer) event.dataTransfer.effectAllowed = 'move';
}
function drop(event: DragEvent, id: string) {
  event.preventDefault();
  const from = event.dataTransfer?.getData('application/x-report-sheet');
  if (from && from !== id) emit('reorder', from, id);
  dragged.value = '';
}
</script>
<template>
  <footer class="sheet-footer">
    <Button
      type="text"
      size="small"
      :aria-label="$t('designer.scrollSheetTabsLeft')"
      :title="$t('designer.scrollLeft')"
      @click="host?.scrollBy({ left: -200, behavior: 'smooth' })"
    >
      <IconifyIcon icon="lucide:chevron-left" />
    </Button>
    <Button
      type="text"
      size="small"
      :aria-label="$t('designer.scrollSheetTabsRight')"
      :title="$t('designer.scrollRight')"
      @click="host?.scrollBy({ left: 200, behavior: 'smooth' })"
    >
      <IconifyIcon icon="lucide:chevron-right" />
    </Button>
    <div
      ref="host"
      class="sheet-tabs"
      role="tablist"
      :aria-label="$t('designer.sheet')"
    >
      <div
        v-for="sheet in sheets"
        :key="sheet.sysReportSheetId"
        class="sheet-tab"
        :class="{
          active: sheet.sysReportSheetId === selected,
          dragging: dragged === sheet.sysReportSheetId,
        }"
        @dragover.prevent
        @drop="drop($event, sheet.sysReportSheetId)"
      >
        <Input
          v-if="editing === sheet.sysReportSheetId"
          v-model:value="draft"
          size="small"
          :aria-label="$t('designer.sheetName')"
          :maxlength="31"
          @blur="accept"
          @press-enter="accept"
          @keydown.esc.stop="editing = ''"
        />
        <button
          v-else
          type="button"
          role="tab"
          :aria-selected="sheet.sysReportSheetId === selected"
          :title="sheet.sheetName"
          draggable="true"
          @click="emit('select', sheet.sysReportSheetId)"
          @dblclick="rename(sheet.sysReportSheetId)"
          @contextmenu="context($event, sheet.sysReportSheetId)"
          @dragstart="start($event, sheet.sysReportSheetId)"
          @dragend="dragged = ''"
          @keydown.shift.f10="keyboardContext($event, sheet.sysReportSheetId)"
        >
          {{ sheet.sheetName }}
        </button>
      </div>
    </div>
    <Button
      type="text"
      size="small"
      :aria-label="$t('designer.addSheet')"
      :title="$t('designer.addSheet')"
      :disabled="sheets.length >= 20"
      @click="emit('add')"
    >
      <IconifyIcon icon="lucide:plus" />
    </Button>
    <span class="sheet-count">
      {{ sheets.length }}
      {{
        sheets.length === 1
          ? $t('designer.oneSheetLabel')
          : $t('designer.sheetCountLabel')
      }}
    </span>
    <slot></slot>
    <ContextMenu
      v-if="menu"
      :x="menu.x"
      :y="menu.y"
      :items="[
        {
          key: 'add',
          label: $t('designer.newSheet'),
          disabled: sheets.length >= 20,
        },
        {
          key: 'copy',
          label: $t('designer.duplicateSheet'),
          disabled: sheets.length >= 20,
        },
        { key: 'rename', label: $t('designer.rename') },
        {
          key: 'left',
          label: $t('designer.moveLeft'),
          separator: true,
          disabled: sheets[0]?.sysReportSheetId === selected,
        },
        {
          key: 'right',
          label: $t('designer.moveRight'),
          disabled: sheets.at(-1)?.sysReportSheetId === selected,
        },
        {
          key: 'remove',
          label: $t('designer.deleteSheet'),
          separator: true,
          danger: true,
          disabled: sheets.length <= 1,
        },
      ]"
      @choose="action"
      @close="menu = undefined"
    />
  </footer>
</template>
<style scoped>
.sheet-footer {
  display: flex;
  align-items: center;
  height: 34px;
  min-height: 34px;
  border-top: 1px solid hsl(var(--border, 220 13% 91%));
  padding: 0 5px;
  gap: 2px;
  background: hsl(var(--background, 0 0% 100%));
}
.sheet-footer :deep(button) {
  flex-shrink: 0;
}
.sheet-footer :deep(svg) {
  width: 14px;
  height: 14px;
}
.sheet-tabs {
  display: flex;
  overflow: auto;
  scrollbar-width: none;
  flex: 0 1 auto;
  min-width: 0;
  align-self: stretch;
}
.sheet-tab {
  display: flex;
  flex-shrink: 0;
  border-right: 1px solid hsl(var(--border, 220 13% 91%));
  border-bottom: 2px solid transparent;
  min-width: 68px;
  max-width: 190px;
}
.sheet-tab button {
  border: 0;
  background: transparent;
  padding: 0 18px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  font-size: 12px;
  width: 100%;
}
.sheet-tab input {
  width: 150px;
}
.sheet-tab.active {
  border-bottom-color: hsl(var(--primary, 212 100% 45%));
  color: hsl(var(--primary, 212 100% 45%));
  background: hsl(var(--accent, 240 5% 96%));
  font-weight: 600;
}
.dragging {
  opacity: 0.45;
}
.sheet-count {
  margin-left: auto;
  color: hsl(var(--muted-foreground, 240 3.8% 46.1%));
  font-size: 11px;
  white-space: nowrap;
  padding: 0 10px;
}
</style>
