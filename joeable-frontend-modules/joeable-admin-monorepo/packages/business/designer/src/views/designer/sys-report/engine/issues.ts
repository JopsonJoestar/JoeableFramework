import type { ReportDefinition } from '../../../../api/designer/sys-report/model';

import { address } from './grid';

export interface ReportIssue {
  section: string;
  field?: string;
  code?: string;
  message?: string;
  sheetId?: string;
  row?: number;
  column?: number;
  datasetId?: string;
  objectId?: string;
}

export class PrintValidationError extends Error {
  readonly data: ReportIssue;
  constructor(
    sheetId: string,
    field: string,
    message: string,
    objectId?: string,
  ) {
    super(message);
    this.data = {
      sheetId,
      section: objectId ? 'regions' : 'print',
      message,
      field,
      objectId,
    };
  }
}
export function reportIssue(reason: unknown): ReportIssue | undefined {
  if (!reason || typeof reason !== 'object' || !('data' in reason))
    return undefined;
  const body = reason.data;
  const data =
    body && typeof body === 'object' && 'code' in body && 'data' in body
      ? body.data
      : body;
  if (
    !data ||
    typeof data !== 'object' ||
    !('section' in data) ||
    typeof data.section !== 'string'
  )
    return undefined;
  if (
    ![
      'cell',
      'dataset',
      'layers',
      'links',
      'print',
      'regions',
      'version',
    ].includes(data.section)
  )
    return undefined;
  const string = (name: string) => {
    const v: unknown = Reflect.get(data, name);
    return typeof v === 'string' ? v : undefined;
  };
  const coordinate = (name: string) => {
    const v: unknown = Reflect.get(data, name);
    return typeof v === 'number' && Number.isInteger(v) && v >= 0
      ? v
      : undefined;
  };
  return {
    section: data.section,
    message: string('message'),
    code: string('code'),
    field: string('field'),
    objectId: string('objectId'),
    datasetId: string('datasetId'),
    sheetId: string('sheetId'),
    row: coordinate('row'),
    column: coordinate('column'),
  };
}
// 本地仅清除能够确认已修正的错误，其余由下次成功校验、试排或保存清除。
export function bindingResolved(
  definition: ReportDefinition,
  issue: ReportIssue,
) {
  if (issue.section !== 'cell' || issue.field !== 'binding') return false;
  const sheet = definition.sheets.find(
    (s) => s.sysReportSheetId === issue.sheetId,
  );
  if (!sheet) return false;
  const cell = sheet.cells.find((c) =>
    issue.objectId
      ? c.id === issue.objectId
      : c.row === issue.row && c.column === issue.column,
  );
  const binding = cell?.binding;
  if (!binding) return true;
  return !!definition.datasets
    .find((d) => d.sysReportDatasetId === binding.datasetId)
    ?.fields.some((f) => f.sysReportDatasetFieldId === binding.fieldId);
}
export function issueLabel(definition: ReportDefinition, issue: ReportIssue) {
  const sheet = definition.sheets.find(
    (s) => s.sysReportSheetId === issue.sheetId,
  );
  if (!sheet)
    return (
      definition.datasets.find((d) => d.sysReportDatasetId === issue.datasetId)
        ?.datasetName ?? ''
    );
  const { row, column } = issue;
  return (
    sheet.sheetName +
    (row !== undefined &&
    column !== undefined &&
    row < sheet.rowCount &&
    column < sheet.columnCount
      ? ` · ${address(row, column)}`
      : '')
  );
}
