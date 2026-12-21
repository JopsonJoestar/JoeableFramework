<script setup lang="ts">
import type { ReportSheet } from '../../../../api/designer/sys-report/model';
import type { DetailGeometry } from '../composables/use-detail-editing';
import type { editableDetail } from '../engine/detail';
import type { DetailChange } from '../engine/detail-edit';
import type { Diagnostics } from '../engine/print-diagnostics';
import type { MenuEntry } from './sys-report-context-menu.vue';

import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';

import { IconifyIcon } from '@vben/icons';

import { $t } from '@joeable/core/locales';
import { Button, Input, InputNumber, message, Modal, Select } from 'antdv-next';

import { droppedField } from '../composables/use-field-binding';
import { resizeEstimate } from '../engine/detail-edit';
import { numberFormats } from '../engine/formats';
import { PX_PER_MM } from '../engine/grid';
import { autoFitSizes } from '../engine/layout';
import { mm, percent } from '../engine/print-diagnostics';
import { requiredValue } from '../engine/required-value';
import ContextMenu from './sys-report-context-menu.vue';

const props = defineProps<{
  canvas: HTMLElement;
  geometry?: DetailGeometry;
  edit: ReturnType<typeof editableDetail>;
  sheet: ReportSheet;
  info: Diagnostics;
  zoom: number;
  revision: number;
  labels: Record<string, string>;
}>();
const emit = defineEmits<{
  change: [action: DetailChange];
  close: [];
  more: [];
  history: [redo: boolean];
  clearDrop: [];
}>();
const fields = computed(() => props.edit.request.fields);
const start = computed(
  () => props.edit.range.startColumn + Number(props.edit.request.serial),
);
const zoom = computed(() => props.zoom / 100);
const box = computed(() => {
  const g = props.geometry;
  if (!g || g.cols.length !== fields.value.length) return undefined;
  const y = g.top * zoom.value;
  const bottom = g.bottom * zoom.value;
  const header = g.header * zoom.value;
  const above = y >= header + 22;
  if (bottom <= header || y >= props.canvas.clientHeight) return undefined;
  return {
    y,
    bottom,
    left: g.origin * zoom.value,
    header,
    handle: above ? y - 21 : bottom + 1,
    top: above ? y - 21 : y,
    height: bottom - y + 21,
    cols: g.cols.map((c) => ({
      x: c.left * zoom.value,
      w: c.width * zoom.value,
    })),
  };
});
const available = computed(() =>
  props.edit.dataset.fields
    .filter((f) => !props.edit.columns.has(f.sysReportDatasetFieldId))
    .map((f) => ({
      label: `${f.fieldName} · ${f.fieldCode}`,
      value: f.sysReportDatasetFieldId,
    })),
);
function name(index: number) {
  const item = fields.value[index];
  return item?.title ?? (item ? (props.labels[item.id] ?? '') : '');
}
const menu = ref<{ x: number; y: number }>();
const index = ref(0);
const menuItems = computed<MenuEntry[]>(() => [
  {
    key: 'title',
    label: $t('designer.changeHeader'),
    disabled: !props.edit.request.headers,
    shortcut: 'F2',
  },
  {
    key: 'replace',
    label: $t('designer.changeBinding'),
    disabled: available.value.length === 0,
  },
  {
    key: 'left',
    label: $t('designer.moveLeft'),
    disabled: !index.value,
    shortcut: 'Alt + ←',
    separator: true,
  },
  {
    key: 'right',
    label: $t('designer.moveRight'),
    disabled: index.value === fields.value.length - 1,
    shortcut: 'Alt + →',
  },
  { key: 'width', label: $t('designer.setColumnWidthLabel'), separator: true },
  { key: 'auto', label: $t('designer.fitColumnWidth') },
  { key: 'format', label: $t('designer.numberFormat') },
  { key: 'align', label: $t('designer.alignmentLabel') },
  {
    key: 'remove',
    label: $t('designer.removeFromDetails'),
    disabled: fields.value.length === 1,
    separator: true,
    danger: true,
  },
]);
function openMenu(x: number, y: number, i: number) {
  index.value = i;
  menu.value = { x, y };
}
const dialog = ref('');
const value = ref('');
const width = ref<null | number>(null);
const dialogTitle = computed(() =>
  dialog.value === 'insert'
    ? $t('designer.addDetailField')
    : menuItems.value.find((x) => x.key === dialog.value)?.label,
);
const alignOptions = [
  { label: $t('designer.alignLeft'), value: 'left' },
  { label: $t('designer.center'), value: 'center' },
  { label: $t('designer.alignRight'), value: 'right' },
];
const formatOptions = numberFormats.filter((f) => f.value !== 'custom');
function choose(key: string, i = index.value) {
  index.value = i;
  if (key === 'left' || key === 'right') {
    const to = i + (key === 'left' ? -1 : 1);
    if (fields.value[to]) emit('change', { type: 'move', index: i, to });
    return;
  }
  if (key === 'remove') return emit('change', { type: 'remove', index: i });
  if (key === 'auto') return autoFit(i);
  if (key === 'title' && !props.edit.request.headers) return;
  const style = requiredValue(
    props.edit.columns.get(requiredValue(fields.value[i]).id),
  ).data.style;
  value.value = (() => {
    if (key === 'title') {
      return name(i);
    }
    if (key === 'format') {
      return style.format ?? '';
    }
    if (key === 'align') {
      return style.align;
    }
    return available.value[0]?.value ?? '';
  })();
  width.value = props.info.widths[start.value + i] ?? null;
  dialog.value = key;
}
function confirm() {
  const i = index.value;
  const v = value.value;
  switch (dialog.value) {
    case 'title': {
      if (!v.trim()) {
        message.warning($t('designer.enterAHeader'));
        return;
      }
      emit('change', { type: 'title', index: i, value: v });
      break;
    }
    case 'replace': {
      emit('change', { type: 'replace', index: i, fieldId: v });
      break;
    }
    case 'insert': {
      emit('change', {
        type: 'insert',
        index: fields.value.length,
        fieldId: v,
        datasetId: props.edit.request.datasetId,
      });
      break;
    }
    case 'align': {
      if (v === 'left' || v === 'right' || v === 'center')
        emit('change', { type: 'style', index: i, style: { align: v } });
      break;
    }
    case 'format': {
      emit('change', { type: 'style', index: i, style: { format: v } });
      break;
    }
    case 'width': {
      if (
        width.value === null ||
        width.value === undefined ||
        width.value < 2 ||
        width.value > 500
      ) {
        message.warning($t('designer.enterAWidthFrom2To500'));
        return;
      }
      emit('change', { type: 'width', index: i, width: width.value });
      break;
    }
  }
  dialog.value = '';
}
function autoFit(i: number) {
  const column = start.value + i;
  const { range } = props.edit;
  try {
    const sheet = {
      ...props.sheet,
      cells: props.sheet.cells.filter(
        (c) =>
          c.row >= range.startRow &&
          c.row <= range.endRow &&
          c.column === column,
      ),
    };
    const result = autoFitSizes(
      sheet,
      { ...range, startColumn: column, endColumn: column },
      false,
      undefined,
      props.labels,
    );
    emit('change', {
      type: 'width',
      index: i,
      width: requiredValue(result[column]),
    });
  } catch (error) {
    message.error(
      error instanceof Error
        ? error.message
        : $t('designer.couldNotFitColumnWidth'),
    );
  }
}
const insertion = ref<number>();
const guide = ref<{ x: number; label: string }>();
const detailWidth = computed(() =>
  props.info.widths
    .slice(props.edit.range.startColumn, props.edit.range.endColumn + 1)
    .reduce((a, b) => a + b, 0),
);
let controller: AbortController | undefined;
function cancel() {
  controller?.abort();
  controller = undefined;
  guide.value = undefined;
  insertion.value = undefined;
}
function position(e: MouseEvent) {
  const rect = props.canvas.getBoundingClientRect();
  return { x: e.clientX - rect.left, y: e.clientY - rect.top };
}
function target(e: MouseEvent, near = false) {
  const b = box.value;
  if (!b) return;
  const { x, y } = position(e);
  const first = requiredValue(b.cols[0]);
  const last = requiredValue(b.cols.at(-1));
  if (
    x < b.left ||
    x < first.x - 6 ||
    x > last.x + last.w + 6 ||
    y < b.top ||
    y > b.top + b.height
  )
    return;
  const idx = b.cols.findIndex((c) => x < c.x + c.w / 2);
  const col = idx === -1 ? last.x + last.w : requiredValue(b.cols[idx]).x;
  if (near && Math.abs(col - x) > 6) return;
  return { col, i: idx === -1 ? b.cols.length : idx };
}
function drag(e: PointerEvent, i: number, resize = false) {
  if (e.button !== 0 || !box.value) return;
  cancel();
  const item = e.currentTarget as HTMLElement;
  item.focus({ preventScroll: true });
  controller = new AbortController();
  const { signal } = controller;
  const col = start.value + i;
  const original = requiredValue(props.info.widths[col]);
  const right =
    requiredValue(box.value.cols[i]).x + requiredValue(box.value.cols[i]).w;
  let change: DetailChange | undefined;
  const move = (event: PointerEvent) => {
    if (event.pointerId !== e.pointerId) return;
    const dx = event.clientX - e.clientX;
    change = undefined;
    guide.value = undefined;
    if (Math.abs(dx) < 3) return;
    if (resize) {
      const w =
        Math.round(
          Math.max(2, Math.min(500, original + dx / zoom.value / PX_PER_MM)) *
            100,
        ) / 100;
      const estimate = resizeEstimate(
        props.sheet,
        props.info,
        col,
        w,
        detailWidth.value,
      );
      const note = (() => {
        if (estimate.split) {
          return $t('designer.horizontalPageBreak');
        }
        if (estimate.shrunk) {
          return $t('designer.exceedsPaperWidth');
        }
        return '';
      })();
      guide.value = {
        x: right + (w - original) * PX_PER_MM * zoom.value,
        label: $t('designer.detailScale', [
          mm(original),
          mm(w),
          mm(estimate.detail),
          percent(estimate.scale),
          note,
        ]),
      };
      change = { type: 'width', index: i, width: w };
    } else {
      const to = target(event);
      if (!to) return;
      const n = to.i > i ? to.i - 1 : to.i;
      if (n === i) return;
      guide.value = {
        x: to.col,
        label: $t('designer.moveTo', [name(i), n + 1]),
      };
      change = { type: 'move', index: i, to: n };
    }
  };
  window.addEventListener('pointermove', move, { signal });
  window.addEventListener(
    'pointerup',
    (event) => {
      if (event.pointerId !== e.pointerId) return;
      move(event);
      cancel();
      if (change) emit('change', change);
    },
    { signal },
  );
  window.addEventListener('pointercancel', cancel, { signal });
  window.addEventListener('blur', cancel, { signal });
}
function over(e: DragEvent) {
  const data = e.dataTransfer;
  if (!data?.types.includes('application/x-report-field')) return;
  const at = target(e, true);
  insertion.value = at?.col;
  if (!at) return;
  emit('clearDrop');
  e.stopPropagation();
  e.preventDefault();
  data.dropEffect = 'copy';
  if (e.type === 'drop') {
    cancel();
    try {
      emit('change', {
        type: 'insert',
        index: at.i,
        ...droppedField(data.getData('application/x-report-field')),
      });
    } catch {
      message.error($t('designer.invalidDroppedField'));
    }
  }
}
function canvasHit(e: MouseEvent) {
  if ((e.target as Element)?.closest('.field-handles')) return;
  const b = box.value;
  const { x, y } = position(e);
  const i =
    b && y >= b.y && y < b.bottom
      ? b.cols.findIndex((c) => x >= c.x && x < c.x + c.w)
      : -1;
  if (i < 0) {
    if (e.type === 'pointerdown') emit('close');
    return;
  }
  if (e.button === 2 || e.type === 'contextmenu') {
    e.stopPropagation();
    e.preventDefault();
    if (e.type === 'contextmenu') openMenu(e.clientX, e.clientY, i);
  }
}
function keys(e: KeyboardEvent) {
  if (
    menu.value ||
    dialog.value ||
    e.isComposing ||
    (e.target instanceof Element &&
      e.target.closest('[role="dialog"],input,textarea,[contenteditable=true]'))
  )
    return;
  const key = e.key;
  const field =
    e.target instanceof Element
      ? e.target.closest<HTMLElement>('[data-field-index]')
      : null;
  if (key === 'Escape' && controller) cancel();
  else if (
    controller &&
    (e.ctrlKey || e.metaKey || e.altKey || key === 'F2' || key === 'Enter')
  )
    cancel();
  else if (
    key === 'Escape' &&
    (field ||
      document.activeElement === document.body ||
      props.canvas.contains(document.activeElement))
  )
    emit('close');
  else if (field) {
    const i = Number(field.dataset.fieldIndex);
    if (key === 'F2') choose('title', i);
    else if (e.altKey && ['ArrowLeft', 'ArrowRight'].includes(key))
      choose(key === 'ArrowLeft' ? 'left' : 'right', i);
    else if ((e.ctrlKey || e.metaKey) && ['y', 'z'].includes(key.toLowerCase()))
      emit('history', e.shiftKey || key.toLowerCase() === 'y');
    else if (key === 'Enter' || (key === 'F10' && e.shiftKey)) {
      const rect = field.getBoundingClientRect();
      openMenu(rect.left, rect.bottom, i);
    } else return;
  } else return;
  e.preventDefault();
  e.stopImmediatePropagation();
}
const scope = new AbortController();
onMounted(() => {
  const opts = { capture: true, signal: scope.signal };
  for (const type of ['pointerdown', 'mousedown', 'contextmenu'] as const)
    props.canvas.addEventListener(type, canvasHit, opts);
  props.canvas.addEventListener('dragover', over, opts);
  props.canvas.addEventListener('drop', over, opts);
  props.canvas.addEventListener(
    'dragleave',
    (e) => {
      if (!props.canvas.contains(e.relatedTarget as Node | null))
        insertion.value = undefined;
    },
    opts,
  );
  window.addEventListener('dragend', cancel, opts);
  window.addEventListener('keydown', keys, opts);
});
watch(
  () => [props.zoom, props.revision],
  () => {
    cancel();
    dialog.value = '';
    menu.value = undefined;
  },
);
onBeforeUnmount(() => {
  scope.abort();
  cancel();
});
</script>

