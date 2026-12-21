<script setup lang="ts">
import type { EchartsUIType } from '@vben/plugins/echarts';

import type { AnalysisRow } from '#/api/analysis/shared/query/model';

import { ref, watch } from 'vue';

import { EchartsUI, useEcharts } from '@vben/plugins/echarts';

import { t, unitLabel } from './analysis-metrics';
const props = defineProps<{
  rows: AnalysisRow[];
  fields: string[];
  bars?: boolean;
}>();
const emit = defineEmits<{ point: [row: AnalysisRow, field: string] }>();
const chart = ref<EchartsUIType>();
const { renderEcharts, getChartInstance } = useEcharts(chart);
watch(
  [chart, () => props.rows, () => props.fields],
  async () => {
    if (!chart.value) return;
    await renderEcharts({
      tooltip: { trigger: 'axis', renderMode: 'richText' },
      legend: { type: 'scroll' },
      grid: { left: 6, right: 24, bottom: 10, top: 44, containLabel: true },
      xAxis: {
        type: 'category',
        data: props.rows.map((r) => r.label ?? ''),
        axisLabel: { hideOverlap: true },
      },
      yAxis: {
        type: 'value',
        name: props.rows[0] ? unitLabel(props.rows[0]) : '',
      },
      series: props.fields.map((field, index) => ({
        name: t(field),
        type: props.bars ? 'bar' : 'line',
        barMaxWidth: 36,
        symbolSize: 7,
        itemStyle: {
          color: ['#3984f5', '#f59b3d', '#25b490', '#e85364'][index],
        },
        data: props.rows.map((row) =>
          row.missingMeasure || row[field] === null || row[field] === undefined
            ? null
            : Number(row[field]),
        ),
      })),
    });
    const instance = getChartInstance();
    instance?.off('click');
    instance?.on('click', (point) => {
      const row = props.rows[point.dataIndex];
      const field = props.fields[point.seriesIndex ?? 0];
      if (row && field) emit('point', row, field);
    });
  },
  { flush: 'post' },
);
</script>
<template><EchartsUI ref="chart" height="258px" /></template>
