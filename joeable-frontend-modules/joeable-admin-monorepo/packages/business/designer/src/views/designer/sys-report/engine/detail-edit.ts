import type {
  CellStyle,
  ReportDefinition,
  ReportSheet,
} from '../../../../api/designer/sys-report/model';

import { $t } from '@joeable/core/locales';

import { generateFields } from './batch';
import { checkDetailLayers, editableDetail, widthImpact } from './detail';
import { validatePrintSettings } from './paper';
import {
  columnName,
  diagnosePrint,
  mm,
  percent,
  proposePrintFix,
} from './print-diagnostics';
import { printWidth } from './print-width';
import { requiredValue } from './required-value';

export type DetailChange =
  | { type: 'fit' }
  | { type: 'insert'; index: number; datasetId: string; fieldId: string }
  | { type: 'move'; index: number; to: number }
  | { type: 'remove'; index: number }
  | { type: 'replace'; index: number; fieldId: string }
  | {
      type: 'style';
      index: number;
      style: Pick<Partial<CellStyle>, 'align' | 'format'>;
    }
  | { type: 'title'; index: number; value: string }
  | { type: 'width'; index: number; width: number };

// 每次提交都以最新工作表重新检查。拖动中的视觉反馈不调用该命令。
export function changeDetail(
  d: ReportDefinition,
  s: ReportSheet,
  id: string,
  action: DetailChange,
) {
  if (action.type === 'fit') {
    const info = diagnosePrint(s);
    if (!info.split && !info.shrunk) return undefined;
    const { next, after, change } = proposePrintFix(
      d,
      s,
      { kind: 'fit', id },
      info,
    );
    return {
      next,
      confirm: $t('designer.printChange', [
        change,
        percent(info.scale),
        percent(after.scale),
      ]),
    };
  }
  const { range, request, dataset, columns, region } = editableDetail(d, s, id);
  const fields = request.fields;
  const start = range.startColumn + Number(request.serial);
  const index = action.index;
  const current = fields[index];
  const col = start + index;
  if (
    !Number.isInteger(index) ||
    index < 0 ||
    index >= fields.length + Number(action.type === 'insert')
  )
    throw new Error($t('designer.fieldPositionChangedSelectAgain'));
  if (action.type === 'width') {
    const w = action.width;
    if (!Number.isFinite(w) || w < 2 || w > 500)
      throw new Error($t('designer.useColumnWidthsFrom2To500'));
    const before = s.columnWidths[col] ?? 22;
    if (w === before) return undefined;
    const next = { ...s, columnWidths: { ...s.columnWidths, [col]: w } };
    checkDetailLayers(next, range);
    validatePrintSettings(next);
    const impacts = widthImpact(s, range, col, col);
    const confirm =
      impacts.length > 0
        ? $t('designer.resizeEffect', [
            columnName(col),
            mm(before),
            mm(w),
            percent(diagnosePrint(s).scale),
            percent(diagnosePrint(next).scale),
            impacts.slice(0, 6).join('、'),
            impacts.length > 6 ? ` 等 ${impacts.length} 处` : '',
          ])
        : '';
    return { next, confirm };
  }
  if (action.type === 'insert' || action.type === 'replace') {
    if (action.type === 'insert' && action.datasetId !== request.datasetId)
      throw new Error($t('designer.chooseFieldsFromTheSameDataset'));
    const field = dataset.fields.find(
      (f) => f.sysReportDatasetFieldId === action.fieldId,
    );
    if (!field || columns.has(action.fieldId))
      throw new Error($t('designer.theFieldIsMissingOrAlreadyIn'));
    if (action.type === 'insert' && s.hiddenColumns?.[range.endColumn + 1])
      throw new Error($t('designer.unhideTheTargetColumnFirst'));
    fields.splice(index, Number(action.type === 'replace'), {
      id: action.fieldId,
      width: null,
      title: field.fieldName,
    });
  } else if (action.type === 'move') {
    if (action.to === index) return undefined;
    if (!fields[action.to])
      throw new Error($t('designer.stayInsideTheDetailRegion'));
    fields.splice(action.to, 0, ...fields.splice(index, 1));
  } else if (action.type === 'remove') {
    if (fields.length === 1)
      throw new Error($t('designer.keepAtLeastOneDetailField'));
    fields.splice(index, 1);
  } else if (action.type === 'title') {
    const title = action.value.trim();
    if (!title || !request.headers)
      throw new Error($t('designer.enterAValidHeader'));
    if (requiredValue(current).title === title) return undefined;
    requiredValue(current).title = title;
  }
  const { sheet: next } = generateFields(d, request);
  if (action.type === 'style' || action.type === 'replace') {
    const prior = requiredValue(columns.get(requiredValue(current).id));
    const data = requiredValue(
      next.cells.find((c) => c.column === col && c.row === region.startRow),
    );
    if (action.type === 'style') Object.assign(data.style, action.style);
    else {
      data.id = prior.data.id;
      data.style = { ...prior.data.style };
      const before = dataset.fields.find(
        (f) => f.sysReportDatasetFieldId === requiredValue(current).id,
      );
      const after = dataset.fields.find(
        (f) => f.sysReportDatasetFieldId === action.fieldId,
      );
      if (before?.dataType !== after?.dataType) delete data.style.format;
      if (prior.title) {
        const title = requiredValue(
          next.cells.find((c) => c.column === col && c.row === range.startRow),
        );
        title.style = { ...prior.title.style };
        title.id = prior.title.id;
      }
    }
  }
  const name =
    current?.title ??
    dataset.fields.find((f) => f.sysReportDatasetFieldId === current?.id)
      ?.fieldName;
  const confirm = (() => {
    if (action.type === 'remove') {
      return $t('designer.removeDetailField', [name]);
    }
    if (action.type === 'replace') {
      return $t('designer.replaceDetailField', [
        name,
        requiredValue(fields[index]).title,
      ]);
    }
    return '';
  })();
  return { next, confirm };
}

export function resizeEstimate(
  s: ReportSheet,
  info: ReturnType<typeof diagnosePrint>,
  col: number,
  width: number,
  detail: number,
) {
  const delta = width - requiredValue(info.widths[col]);
  const inside =
    info.range && col >= info.range.startColumn && col <= info.range.endColumn;
  const estimate = printWidth(s.print, info.total + (inside ? delta : 0));
  return { ...estimate, detail: detail + delta };
}
