import type { Ref } from 'vue';

import type {
  Merge,
  ReportDefinition,
  ReportSheet,
} from '../../../../api/designer/sys-report/model';
import type { GwSheet, GwSheetAction } from '../engine/gwsheet';

import { shallowRef } from 'vue';

import { $t } from '@joeable/core/locales';
import { message, Modal } from 'antdv-next';

import { extractRequestErrorMessage } from '../../../../api/designer/sys-report/sys-report-error';
import { address, cellText, contains } from '../engine/grid';

export function droppedField(data: string) {
  const value: unknown = JSON.parse(data);
  if (
    !value ||
    typeof value !== 'object' ||
    !('datasetId' in value) ||
    !('fieldId' in value) ||
    typeof value.datasetId !== 'string' ||
    typeof value.fieldId !== 'string'
  )
    throw new Error($t('designer.invalidDroppedField'));
  return { datasetId: value.datasetId, fieldId: value.fieldId };
}
export function useFieldBinding(options: {
  grid: () => GwSheet | undefined;
  definition: Ref<ReportDefinition>;
  sheet: Ref<ReportSheet>;
  selection: Ref<Merge>;
  labels: Ref<Record<string, string>>;
  host: Ref<HTMLElement | undefined>;
  zoom: Ref<number>;
  saving: Ref<boolean>;
  preview: Ref<boolean>;
  showError: (message: string) => void;
}) {
  const {
    definition,
    sheet,
    selection,
    labels,
    host,
    zoom,
    saving,
    preview,
    showError,
  } = options;
  function replaceContent(
    range: Merge,
    action:
      | Extract<GwSheetAction, { type: 'binding' | 'content' | 'expression' }>
      | { type: 'clear-content' },
  ) {
    if (!options.grid() || saving.value || preview.value) return;
    const owner = sheet.value;
    const target =
      owner.merges.find((m) =>
        contains(m, range.startRow, range.startColumn),
      ) ?? range;
    if (
      (range.startRow !== range.endRow ||
        range.startColumn !== range.endColumn) &&
      !owner.merges.some(
        (m) =>
          m.startRow === range.startRow &&
          m.startColumn === range.startColumn &&
          m.endRow === range.endRow &&
          m.endColumn === range.endColumn,
      )
    ) {
      message.warning($t('designer.selectOneCellOrMergedRange'));
      return;
    }
    const cell = owner.cells.find(
      (c) => c.row === target.startRow && c.column === target.startColumn,
    );
    if (cell?.diagonal) {
      message.warning($t('designer.disableTheDiagonalHeaderFirst'));
      return;
    }
    let label: string;
    if (action.type === 'binding') {
      const ds = definition.value.datasets.find(
        (d) => d.sysReportDatasetId === action.datasetId,
      );
      const field = ds?.fields.find(
        (f) => f.sysReportDatasetFieldId === action.fieldId,
      );
      if (!field || !ds) {
        showError($t('designer.missingFieldSelectAnother'));
        return;
      }
      if (
        cell?.binding?.datasetId === action.datasetId &&
        cell.binding.fieldId === action.fieldId
      )
        return;
      label = `${ds.datasetName} · ${field.fieldName} (${ds.datasetCode}.${
        field.fieldCode
      })`;
    } else if (action.type === 'expression')
      label = action.value
        ? $t('designer.expressionName', [action.value])
        : $t('designer.blank');
    else
      label = action.type === 'content' ? action.value : $t('designer.blank');
    const apply = () => {
      const grid = options.grid();
      if (sheet.value !== owner || !grid || preview.value) return;
      grid.setSelection(target);
      void grid.execute(action);
    };
    if (
      cell &&
      (cell.binding ||
        cell.expression ||
        (cell.value !== '' &&
          cell.value !== null &&
          cell.value !== undefined)) &&
      !(action.type === 'expression' && cell.expression && action.value)
    ) {
      Modal.confirm({
        title: $t('designer.replaceCell', [
          address(target.startRow, target.startColumn),
        ]),
        content: $t('designer.replacement', [
          cellText(cell, labels.value),
          label,
        ]),
        okText: $t('designer.confirmReplacement'),
        cancelText: $t('designer.cancel'),
        onOk: apply,
      });
    } else apply();
  }
  function bind(datasetId: string, fieldId: string) {
    options.grid()?.finishEditing();
    replaceContent(selection.value, { type: 'binding', datasetId, fieldId });
  }
  const dropStyle = shallowRef<Record<string, string>>();
  function dropTarget(event: DragEvent) {
    dropStyle.value = undefined;
    const grid = options.grid();
    const rect = host.value
      ?.querySelector('.x-spreadsheet-overlayer')
      ?.getBoundingClientRect();
    if (!rect || !grid || !host.value) return undefined;
    const base = host.value.getBoundingClientRect();
    const scale = zoom.value / 100;
    const x = (event.clientX - rect.left) / scale;
    const y = (event.clientY - rect.top) / scale;
    const last = grid.rect(
      sheet.value.rowCount - 1,
      sheet.value.columnCount - 1,
    );
    const origin = grid.origin();
    if (
      x < origin.left ||
      y < origin.top ||
      x >= Math.min(rect.width / scale, origin.left + last.left + last.width) ||
      y >= Math.min(rect.height / scale, origin.top + last.top + last.height)
    )
      return undefined;
    const { ri, ci } = grid.hit(x, y);
    if (ri < 0 || ci < 0) return undefined;
    const range = sheet.value.merges.find((m) => contains(m, ri, ci)) ?? {
      startRow: ri,
      endRow: ri,
      startColumn: ci,
      endColumn: ci,
    };
    const end = grid.rect(range.endRow, range.endColumn);
    const start = grid.rect(range.startRow, range.startColumn);
    dropStyle.value = {
      left: `${(rect.left - base.left) / scale + origin.left + start.left}px`,
      top: `${(rect.top - base.top) / scale + origin.top + start.top}px`,
      width: `${end.left + end.width - start.left}px`,
      height: `${end.top + end.height - start.top}px`,
    };
    return range;
  }
  function dragOver(event: DragEvent) {
    if (
      event.dataTransfer?.types.includes('application/x-report-field') &&
      dropTarget(event)
    )
      event.preventDefault();
  }
  function drop(event: DragEvent) {
    event.preventDefault();
    const target = dropTarget(event);
    dropStyle.value = undefined;
    const data = event.dataTransfer?.getData('application/x-report-field');
    if (!target || !data) return;
    try {
      const value = droppedField(data);
      options.grid()?.finishEditing();
      replaceContent(target, {
        type: 'binding',
        datasetId: value.datasetId,
        fieldId: value.fieldId,
      });
    } catch (error) {
      showError(
        extractRequestErrorMessage(error, $t('designer.fieldBindingFailed')),
      );
    }
  }

  return { bind, replaceContent, dragOver, drop, dropStyle };
}