<template>
  <div class="detail-tools" @keydown.esc.stop.prevent="emit('close')">
    <strong :title="edit.dataset.datasetName">
      {{ $t('designer.detailPrefix') }} {{ edit.dataset.datasetName }}
    </strong>
    <Button
      size="small"
      type="text"
      :disabled="!available.length"
      :title="
        available.length
          ? $t('designer.appendField')
          : $t('designer.allFieldsInUse')
      "
      @click="choose('insert', 0)"
    >
      <IconifyIcon icon="lucide:plus" />{{ $t('designer.addField') }}
    </Button>
    <Button size="small" type="text" @click="emit('change', { type: 'fit' })">
      {{ $t('designer.fitToWidth') }}
    </Button>
    <Button size="small" type="text" @click="emit('more')">
      {{ $t('designer.more') }}
    </Button>
    <span>{{ mm(detailWidth) }}</span>
    <Button size="small" @click="emit('close')">
      {{ $t('designer.done') }}
    </Button>
  </div>
  <Teleport :to="canvas">
    <div
      v-if="box"
      class="field-handles"
      :style="{ clipPath: `inset(${box.header}px 0 0 ${box.left}px)` }"
    >
      <template v-for="(c, i) in box.cols" :key="fields[i]!.id">
        <button
          class="field-grab"
          type="button"
          :title="$t('designer.dragField', [name(i)])"
          :aria-label="$t('designer.moveField', [name(i)])"
          :data-field-index="i"
          :style="{
            left: `${c.x}px`,
            top: `${box.handle}px`,
            width: `${c.w}px`,
          }"
          @pointerdown.prevent="drag($event, i)"
          @contextmenu.prevent.stop="
            openMenu($event.clientX, $event.clientY, i)
          "
          @dblclick="choose('title', i)"
        >
          <IconifyIcon icon="lucide:grip-horizontal" />
        </button>
        <button
          class="field-resize"
          type="button"
          :title="$t('designer.resizeColumnDoubleClickToFit')"
          :aria-label="$t('designer.resizeColumn', [name(i)])"
          :data-field-index="i"
          :style="{
            left: `${c.x + c.w - 4}px`,
            top: `${box.top}px`,
            height: `${box.height}px`,
          }"
          @pointerdown.prevent="drag($event, i, true)"
          @contextmenu.prevent.stop="
            openMenu($event.clientX, $event.clientY, i)
          "
          @dblclick="autoFit(i)"
        ></button>
      </template>
      <div
        v-if="guide || insertion !== undefined"
        class="field-line"
        :style="{
          left: `${guide?.x ?? insertion}px`,
          top: `${box.top}px`,
          height: `${box.height}px`,
        }"
      ></div>
      <div
        v-if="guide || insertion !== undefined"
        class="field-hint"
        :style="{
          left: `${Math.max(box.left + 4, Math.min((guide?.x ?? insertion ?? 0) - 90, canvas.clientWidth - 315))}px`,
          top: `${box.top > box.header + 40 ? box.top - 35 : box.bottom + 24}px`,
        }"
      >
        {{ guide?.label ?? $t('designer.insertFieldHere') }}
      </div>
    </div>
  </Teleport>
  <ContextMenu
    v-if="menu"
    :items="menuItems"
    :x="menu.x"
    :y="menu.y"
    @choose="choose"
    @close="menu = undefined"
  />
  <Modal
    :open="!!dialog"
    :width="380"
    :title="dialogTitle"
    :ok-text="$t('designer.confirm')"
    :cancel-text="$t('designer.cancel')"
    @ok="confirm"
    @cancel="dialog = ''"
  >
    <label class="field-setting">
      <span>
        {{ dialog === 'insert' ? $t('designer.appendToDetails') : name(index)
        }}{{ dialog === 'width' ? $t('designer.columnWidthMm') : '' }}
      </span>
      <Input
        v-if="dialog === 'title'"
        v-model:value="value"
        autofocus
        @press-enter="confirm"
      />
      <InputNumber
        v-else-if="dialog === 'width'"
        v-model:value="width"
        :min="2"
        :max="500"
        :precision="2"
        @press-enter="confirm"
      />
      <Select
        v-else
        v-model:value="value"
        :options="
          dialog === 'format'
            ? formatOptions
            : dialog === 'align'
              ? alignOptions
              : available
        "
      />
    </label>
  </Modal>
