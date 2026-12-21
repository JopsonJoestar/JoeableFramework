<script setup lang="ts">
import type {
  LayoutItem,
  LayoutPage,
  ReportCell,
  ReportDraftPreviewResult,
} from '../../../../api/designer/sys-report/model';

import { computed, useId } from 'vue';

import { $t } from '@joeable/core/locales';

import { fontStack } from '../engine/fonts';
import {
  borders,
  borderSides,
  borderWidths,
  decoration,
  pageBorders,
} from '../engine/style';
const props = defineProps<{
  report: ReportDraftPreviewResult & { runId?: string };
  page: LayoutPage;
  images: Record<string, string>;
  number: number;
  total: number;
  activeKeys?: string[];
}>();
const emit = defineEmits<{ activate: [elementId: string] }>();
const sheet = computed(() => {
  const value = props.report.sheets.find(
    (s) => s.sysReportSheetId === props.page.sheetId,
  );
  if (!value) throw new Error($t('designer.paginationRefersToAMissingSheet'));
  return value;
});
const cells = computed(() => new Map(sheet.value.cells.map((c) => [c.id, c])));
const layers = computed(
  () => new Map(sheet.value.layers.map((l) => [l.id, l])),
);
const edges = computed(() => pageBorders(props.page, cells.value));
const instance = useId();
const clipId = (id: string) =>
  `clip-${props.report.runId ?? instance}-${props.number}-${id}`;
const px = (pt: number) => ((pt * 25.4) / 72) * props.page.scale;
function textX(item: LayoutItem, cell?: ReportCell) {
  if (cell?.style.align === 'right') return item.x + item.width - 0.7;
  if (cell?.style.align === 'center') return item.x + item.width / 2;
  return item.x + 0.7;
}
function textY(item: LayoutItem, cell?: ReportCell) {
  const size = px(cell?.style.fontSize ?? 10.5);
  const total = size * 1.3 * item.lines.length;
  let top = item.y + (item.height - total) / 2;
  if (cell?.style.verticalAlign === 'top') top = item.y + 0.7;
  if (cell?.style.verticalAlign === 'bottom')
    top = item.y + item.height - total - 0.4;
  return top + size;
}
function diagonalLine(id: string) {
  const style = cells.value.get(id)?.style;
  const edges = style ? borders(style) : {};
  const line = borderSides.map((side) => edges[side]).find(Boolean) ?? {
    style: 'thin' as const,
    color: style?.color ?? '#1f2937',
  };
  const mm = (25.4 / 72) * props.page.scale;
  return {
    color: line.color,
    width: borderWidths[line.style] * mm,
    dash: (() => {
      if (line.style === 'dashed') {
        return `${3 * mm} ${2 * mm}`;
      }
      if (line.style === 'dotted') {
        return `${mm} ${2 * mm}`;
      }
      return undefined;
    })(),
  };
}
const margin = (pattern: string) =>
  (pattern ?? '')
    .replaceAll('{page}', String(props.number))
    .replaceAll('{pages}', String(props.total));
