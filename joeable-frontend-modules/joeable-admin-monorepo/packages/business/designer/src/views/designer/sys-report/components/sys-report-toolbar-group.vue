<script setup lang="ts">
import type {
  BorderLine,
  CellStyle,
  ReportFontInfo,
} from '../../../../api/designer/sys-report/model';
import type { BorderPreset } from '../engine/commands';
import type { GwSheetAction, GwSheetState } from '../engine/gwsheet';

import { computed, ref, useId, watch } from 'vue';

import { IconifyIcon } from '@vben/icons';

import { $t } from '@joeable/core/locales';
import {
  AutoComplete,
  Button,
  InputNumber,
  message,
  Popover,
  Select,
} from 'antdv-next';

import {
  adjustDecimals,
  numberFormats as formats,
  numberFormatState,
} from '../engine/formats';
import ColorPicker from './sys-report-color-picker.vue';
const props = defineProps<{
  group: string;
  fonts: ReportFontInfo[];
  lastColors: { color: string; background: string };
  recentColors: string[];
  state: GwSheetState;
  canUndo: boolean;
  canRedo: boolean;
}>();
const emit = defineEmits<{
  command: [action: GwSheetAction];
  format: [];
}>();
const controlId = useId();
const line = ref<BorderLine>({ style: 'thin', color: '#1f2937' });
const opened = ref({
  alignment: false,
  border: false,
});
watch(
  () => props.state.range,
  () => {
    opened.value = {
      alignment: false,
      border: false,
    };
  },
);
const styleButtons = [
  { key: 'bold', label: $t('designer.boldCtrlB'), icon: 'bold' },
  { key: 'italic', label: $t('designer.italicCtrlI'), icon: 'italic' },
  { key: 'underline', label: $t('designer.underlineCtrlU'), icon: 'underline' },
  { key: 'strike', label: $t('designer.strikethrough'), icon: 'strikethrough' },
] as const;
const presets: Array<{ key: BorderPreset; label: string }> = [
  { key: 'none', label: $t('designer.noBorders') },
  { key: 'all', label: $t('designer.allBorders') },
  { key: 'outside', label: $t('designer.outsideBorders') },
  { key: 'inside', label: $t('designer.insideBorders') },
  { key: 'top', label: $t('designer.topBorder') },
  { key: 'bottom', label: $t('designer.bottomBorder') },
  { key: 'left', label: $t('designer.leftBorder') },
  { key: 'right', label: $t('designer.rightBorder') },
];
const fontOptions = computed(() =>
  ['中文', '英文']
    .map((category) => ({
      label:
        category === '英文' ? $t('designer.latin') : $t('designer.chinese'),
      options: props.fonts
        .filter(
          (f) =>
            (f.category === '兼容字体' ? '中文' : f.category) === category &&
            (f.available || f.family === props.state.style.fontFamily),
        )
        .map((f) => ({
          value: f.family,
          label: f.label,
          searchLabel: `${f.label} ${f.family}`,
          disabled: !f.available,
          title: f.available ? f.label : `${f.label}：${f.error}`,
        })),
    }))
    .filter((g) => g.options.length),
);
const sizes = [
  7.5, 8, 9, 10, 10.5, 11, 12, 14, 15, 16, 18, 20, 22, 24, 26, 28, 32, 36, 42,
  48, 54, 72,
].map((v) => ({ value: String(v) }));
const lastSize = ref<number>();
const sizeDraft = ref('');
watch(
  () => [props.state.style.fontSize, props.state.mixed.includes('fontSize')],
  () => {
    sizeDraft.value = props.state.mixed.includes('fontSize')
      ? ''
      : String(props.state.style.fontSize);
    lastSize.value = props.state.mixed.includes('fontSize')
      ? undefined
      : props.state.style.fontSize;
  },
  { immediate: true },
);
function applySize(value = sizeDraft.value) {
  const size = Number(value);
  if (!value.trim()) return;
  if (!Number.isFinite(size) || size < 5 || size > 100) {
    message.warning($t('designer.useAFontSizeOf5100'));
    sizeDraft.value =
      lastSize.value === undefined ? '' : String(lastSize.value);
    return;
  }
  sizeDraft.value = String(size);
  if (size !== lastSize.value) {
    lastSize.value = size;
    patch({ fontSize: size });
  }
}
const formatState = computed(() => numberFormatState(props.state.style.format));
const decimalEditable = computed(
  () =>
    !props.state.mixed.includes('format') &&
    formatState.value.decimals !== undefined,
);
const decimalValue = computed(() =>
  props.state.mixed.includes('format') ? undefined : formatState.value.decimals,
);
function setDecimals(value: null | number) {
  if (
    value === null ||
    !Number.isInteger(value) ||
    value < 0 ||
    value > 16 ||
    !decimalEditable.value
  )
    return;
  decimal(value - (formatState.value.decimals ?? 0));
}
function decimal(change: number) {
  try {
    patch({ format: adjustDecimals(props.state.style.format, change) });
  } catch (error) {
    message.warning(
      error instanceof Error ? error.message : $t('designer.useACustomFormat'),
    );
  }
}
function patch(value: Partial<CellStyle>) {
  emit('command', { type: 'style', patch: value });
}
function buttonState(key: keyof CellStyle) {
  return props.state.mixed.includes(key) ? 'mixed' : !!props.state.style[key];
}
</script>
<template>
  <div class="tool-group" :data-group="group">
    <template v-if="group === 'history'">
      <Button
        type="text"
        size="small"
        :title="$t('designer.undoCtrlZ')"
        :aria-label="$t('designer.undo')"
        :disabled="!canUndo"
        @click="emit('command', { type: 'undo' })"
      >
        <IconifyIcon icon="lucide:undo-2" />
      </Button>
      <Button
        type="text"
        size="small"
        :title="$t('designer.redoCtrlY')"
        :aria-label="$t('designer.redo')"
        :disabled="!canRedo"
        @click="emit('command', { type: 'redo' })"
      >
        <IconifyIcon icon="lucide:redo-2" />
      </Button>
    </template>
    <template v-if="group === 'clipboard'">
      <Button
        v-for="item in [
          { type: 'cut', icon: 'scissors', label: $t('designer.cutCtrlX') },
          { type: 'copy', icon: 'copy', label: $t('designer.copyCtrlC') },
          {
            type: 'paste',
            icon: 'clipboard-paste',
            label: $t('designer.pasteCtrlV'),
          },
        ] as const"
        :key="item.type"
        type="text"
        size="small"
        :title="item.label"
        :aria-label="item.label"
        @click="emit('command', { type: item.type })"
      >
        <IconifyIcon :icon="`lucide:${item.icon}`" />
      </Button>
      <Button
        type="text"
        size="small"
        :title="$t('designer.formatPainterHint')"
        :aria-label="$t('designer.formatPainter')"
        :aria-pressed="state.painting"
        :class="{ active: state.painting }"
        @click="emit('command', { type: 'paint-format' })"
      >
        <IconifyIcon icon="lucide:paintbrush" />
      </Button>
      <Button
        type="text"
        size="small"
        :title="$t('designer.clearFormat')"
        :aria-label="$t('designer.clearFormat')"
        @click="emit('command', { type: 'clear-format' })"
      >
        <IconifyIcon icon="lucide:remove-formatting" />
      </Button>
    </template>
    <template v-if="group === 'font'">
      <label :for="`${controlId}-font`" class="control-label">
        {{ $t('designer.font') }}
      </label>
      <label :for="`${controlId}-size`" class="control-label">
        {{ $t('designer.fontSize') }}
      </label>
      <Select
        size="small"
        :id="`${controlId}-font`"
        class="font-family"
        :aria-label="$t('designer.font')"
        :value="
          state.mixed.includes('fontFamily')
            ? undefined
            : state.style.fontFamily
        "
        :placeholder="$t('designer.mixedFonts')"
        show-search
        option-filter-prop="searchLabel"
        :options="fontOptions"
        :popup-match-select-width="240"
        @change="(value) => patch({ fontFamily: String(value) })"
      />
      <AutoComplete
        v-model:value="sizeDraft"
        size="small"
        :id="`${controlId}-size`"
        class="font-size"
        :aria-label="$t('designer.fontSize')"
        :options="sizes"
        :placeholder="$t('designer.mixedSizes')"
        :title="
          state.mixed.includes('fontSize')
            ? $t('designer.chooseASizeToApplyItTo')
            : `${sizeDraft} pt`
        "
        :popup-match-select-width="88"
        @select="(value) => applySize(String(value))"
        @blur="applySize()"
        @keydown.enter.prevent="applySize()"
      >
        <template #suffixIcon>
          <IconifyIcon icon="lucide:chevron-down" />
        </template>
      </AutoComplete>
    </template>
    <template v-if="group === 'text'">
      <Button
        v-for="item in styleButtons"
        :key="item.key"
        type="text"
        size="small"
        :title="item.label"
        :aria-label="item.label"
        :aria-pressed="buttonState(item.key)"
        :class="{
          active: buttonState(item.key) === true,
          mixed: buttonState(item.key) === 'mixed',
        }"
        @click="patch({ [item.key]: buttonState(item.key) !== true })"
      >
        <IconifyIcon :icon="`lucide:${item.icon}`" />
      </Button>
      <ColorPicker
        :label="$t('designer.textColor')"
        icon="baseline"
        :value="state.style.color"
        :last="lastColors.color"
        :recent="recentColors"
        :mixed="state.mixed.includes('color')"
        :selection="state.range"
        @select="(value) => patch({ color: value })"
      />
      <ColorPicker
        :label="$t('designer.fillColor')"
        icon="paint-bucket"
        :value="state.style.background"
        :last="lastColors.background"
        :recent="recentColors"
        :mixed="state.mixed.includes('background')"
        :selection="state.range"
        @select="(value) => patch({ background: value })"
      />
    </template>
    <template v-if="group === 'alignment'">
      <Popover
        v-model:open="opened.alignment"
        trigger="click"
        placement="bottomLeft"
      >
        <template #content>
          <div class="options">
            <Button
              v-for="item in [
                {
                  value: 'left',
                  label: $t('designer.alignLeft'),
                  icon: 'align-left',
                },
                {
                  value: 'center',
                  label: $t('designer.center'),
                  icon: 'align-center',
                },
                {
                  value: 'right',
                  label: $t('designer.alignRight'),
                  icon: 'align-right',
                },
              ] as const"
              :key="item.value"
              size="small"
              :aria-label="item.label"
              :title="item.label"
              :class="{
                active:
                  state.style.align === item.value &&
                  !state.mixed.includes('align'),
              }"
              @click="patch({ align: item.value })"
            >
              <IconifyIcon :icon="`lucide:${item.icon}`" />
            </Button>
          </div>
          <div class="options">
            <Button
              v-for="item in [
                { value: 'top', label: $t('designer.alignTop') },
                { value: 'middle', label: $t('designer.alignMiddle') },
                { value: 'bottom', label: $t('designer.alignBottom') },
              ] as const"
              :key="item.value"
              size="small"
              @click="patch({ verticalAlign: item.value })"
            >
              {{ item.label }}
            </Button>
          </div>
        </template>
        <Button
          type="text"
          size="small"
          :title="$t('designer.alignmentLabel')"
          :aria-label="$t('designer.alignmentLabel')"
        >
          <IconifyIcon :icon="`lucide:align-${state.style.align}`" />
        </Button>
      </Popover>
      <Button
        type="text"
        size="small"
        :title="$t('designer.wrapText')"
        :aria-label="$t('designer.wrapText')"
        :aria-pressed="
          state.mixed.includes('wrap') ? 'mixed' : state.style.wrap !== false
        "
        :class="{ active: state.style.wrap !== false }"
        @click="patch({ wrap: state.style.wrap === false })"
      >
        <IconifyIcon icon="lucide:wrap-text" />
      </Button>
      <Button
        type="text"
        size="small"
        :title="
          state.merged ? $t('designer.unmerge') : $t('designer.mergeCells')
        "
        :aria-label="
          state.merged ? $t('designer.unmerge') : $t('designer.mergeCells')
        "
        :class="{ active: state.merged }"
        @click="emit('command', { type: state.merged ? 'unmerge' : 'merge' })"
      >
        <IconifyIcon icon="lucide:table-cells-merge" />
      </Button>
      <Popover
        v-model:open="opened.border"
        trigger="click"
        placement="bottomLeft"
      >
        <template #content>
          <div class="border-options">
            <Button
              v-for="item in presets"
              :key="item.key"
              size="small"
              @click="
                emit('command', {
                  type: 'border',
                  preset: item.key,
                  line: { ...line },
                })
              "
            >
              {{ item.label }}
            </Button>
          </div>
          <label class="color-option">
            {{ $t('designer.lineStyle') }}
            <Select
              v-model:value="line.style"
              size="small"
              :aria-label="$t('designer.borderLineStyle')"
              :options="[
                { value: 'thin', label: $t('designer.thin') },
                { value: 'medium', label: $t('designer.medium') },
                { value: 'thick', label: $t('designer.thick') },
                { value: 'dashed', label: $t('designer.dashed') },
                { value: 'dotted', label: $t('designer.dotted') },
                { value: 'double', label: $t('designer.double') },
              ]"
            />
          </label>
          <label class="color-option">
            {{ $t('designer.borderColor') }}
            <input
              v-model="line.color"
              :aria-label="$t('designer.borderColor')"
              type="color"
            />
          </label>
        </template>
        <Button
          type="text"
          size="small"
          :title="$t('designer.borders')"
          :aria-label="$t('designer.borders')"
        >
          <IconifyIcon icon="lucide:grid-2x2" />
        </Button>
      </Popover>
    </template>
    <template v-if="group === 'format'">
      <Select
        size="small"
        :aria-label="$t('designer.numberFormat')"
        class="number-format"
        :value="state.mixed.includes('format') ? undefined : formatState.value"
        :placeholder="$t('designer.mixedFormats')"
        :options="formats"
        :popup-match-select-width="280"
        @change="
          (v) =>
            v === 'custom'
              ? emit('format')
              : patch({ format: String(v) || null })
        "
      >
        <template #optionRender="{ option }">
          <div class="format-option">
            <span>{{ option.data.label }}</span>
            <span>{{ option.data.example }}</span>
          </div>
        </template>
      </Select>
      <Button
        size="small"
        :disabled="!decimalEditable"
        :aria-label="$t('designer.decreaseDecimals')"
        :title="$t('designer.decreaseDecimalHint')"
        @click="decimal(-1)"
      >
        <IconifyIcon icon="lucide:minus" />
      </Button>
      <InputNumber
        class="decimal-places"
        size="small"
        :aria-label="$t('designer.decimalPlaces')"
        :title="
          decimalEditable
            ? $t('designer.decimalCountHint')
            : $t('designer.adjustThisInFormatSettings')
        "
        :value="decimalValue"
        :min="0"
        :max="16"
        :precision="0"
        :controls="false"
        :disabled="!decimalEditable"
        :placeholder="
          state.mixed.includes('format')
            ? $t('designer.multiple')
            : decimalValue === null
              ? $t('designer.auto')
              : '—'
        "
        :formatter="
          (v) =>
            v === '' || v === undefined ? '' : $t('designer.digitCount', [v])
        "
        :parser="(v) => Number(String(v).replace(/\s*(?:位|dp)$/, ''))"
        @change="(v) => setDecimals(v === null ? null : Number(v))"
      />
      <Button
        size="small"
        :disabled="!decimalEditable"
        :aria-label="$t('designer.increaseDecimals')"
        :title="$t('designer.increaseDecimalHint')"
        @click="decimal(1)"
      >
        <IconifyIcon icon="lucide:plus" />
      </Button>
      <Button
        size="small"
        :aria-label="$t('designer.formatSettings')"
        @click="emit('format')"
      >
        {{ $t('designer.format') }}
      </Button>
    </template>
    <template v-if="group === 'size'">
      <Button
        type="text"
        size="small"
        :title="$t('designer.measureStaticColumnTextWithoutQueryingData')"
        @click="emit('command', { type: 'auto-column-width' })"
      >
        {{ $t('designer.autoFitWidth') }}
      </Button>
      <Button
        type="text"
        size="small"
        :title="$t('designer.measureStaticRowTextWithoutQueryingData')"
        @click="emit('command', { type: 'auto-row-height' })"
      >
        {{ $t('designer.autoFitHeight') }}
      </Button>
    </template>
  </div>
