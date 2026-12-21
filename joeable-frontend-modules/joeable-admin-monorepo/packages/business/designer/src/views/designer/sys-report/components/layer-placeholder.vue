<script setup lang="ts">
import type {
  ReportDataset,
  ReportLayer,
} from '../../../../api/designer/sys-report/model';

import { computed } from 'vue';

import { IconifyIcon } from '@vben/icons';

import { $t } from '@joeable/core/locales';

import { layerInfo } from '../engine/object-commands';
const props = defineProps<{
  layer: ReportLayer;
  datasets: ReportDataset[];
  image?: string;
}>();
const info = computed(() => layerInfo(props.layer, props.datasets));
</script>
<template>
  <img
    v-if="image"
    :src="image"
    :alt="$t('designer.image')"
    draggable="false"
    :style="{
      objectFit:
        layer.imageFit === 'COVER'
          ? 'cover'
          : layer.imageFit === 'STRETCH'
            ? 'fill'
            : 'contain',
    }"
  />
  <span v-else-if="layer.type === 'TEXT' && !info.pending" class="text-box">{{
    layer.expression || layer.text
  }}</span>
  <div v-else class="placeholder" :class="{ pending: info.pending }">
    <span class="kind">
      <IconifyIcon :icon="`lucide:${info.icon}`" />
      <span>
        {{ info.title }}
      </span>
    </span>
    <strong v-if="info.pending">
      {{ $t('designer.needsSetup') }}
    </strong>
    <template v-else-if="layer.type === 'CHART'">
      <strong>
        {{ info.value }}
      </strong>
      <span class="category">
        {{ $t('designer.categoryCaption', [info.category]) }}
      </span>
      <small>{{ info.dataset }}</small>
    </template>
    <strong v-else-if="layer.type === 'BARCODE'">{{
      layer.expression || layer.text
    }}</strong>
  </div>
</template>
<style scoped>
img,
.text-box,
.placeholder {
  width: 100%;
  height: 100%;
  overflow: hidden;
  pointer-events: none;
}
.text-box,
.placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  text-align: center;
  padding: 3px;
}
.text-box {
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
.placeholder {
  flex-direction: column;
  gap: 4px;
  color: #475569;
}
.placeholder > * {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 100%;
}
.kind {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #1d4ed8;
  font-size: 12px;
}
.kind :deep(svg) {
  width: 18px;
  height: 18px;
}
strong {
  font-size: 14px;
  color: #172033;
}
small {
  font-size: 11px;
  color: #64748b;
}
.pending strong {
  color: #a16207;
}
@container (max-height: 112px) or (max-width: 115px) {
  .placeholder {
    flex-direction: row;
  }
  .kind span,
  .category,
  small {
    display: none;
  }
  strong {
    font-size: 12px;
  }
}
</style>
