import type { ReportDraftPreviewResult } from '../../../../api/designer/sys-report/model';

import * as echarts from 'echarts';

import { fontStack } from './fonts';
import { PX_PER_MM } from './grid';

export function chartImages(result: ReportDraftPreviewResult) {
  const charts: Record<string, string> = {};
  for (const sheet of result.sheets)
    for (const layer of sheet.layers) {
      if (layer.type !== 'CHART') continue;
      const element = document.createElement('div');
      const chartHeight = Math.max(1, Math.round(layer.height * PX_PER_MM));
      const chartWidth = Math.max(1, Math.round(layer.width * PX_PER_MM));
      element.style.cssText = `width:${chartWidth}px;height:${
        chartHeight
      }px;position:fixed;left:-10000px;top:0`;
      document.body.append(element);
      const chart = echarts.init(element, undefined, {
        renderer: 'canvas',
        width: chartWidth,
        height: chartHeight,
      });
      try {
        chart.setOption({
          animation: false,
          textStyle: { fontFamily: fontStack(), fontSize: 12 },
          grid: { left: 8, right: 8, top: 8, bottom: 8, containLabel: true },
          tooltip: { show: false },
          xAxis:
            layer.chartType === 'pie'
              ? undefined
              : {
                  type: 'category',
                  data: layer.chartData.map((v) => v.name),
                },
          yAxis: layer.chartType === 'pie' ? undefined : { type: 'value' },
          series: [
            {
              type: layer.chartType,
              data:
                layer.chartType === 'pie'
                  ? layer.chartData
                  : layer.chartData.map((v) => v.value),
            },
          ],
        });
        charts[layer.id] = chart.getDataURL({
          type: 'png',
          pixelRatio: Math.min(2, 4000 / chartWidth, 4000 / chartHeight),
          backgroundColor: '#fff',
        });
      } finally {
        chart.dispose();
        element.remove();
      }
    }

  return charts;
}