</template>
<style scoped>
.detail-tools {
  height: 32px;
  flex-shrink: 0;
  padding: 0 6px;
  display: flex;
  align-items: center;
  gap: 5px;
  border-bottom: 1px solid hsl(var(--border));
  background: hsl(var(--accent));
  font-size: 12px;
}
.detail-tools strong {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin-right: auto;
}
.detail-tools span {
  font-variant-numeric: tabular-nums;
  color: hsl(var(--muted-foreground));
}
.detail-tools :deep(button) {
  font-size: 12px;
}
.detail-tools :deep(svg) {
  width: 14px;
  height: 14px;
}
.field-handles {
  position: absolute;
  inset: 0;
  pointer-events: none;
  z-index: 18;
  overflow: hidden;
}
.field-handles button {
  position: absolute;
  pointer-events: auto;
  touch-action: none;
  user-select: none;
  padding: 0;
  border: 0;
}
.field-grab {
  cursor: grab;
  display: grid;
  place-items: center;
  overflow: hidden;
  height: 21px;
  background: hsl(var(--accent));
  color: hsl(var(--primary));
  box-shadow:
    inset 0 1px hsl(var(--border)),
    inset 0 -1px hsl(var(--primary));
}
.field-grab:active {
  cursor: grabbing;
}
.field-grab:hover,
.field-grab:focus-visible,
.field-hint {
  background: hsl(var(--primary));
  color: hsl(var(--primary-foreground));
}
.field-grab :deep(svg) {
  width: 15px;
  height: 15px;
}
.field-resize {
  cursor: col-resize;
  width: 8px;
  z-index: 1;
  background: transparent;
}
.field-resize::after {
  content: '';
  display: block;
  width: 1px;
  height: 100%;
  margin: auto;
  background: hsl(var(--primary) / 40%);
}
.field-resize:hover::after,
.field-resize:focus-visible::after {
  width: 3px;
  background: hsl(var(--primary));
}
.field-line {
  position: absolute;
  width: 3px;
  background: hsl(var(--primary));
  z-index: 2;
}
.field-hint {
  position: absolute;
  font-size: 12px;
  line-height: 18px;
  padding: 5px 8px;
  border-radius: 4px;
  z-index: 3;
  max-width: min(100%, 360px);
}
.field-setting {
  display: grid;
  gap: 9px;
  padding: 10px 0;
}
.field-setting :deep(.ant-input-number) {
  width: 100%;
}
</style>
