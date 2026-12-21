<script setup lang="ts">
import type { EchartsUIType } from '@vben/plugins/echarts';

import type { ReportRow } from '#/api/stock/shared/report/model';

import { ref, watch } from 'vue';

import { EchartsUI, useEcharts } from '@vben/plugins/echarts';

import { t } from '../stock-report-fields';
import { unit } from '../stock-report-filters';

const props = defineProps<{ row: ReportRow; labels: string[] }>();
const chart = ref<EchartsUIType>();
const { renderEcharts } = useEcharts(chart);
watch(
  [chart, () => props.row, () => props.labels],
  () => {
    if (chart.value)
      void renderEcharts({
        grid: { left: 12, right: 20, bottom: 10, top: 35, containLabel: true },
        tooltip: { trigger: 'axis', renderMode: 'richText' },
        xAxis: { type: 'category', data: props.labels },
        yAxis: { type: 'value', name: unit(props.row, 'stockQty') },
        series: [
          {
            type: 'bar',
            name: t('both'),
            barMaxWidth: 42,
            data: props.labels.map((_, i) => Number(props.row[`bucket${i}`])),
          },
        ],
      });
  },
  { flush: 'post' },
);
</script>
<template><EchartsUI ref="chart" height="175px" /></template>
