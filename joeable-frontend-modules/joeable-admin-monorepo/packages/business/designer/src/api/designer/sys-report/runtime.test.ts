import { beforeEach, expect, it, vi } from 'vitest';

import { newReport } from '../../../views/designer/sys-report/engine/model';
import { requiredValue } from '../../../views/designer/sys-report/engine/required-value';
import {
  defaultStyle,
  doPreviewDraft,
  doRunByCode,
  doRunResult,
  doRuntimeDefinition,
  doSave,
} from './index';
const request = vi.hoisted(() => ({ get: vi.fn(), post: vi.fn() }));
vi.mock('@joeable/core/api/request', () => ({ requestClient: request }));
beforeEach(() => vi.clearAllMocks());
it('草稿与保存采用相同的精简传输格式，保留精度、布尔值、空值与非默认样式', async () => {
  const report = newReport();
  const sheet = requiredValue(report.sheets[0]);
  const style = {
    ...defaultStyle(),
    wrap: false,
    border: false,
    bold: true,
    format: '0.0000',
  };
  sheet.cells = ['12345678901234567890.5000', false, null, 0].map(
    (value, i) => ({
      value,
      id: String(i),
      row: i,
      column: 0,
      style: i ? defaultStyle() : style,
      conditions: [],
    }),
  );
  const initial = JSON.stringify(report);
  await doSave(report);
  await doPreviewDraft(report, {});
  const body = JSON.parse(
    JSON.stringify(requiredValue(request.post.mock.calls[0])[1]),
  );
  const draft = JSON.parse(
    JSON.stringify(requiredValue(request.post.mock.calls[1])[1]),
  );
  expect(body).toEqual(draft.definition);
  expect(body.sheets[0].cells[0].style).toEqual({
    border: false,
    wrap: false,
    bold: true,
    format: '0.0000',
  });
  expect(body.sheets[0].cells[1]).toEqual({
    row: 1,
    column: 0,
    id: '1',
    value: false,
  });
  expect(
    body.sheets[0].cells.map((cell: { value: unknown }) => cell.value),
  ).toEqual(sheet.cells.map((cell) => cell.value));
  expect(JSON.stringify(report)).toBe(initial);
});

it('运行使用 POST JSON，元信息及快照只使用 GET', async () => {
  const parameters = { enabled: false, count: 0, codes: ['WH01'], note: null };
  await doRunByCode('SUMMARY', parameters);
  expect(request.post).toHaveBeenCalledWith(
    '/designer/sys-report/run-by-code',
    { reportCode: 'SUMMARY', parameters },
  );
  await doRunResult('a'.repeat(32));
  await doRuntimeDefinition('SUMMARY');
  expect(request.get).toHaveBeenCalledWith('/designer/sys-report/run-result', {
    params: { runId: 'a'.repeat(32) },
  });
  expect(request.get).toHaveBeenCalledWith(
    '/designer/sys-report/runtime-definition',
    { params: { reportCode: 'SUMMARY' } },
  );
});