</template>
<style scoped>
.control-label {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
}
.tool-group {
  display: flex;
  align-items: center;
  gap: 2px;
  padding: 0 7px;
  border-right: 1px solid hsl(var(--border, 220 13% 91%));
  flex-shrink: 0;
  height: 28px;
}
.tool-group :deep(button) {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 28px;
  padding: 4px;
  height: 28px;
  border-radius: 3px;
}
.tool-group :deep(svg) {
  width: 15px;
  height: 15px;
}
.active {
  background: hsl(var(--accent, 240 5% 96%)) !important;
  color: hsl(var(--primary, 212 100% 45%)) !important;
}
.mixed {
  border-bottom: 2px dotted currentColor;
}
.tool-group :deep(.font-family) {
  width: 150px;
}
.tool-group :deep(.font-size) {
  width: 96px;
}
.tool-group :deep(.number-format) {
  width: 112px;
}
.tool-group :deep(.decimal-places) {
  width: 64px;
}
.format-option {
  display: flex;
  justify-content: space-between;
  gap: 20px;
  white-space: nowrap;
}
.format-option span:last-child {
  color: #64748b;
  font-variant-numeric: tabular-nums;
}
.options {
  display: flex;
  gap: 6px;
  padding: 5px 0;
}
.color-option {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  font-size: 12px;
  padding: 5px 0;
}
.color-option input {
  width: 36px;
  height: 24px;
  border: 0;
  padding: 0;
  cursor: pointer;
}
.border-options {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 5px;
}
</style>