</script>
<template>
  <svg
    xmlns="http://www.w3.org/2000/svg"
    :viewBox="`0 0 ${page.width} ${page.height}`"
    :style="{
      width: `${page.width}mm`,
      height: `${page.height}mm`,
      fontSynthesis: 'weight style',
    }"
    class="report-paper"
    role="img"
    :aria-label="$t('designer.pageTitle', [report.reportName, number])"
  >
    <rect width="100%" height="100%" fill="white" />
    <image
      v-if="
        sheet.print.backgroundFileId &&
        sheet.print.printBackgroundImage !== false
      "
      :href="images[sheet.print.backgroundFileId]"
      width="100%"
      height="100%"
      preserveAspectRatio="none"
    />
    <template v-for="item in page.items" :key="`background-${item.elementId}`">
      <rect
        v-if="cells.has(item.elementId)"
        :x="item.x"
        :y="item.y"
        :width="item.width"
        :height="item.height"
        :fill="cells.get(item.elementId)?.style.background ?? '#fff'"
      />
    </template>
    <g aria-hidden="true">
      <line
        v-for="edge in edges"
        :key="edge.key"
        :x1="edge.x1"
        :y1="edge.y1"
        :x2="edge.x2"
        :y2="edge.y2"
        :stroke="edge.color"
        :stroke-width="edge.width"
        :stroke-dasharray="edge.dash"
      />
    </g>
    <g
      v-for="item in page.items"
      :key="item.elementId"
      :tabindex="
        activeKeys?.includes(item.elementId.split(':')[0]!) ? 0 : undefined
      "
      :role="
        activeKeys?.includes(item.elementId.split(':')[0]!) ? 'link' : undefined
      "
      :aria-label="
        activeKeys?.includes(item.elementId.split(':')[0]!)
          ? $t('designer.openReportLink')
          : undefined
      "
      @dblclick="emit('activate', item.elementId)"
      @keydown.enter.prevent="emit('activate', item.elementId)"
    >
      <clipPath :id="clipId(item.elementId)">
        <rect
          :x="item.x"
          :y="item.y"
          :width="item.width"
          :height="item.height"
        />
      </clipPath>
      <rect
        v-if="layers.get(item.elementId)?.type === 'BARCODE'"
        :x="item.x"
        :y="item.y"
        :width="item.width"
        :height="item.height"
        fill="white"
      />
      <template
        v-if="
          cells.has(item.elementId) ||
          layers.get(item.elementId)?.type === 'TEXT'
        "
      >
        <rect
          v-if="!cells.has(item.elementId)"
          :x="item.x"
          :y="item.y"
          :width="item.width"
          :height="item.height"
          fill="white"
        />

        <g
          v-if="cells.get(item.elementId)?.diagonal"
          :clip-path="`url(#${clipId(item.elementId)})`"
        >
          <line
            :x1="item.x"
            :x2="item.x + item.width"
            :y1="
              item.y +
              (cells.get(item.elementId)?.diagonal?.direction === 'UP'
                ? item.height
                : 0)
            "
            :y2="
              item.y +
              (cells.get(item.elementId)?.diagonal?.direction === 'UP'
                ? 0
                : item.height)
            "
            :stroke="diagonalLine(item.elementId).color"
            :stroke-width="diagonalLine(item.elementId).width"
            :stroke-dasharray="diagonalLine(item.elementId).dash"
          />
          <text
            v-for="(label, index) in [
              cells.get(item.elementId)?.diagonal?.first,
              cells.get(item.elementId)?.diagonal?.second,
            ]"
            :key="index"
            :x="
              item.x +
              ((index === 0) ===
              (cells.get(item.elementId)?.diagonal?.direction === 'DOWN')
                ? item.width - 0.7
                : 0.7)
            "
            :y="
              index === 0
                ? item.y +
                  px(cells.get(item.elementId)?.style.fontSize ?? 10.5) +
                  0.7
                : item.y + item.height - 0.7
            "
            :text-anchor="
              (index === 0) ===
              (cells.get(item.elementId)?.diagonal?.direction === 'DOWN')
                ? 'end'
                : 'start'
            "
            :font-family="
              fontStack(cells.get(item.elementId)?.style.fontFamily)
            "
            :font-size="px(cells.get(item.elementId)?.style.fontSize ?? 10.5)"
            :font-weight="cells.get(item.elementId)?.style.bold ? 700 : 400"
            :font-style="
              cells.get(item.elementId)?.style.italic ? 'italic' : 'normal'
            "
            :fill="cells.get(item.elementId)?.style.color"
          >
            {{ label }}
          </text>
        </g>
        <text
          v-else
          :x="textX(item, cells.get(item.elementId))"
          :y="textY(item, cells.get(item.elementId))"
          :font-size="px(cells.get(item.elementId)?.style.fontSize ?? 10.5)"
          :font-weight="cells.get(item.elementId)?.style.bold ? 700 : 400"
          :font-style="
            cells.get(item.elementId)?.style.italic ? 'italic' : 'normal'
          "
          :text-decoration="decoration(cells.get(item.elementId)?.style)"
          :clip-path="`url(#${clipId(item.elementId)})`"
          :text-anchor="
            cells.get(item.elementId)?.style.align === 'center'
              ? 'middle'
              : cells.get(item.elementId)?.style.align === 'right'
                ? 'end'
                : 'start'
          "
          :fill="cells.get(item.elementId)?.style.color ?? '#1f2937'"
          :font-family="fontStack(cells.get(item.elementId)?.style.fontFamily)"
          font-kerning="none"
          style="font-variant-ligatures: none"
          xml:space="preserve"
        >
          <tspan
            v-for="(line, i) in item.lines"
            :key="i"
            :x="textX(item, cells.get(item.elementId))"
            :dy="
              i
                ? px(cells.get(item.elementId)?.style.fontSize ?? 10.5) * 1.3
                : 0
            "
          >
            {{ line }}
          </tspan>
        </text>
      </template>
      <image
        v-else
        :x="item.x"
        :y="item.y"
        :width="item.width"
        :height="item.height"
        :preserveAspectRatio="
          layers.get(item.elementId)?.type === 'BARCODE' &&
          layers.get(item.elementId)?.barcodeFormat === 'QR_CODE'
            ? 'xMidYMid meet'
            : layers.get(item.elementId)?.type === 'IMAGE'
              ? layers.get(item.elementId)?.imageFit === 'STRETCH'
                ? 'none'
                : layers.get(item.elementId)?.imageFit === 'COVER'
                  ? 'xMidYMid slice'
                  : 'xMidYMid meet'
              : 'none'
        "
        :clip-path="`url(#${clipId(item.elementId)})`"
        :href="
          item.image ??
          layers.get(item.elementId)?.image ??
          images[layers.get(item.elementId)?.fileId ?? '']
        "
      />
    </g>
    <text
      :x="page.width / 2"
      :y="sheet.print.marginTop / 2 + 1"
      :font-family="fontStack()"
      font-size="3.175"
      text-anchor="middle"
      fill="#374151"
    >
      {{ margin(sheet.print.header) }}
    </text>
    <text
      :x="page.width / 2"
      :y="page.height - sheet.print.marginBottom / 2 + 1"
      :font-family="fontStack()"
      font-size="3.175"
      text-anchor="middle"
      fill="#374151"
    >
      {{ margin(sheet.print.footer) }}
    </text>
  </svg>
</template>
<style scoped>
.report-paper {
  display: block;
  flex-shrink: 0;
  background: white;
  box-shadow: 0 2px 14px #0002;
}
</style>
