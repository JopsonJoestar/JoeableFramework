import type { ExpandedReport } from '../../../../api/designer/sys-report/model';

import { mount } from '@vue/test-utils';
import { h } from 'vue';

import { describe, expect, it } from 'vitest';

import { address, selectedCell } from '../engine/grid';
import { paginate } from '../engine/layout';
import { newReport } from '../engine/model';
import { requiredValue } from '../engine/required-value';
import ReportPage from './sys-report-page.vue';

import '../sys-report-test-locale';

describe('报表预览与打印共用页面', () => {
  it.each([
    ['IMAGE', 'CONTAIN', 'xMidYMid meet'],
    ['IMAGE', 'COVER', 'xMidYMid slice'],
    ['IMAGE', 'STRETCH', 'none'],
    ['BARCODE', 'STRETCH', 'xMidYMid meet'],
  ] as const)('%s %s 使用相同的裁剪与等比规则', (type, imageFit, aspect) => {
    const d = newReport();
    const sheet = requiredValue(d.sheets[0]);
    sheet.layers.push({
      id: 'image',
      type,
      imageFit,
      anchorRow: 0,
      anchorColumn: 0,
      offsetX: 0,
      offsetY: 0,
      width: 30,
      height: 10,
      fileId: 'file',
      chartType: 'bar',
      barcodeFormat: 'QR_CODE',
      zIndex: 0,
      chartData: [],
    });
    const report: ExpandedReport = {
      runId: 'fit',
      sysReportId: 'r',
      version: 0,
      reportName: '图片',
      sheets: d.sheets,
      pagination: {},
    };
    const wrapper = mount(ReportPage, {
      props: {
        report,
        page: {
          sheetId: sheet.sysReportSheetId,
          width: 210,
          height: 297,
          scale: 1,
          items: [
            {
              elementId: 'image',
              x: 10,
              y: 10,
              width: 30,
              height: 10,
              lines: [],
            },
          ],
        },
        images: { file: 'image.png' },
        number: 1,
        total: 1,
      },
    });
    try {
      expect(wrapper.get('image').attributes('preserveAspectRatio')).toBe(
        aspect,
      );
      expect(wrapper.get('image').attributes('clip-path')).toContain(
        'clip-fit-1-image',
      );
      expect(wrapper.findAll('g rect[fill="white"]')).toHaveLength(
        type === 'BARCODE' ? 1 : 0,
      );
    } finally {
      wrapper.unmount();
    }
  });
  it('12列在A4上保留15mm列宽和原字号，完整输出纵向分页', () => {
    const definition = newReport();
    const sheet = requiredValue(definition.sheets[0]);
    for (let column = 0; column < 12; column++)
      selectedCell(sheet, 0, column).value = address(0, column);
    Object.assign(selectedCell(sheet, 0, 0).style, {
      fontFamily: 'SimSun',
      bold: true,
      italic: true,
    });
    selectedCell(sheet, 39, 11).value = '末行';
    const report: ExpandedReport = {
      runId: 'a4-preview-print',
      sysReportId: 'report',
      version: 0,
      reportName: 'A4报表',
      sheets: definition.sheets,
      pagination: Object.fromEntries(
        definition.sheets.map((sheet) => [
          sheet.sysReportSheetId,
          {
            get range() {
              return {
                startRow: 0,
                endRow: sheet.rowCount - 1,
                startColumn: 0,
                endColumn: sheet.columnCount - 1,
              };
            },
            blocks: [],
            breakBeforeRows: [],
            footerStartRow: null,
          },
        ]),
      ),
    };
    const context = {
      font: '',
      measureText: (text: string) => ({
        width: (text.match(/./gsu)?.length ?? 0) * 6,
      }),
    } as CanvasRenderingContext2D;
    const layout = paginate(report, {}, context);
    const wrapper = mount({
      render: () =>
        h(
          'div',
          layout.pages.map((page, index) =>
            h(ReportPage, {
              report,
              page,
              images: {},
              number: index + 1,
              total: layout.pages.length,
            }),
          ),
        ),
    });
    try {
      const pages = wrapper.findAll('svg.report-paper');
      expect(pages).toHaveLength(2);
      for (const page of pages) {
        expect(page.attributes('viewBox')).toBe('0 0 210 297');
        expect(page.attributes('style')).toContain('width: 210mm');
        expect(page.attributes('style')).toContain('height: 297mm');
        expect(page.attributes('style')).toContain(
          'font-synthesis: weight style',
        );
        const cellText = page.find('g text');
        expect(Number(cellText.attributes('font-size'))).toBeCloseTo(
          (10.5 * 25.4) / 72,
        );
        expect(page.find('rect[x="175"][width="15"]').exists()).toBe(true);
      }
      expect(requiredValue(pages[0]).text()).toContain('L1');
      expect(
        requiredValue(pages[0]).find('g text').attributes('font-weight'),
      ).toBe('700');
      expect(
        requiredValue(pages[0]).find('g text').attributes('font-style'),
      ).toBe('italic');
      expect(requiredValue(pages[1]).text()).toContain('末行');
    } finally {
      wrapper.unmount();
    }
  });
});
