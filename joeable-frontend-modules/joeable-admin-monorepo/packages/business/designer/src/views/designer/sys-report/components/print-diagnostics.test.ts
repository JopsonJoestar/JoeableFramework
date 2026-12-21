import { mount } from '@vue/test-utils';

import { expect, it, vi } from 'vitest';

import { selectedCell } from '../engine/grid';
import { newReport } from '../engine/model';
import { diagnosePrint } from '../engine/print-diagnostics';
import { requiredValue } from '../engine/required-value';
import PrintDiagnostics from './print-diagnostics.vue';

import '../sys-report-test-locale';

vi.mock('antdv-next', () => ({
  Button: { template: '<button><slot /></button>' },
}));

it('诊断定位尾部列，调整先发出提议，原表保留自动模式', async () => {
  const definition = newReport();
  const sheet = requiredValue(definition.sheets[0]);
  selectedCell(sheet, 5, 9).value = '金额';
  sheet.columnWidths[0] = 50;
  sheet.print.fixedFooter = {
    startRow: 6,
    endRow: 6,
    startColumn: 0,
    endColumn: 11,
  };
  const before = structuredClone(sheet);
  const wrapper = mount(PrintDiagnostics, {
    props: { definition, sheet, info: diagnosePrint(sheet) },
  });
  try {
    expect(wrapper.text()).toContain('K～L 列共占 30 mm');
    await wrapper.get('button[aria-label*="尾部空白列"]').trigger('click');
    expect(wrapper.emitted('locate')?.[0]?.[0]).toMatchObject({
      range: { startColumn: 10, endColumn: 11 },
    });
    await wrapper.get('.proposal button').trigger('click');
    expect(wrapper.emitted('fix')).toEqual([[{ kind: 'trim' }]]);
    expect(sheet).toEqual(before);
    sheet.print.scale = 0.8;
    await wrapper.setProps({ info: diagnosePrint(sheet) });
    expect(wrapper.text()).not.toContain('已按纸宽自动缩小');
  } finally {
    wrapper.unmount();
  }
});
