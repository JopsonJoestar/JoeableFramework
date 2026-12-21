import type { Ref } from 'vue';

import type {
  Merge,
  ReportDefinition,
  ReportSheet,
} from '../../../../api/designer/sys-report/model';

import { computed, reactive, shallowRef, watch } from 'vue';

import { useVbenForm, z } from '@joeable/core/adapter/form';
import { $t } from '@joeable/core/locales';
import { message, Modal } from 'antdv-next';

import { executeSheetCommand } from '../engine/commands';
import { numberFormats } from '../engine/formats';
import { sameRange, selectedCell, singleCellRange } from '../engine/grid';
import { clone } from '../engine/model';

export function useCellSettings(
  props: { selection: Merge },
  draft: Ref<ReportDefinition>,
  currentSheet: Ref<ReportSheet>,
  tab: Ref<string>,
  rangeLabel: (range?: Merge | null) => string,
  emitChange: () => void,
  retainSelection: (range: Merge) => void,
) {
  // 点击画布会在失焦校验完成前切换选区。提交期间保持原表单和坐标，
  // 最后一次校验通过后再回填新选区，避免把输入写进新格或丢弃。
  const formRange = shallowRef(props.selection);
  let submissions = 0;
  watch(
    () => props.selection,
    (range) => {
      if (!submissions && !sameRange(range, formRange.value))
        formRange.value = range;
    },
  );
  const cell = computed(() =>
    reactive(
      clone(
        selectedCell(
          { ...currentSheet.value, cells: [...currentSheet.value.cells] },
          formRange.value.startRow,
          formRange.value.startColumn,
        ),
      ),
    ),
  );
  const singleCell = computed(() =>
    singleCellRange(currentSheet.value, formRange.value),
  );
  interface CellValues {
    source: 'BINDING' | 'EXPRESSION' | 'STATIC';
    valueType: 'BOOLEAN' | 'NULL' | 'STRING';
    value: string;
    binding: string;
    expression: string;
    columnWidth?: number;
    rowHeight?: number;
    format: string;
    hidden: boolean;
    hiddenExpression: string;
    rowHidden: boolean;
    columnHidden: boolean;
    rowHiddenExpression: string;
    diagonal: '' | 'DOWN' | 'UP';
    first: string;
    second: string;
    mergeMode: '' | 'EQUAL' | 'REGION';
    mergeRegion: string;
  }
  let initialCellValues: Partial<CellValues> = {};
  const [CellForm, cellFormApi] = useVbenForm({
    compact: true,
    wrapperClass: 'grid-cols-1',
    commonConfig: { componentProps: { class: 'w-full' } },
    showDefaultActions: false,
    submitOnEnter: false,
    handleSubmit: async () => {
      await applyCellForm(true);
    },
    handleValuesChange(_values, changed) {
      if (
        changed.some((key) =>
          [
            'binding',
            'columnHidden',
            'diagonal',
            'format',
            'hidden',
            'mergeMode',
            'mergeRegion',
            'rowHidden',
            'source',
            'valueType',
          ].includes(key),
        )
      )
        void applyCellForm();
    },
    schema: [
      {
        fieldName: 'sourceGroup',
        formItemClass: 'cell-source-field',
        hideLabel: true,
        component: 'Input',
        wrapperClass: 'block w-full',
      },
      {
        fieldName: 'source',
        formItemClass: 'cell-source-field',
        label: $t('designer.contentSource'),
        component: 'Select',
        componentProps: () => ({
          disabled: !singleCell.value,
          options: [
            { label: $t('designer.staticValue'), value: 'STATIC' },
            { label: $t('designer.dataBinding'), value: 'BINDING' },
            { label: $t('designer.expression'), value: 'EXPRESSION' },
          ],
        }),
      },
      {
        fieldName: 'valueType',
        formItemClass: 'cell-source-field',
        label: $t('designer.valueType'),
        component: 'Select',
        componentProps: () => ({
          disabled: !singleCell.value,
          options: [
            { label: $t('designer.text'), value: 'STRING' },
            { label: $t('designer.booleanType'), value: 'BOOLEAN' },
            { label: 'null', value: 'NULL' },
          ],
        }),
        dependencies: {
          triggerFields: ['source', 'diagonal'],
          show: (v) => v.source === 'STATIC' && !v.diagonal,
        },
      },
      {
        fieldName: 'value',
        formItemClass: 'cell-value-field',
        label: $t('designer.value'),
        component: 'Textarea',
        componentProps: () => ({ disabled: !singleCell.value, rows: 2 }),
        dependencies: {
          triggerFields: ['source', 'valueType', 'diagonal'],
          show: (v) =>
            v.source === 'STATIC' && v.valueType !== 'NULL' && !v.diagonal,
        },
      },
      {
        fieldName: 'binding',
        formItemClass: 'cell-binding-field',
        label: $t('designer.bindField'),
        component: 'Select',
        componentProps: () => ({
          disabled: !singleCell.value,
          showSearch: true,
          optionFilterProp: 'label',
          options: draft.value.datasets.flatMap((d) =>
            d.fields.map((f) => ({
              value: `${d.sysReportDatasetId}:${f.sysReportDatasetFieldId}`,
              label: `${d.datasetCode}.${f.fieldCode} · ${f.fieldName}`,
            })),
          ),
        }),
        dependencies: {
          triggerFields: ['source'],
          show: (v) => v.source === 'BINDING',
        },
      },
      {
        fieldName: 'expression',
        formItemClass: 'cell-expression-field',
        label: $t('designer.expression'),
        component: 'Input',
        dependencies: {
          triggerFields: ['source'],
          show: (v) => v.source === 'EXPRESSION',
        },
      },
      {
        fieldName: 'columnWidthGroup',
        hideLabel: true,
        component: 'Input',
        wrapperClass: 'block w-full',
      },
      ...(['columnWidth', 'rowHeight'] as const).map((key) => ({
        fieldName: key,
        label:
          key === 'columnWidth'
            ? $t('designer.columnWidthMmLabel')
            : $t('designer.rowHeightMm'),
        component: 'InputNumber' as const,
        componentProps: {
          min: 2,
          max: 500,
          placeholder: $t('designer.keepMixedSizes'),
        },
        rules: z.number().min(2).max(500).optional(),
      })),
      {
        fieldName: 'format',
        formItemClass: 'cell-format-field',
        label: $t('designer.numberFormat'),
        component: 'Select',
        componentProps: {
          options: numberFormats.filter((f) => f.value !== 'custom'),
        },
      },
      {
        fieldName: 'hiddenGroup',
        hideLabel: true,
        component: 'Input',
        wrapperClass: 'block w-full',
      },
      {
        fieldName: 'hidden',
        formItemClass: 'cell-visibility-field',
        label: $t('designer.hideContent'),
        component: 'Switch',
        componentProps: { class: 'w-fit' },
      },
      {
        fieldName: 'hiddenExpression',
        formItemClass: 'cell-visibility-field',
        label: $t('designer.hideContentWhen'),
        component: 'Input',
      },
      {
        fieldName: 'rowGroup',
        hideLabel: true,
        component: 'Input',
        wrapperClass: 'block w-full',
      },
      {
        fieldName: 'rowHidden',
        formItemClass: 'cell-rows-field',
        label: $t('designer.hideSelectedRows'),
        component: 'Switch',
        componentProps: { class: 'w-fit' },
      },
      {
        fieldName: 'columnHidden',
        formItemClass: 'cell-rows-field',
        label: $t('designer.hideSelectedColumns'),
        component: 'Switch',
        componentProps: { class: 'w-fit' },
      },
      {
        fieldName: 'rowHiddenExpression',
        formItemClass: 'cell-rows-field',
        label: $t('designer.hideRowWhen'),
        component: 'Input',
      },
      {
        fieldName: 'advancedGroup',
        formItemClass: 'cell-source-field',
        hideLabel: true,
        component: 'Input',
        wrapperClass: 'block w-full',
      },
      {
        fieldName: 'diagonal',
        formItemClass: 'cell-advanced-field',
        label: $t('designer.diagonalHeader'),
        component: 'Select',
        componentProps: {
          options: [
            { value: '', label: $t('designer.off') },
            { value: 'DOWN', label: $t('designer.topLeftToBottomRight') },
            { value: 'UP', label: $t('designer.bottomLeftToTopRight') },
          ],
        },
      },
      ...(['first', 'second'] as const).map((key) => ({
        fieldName: key,
        label:
          key === 'first'
            ? $t('designer.upperHeading')
            : $t('designer.lowerHeading'),
        formItemClass: 'cell-advanced-field',
        component: 'Input' as const,
        dependencies: {
          triggerFields: ['diagonal'],
          show: (v: Record<string, unknown>) => !!v.diagonal,
        },
      })),
      {
        fieldName: 'mergeGroup',
        formItemClass: 'cell-source-field',
        hideLabel: true,
        component: 'Input',
        wrapperClass: 'block w-full',
      },
      {
        fieldName: 'mergeMode',
        formItemClass: 'cell-merge-field',
        label: $t('designer.dynamicMerge'),
        component: 'Select',
        componentProps: {
          options: [
            { value: '', label: $t('designer.off') },
            { value: 'REGION', label: $t('designer.repeatLabelWithDetails') },
            { value: 'EQUAL', label: $t('designer.mergeAdjacentEqualValues') },
          ],
        },
      },
      {
        fieldName: 'mergeRegion',
        formItemClass: 'cell-merge-field',
        label: $t('designer.detailRegion'),
        component: 'Select',
        componentProps: () => ({
          options: currentSheet.value.regions
            .filter(
              (r) =>
                r.type === 'DETAIL' &&
                r.direction === 'ROWS' &&
                !currentSheet.value.regions.some(
                  (child) => child.parentId === r.id,
                ),
            )
            .map((r) => ({ value: r.id, label: rangeLabel(r) })),
        }),
        dependencies: {
          triggerFields: ['mergeMode'],
          show: (v) => !!v.mergeMode,
        },
      },
    ],
  });
  function uniformSize(row: boolean) {
    const r = formRange.value;
    const values: number[] = [];
    for (
      let i = row ? r.startRow : r.startColumn;
      i <= (row ? r.endRow : r.endColumn);
      i++
    )
      values.push(
        (row ? currentSheet.value.rowHeights : currentSheet.value.columnWidths)[
          i
        ] ?? (row ? 7 : 22),
      );
    return values.every((v) => v === values[0]) ? values[0] : undefined;
  }
  watch(
    () => [
      tab.value,
      formRange.value,
      cell.value,
      currentSheet.value.rowHeights,
      currentSheet.value.columnWidths,
    ],
    () => {
      if (tab.value !== 'cell') return;
      const c = cell.value;
      const r = formRange.value;
      const s = currentSheet.value;
      const values: Partial<CellValues> = {
        source: (() => {
          if (c.binding) {
            return 'BINDING';
          }
          if (c.expression) {
            return 'EXPRESSION';
          }
          return 'STATIC';
        })(),
        valueType: (() => {
          if (c.value === null) {
            return 'NULL';
          }
          if (typeof c.value === 'boolean') {
            return 'BOOLEAN';
          }
          return 'STRING';
        })(),
        value: String(c.value ?? ''),
        binding: c.binding ? `${c.binding.datasetId}:${c.binding.fieldId}` : '',
        expression: c.expression ?? '',
        columnWidth: uniformSize(false),
        rowHeight: uniformSize(true),
        format: c.style.format ?? '',
        hidden: c.hidden ?? false,
        hiddenExpression: c.hiddenExpression ?? '',
        rowHidden: !!s.hiddenRows?.[r.startRow],
        columnHidden: !!s.hiddenColumns?.[r.startColumn],
        rowHiddenExpression: s.rowHiddenExpressions?.[r.startRow] ?? '',
        diagonal: c.diagonal?.direction ?? '',
        first: c.diagonal?.first ?? String(c.value ?? ''),
        second: c.diagonal?.second ?? '',
        mergeMode: c.dynamicMerge?.mode ?? '',
        mergeRegion: c.dynamicMerge?.regionId ?? '',
      };
      const cells = s.cells.filter(
        (c) =>
          c.row >= r.startRow &&
          c.row <= r.endRow &&
          c.column >= r.startColumn &&
          c.column <= r.endColumn,
      );
      if (cells.some((c) => (c.style.format ?? '') !== values.format))
        values.format = undefined;
      if (cells.some((c) => (c.hidden ?? false) !== values.hidden))
        values.hidden = undefined;
      if (
        cells.some(
          (c) => (c.hiddenExpression ?? '') !== values.hiddenExpression,
        )
      )
        values.hiddenExpression = undefined;
      for (let row = r.startRow; row <= r.endRow; row++) {
        if (!!s.hiddenRows?.[row] !== values.rowHidden)
          values.rowHidden = undefined;
        if (
          (s.rowHiddenExpressions?.[row] ?? '') !== values.rowHiddenExpression
        )
          values.rowHiddenExpression = undefined;
      }
      for (let col = r.startColumn; col <= r.endColumn; col++)
        if (!!s.hiddenColumns?.[col] !== values.columnHidden)
          values.columnHidden = undefined;
      initialCellValues = { ...values };
      void cellFormApi.setValues(values);
    },
    { immediate: true, deep: true },
  );
  let cellApply = Promise.resolve(true);
  function applyCellForm(final = false): Promise<boolean> {
    const owner = currentSheet.value.sysReportSheetId;
    submissions++;
    const result = cellApply.then(() =>
      owner === currentSheet.value.sysReportSheetId
        ? applyCellValues(final)
        : false,
    );
    cellApply = result.catch(() => false);
    void cellApply.then((valid) => {
      if (--submissions || sameRange(formRange.value, props.selection)) return;
      if (!valid && owner === currentSheet.value.sysReportSheetId) {
        retainSelection(formRange.value);
      } else {
        formRange.value = props.selection;
      }
    });
    return result;
  }
  function bindingName(key: string) {
    const [datasetId, fieldId] = key.split(':');
    const dataset = draft.value.datasets.find(
      (d) => d.sysReportDatasetId === datasetId,
    );
    const field = dataset?.fields.find(
      (f) => f.sysReportDatasetFieldId === fieldId,
    );
    return dataset && field
      ? `${dataset.datasetName} · ${field.fieldName} (${dataset.datasetCode}.${field.fieldCode})`
      : $t('designer.invalidField');
  }
  async function applyCellValues(final: boolean) {
    const owner = currentSheet.value.sysReportSheetId;
    const selected = formRange.value;
    const state = currentSheet.value;
    const initial = { ...initialCellValues };
    const v = await cellFormApi.getValues<CellValues>();
    const changed = (key: keyof CellValues) => v[key] !== initial[key];
    if (!Object.keys(initial).some((key) => changed(key as keyof CellValues)))
      return true;
    const { valid } = await cellFormApi.validate();
    if (!valid) return false;
    const missing = (() => {
      if (v.source === 'BINDING' && !v.binding) {
        return $t('designer.chooseAField');
      }
      if (v.source === 'EXPRESSION' && !v.expression?.trim()) {
        return $t('designer.enterAnExpression');
      }
      return '';
    })();
    if (missing) {
      const leaving = final || !sameRange(formRange.value, props.selection);
      if (leaving) message.error(missing);
      return !leaving;
    }
    const apply = () => {
      try {
        if (
          selected !== formRange.value ||
          owner !== currentSheet.value.sysReportSheetId ||
          state !== currentSheet.value
        )
          throw new Error($t('designer.theSelectionOrTemplateChangedSetIt'));
        const current = currentSheet.value;
        const nextMeta = clone({
          ...current,
          cells: [] as typeof current.cells,
        });
        let next = {
          ...nextMeta,
          cells: current.cells.map((c) =>
            c.row >= formRange.value.startRow &&
            c.row <= formRange.value.endRow &&
            c.column >= formRange.value.startColumn &&
            c.column <= formRange.value.endColumn
              ? clone(c)
              : c,
          ),
        };
        for (const [key, type] of [
          ['columnWidth', 'column-width'],
          ['rowHeight', 'row-height'],
        ] as const)
          if (v[key] !== undefined && changed(key))
            next = executeSheetCommand(
              next,
              formRange.value,
              { type, value: v[key] },
              draft.value,
            );
        if (
          singleCell.value &&
          [
            'source',
            'valueType',
            'value',
            'binding',
            'expression',
            'diagonal',
            'first',
            'second',
            'mergeMode',
            'mergeRegion',
            'hidden',
            'hiddenExpression',
          ].some((key) => changed(key as keyof CellValues))
        ) {
          const target = selectedCell(
            next,
            formRange.value.startRow,
            formRange.value.startColumn,
          );
          if (v.source === 'BINDING') {
            const [datasetId, fieldId] = v.binding.split(':');
            if (!datasetId || !fieldId)
              throw new Error($t('designer.chooseAField'));
            target.binding = { datasetId, fieldId };
            target.expression = null;
            target.value = '';
          } else if (v.source === 'EXPRESSION') {
            if (!v.expression?.trim())
              throw new Error($t('designer.enterAnExpression'));
            target.expression = v.expression;
            target.binding = null;
            target.value = '';
          } else {
            if (!v.diagonal) {
              if (
                v.valueType === 'BOOLEAN' &&
                !['false', 'true'].includes(v.value)
              )
                throw new Error($t('designer.useTrueOrFalseForBooleanValues'));
              target.value = (() => {
                if (v.valueType === 'NULL') {
                  return null;
                }
                if (v.valueType === 'BOOLEAN') {
                  return v.value === 'true';
                }
                return v.value;
              })();
              if (
                v.valueType === 'STRING' &&
                typeof cell.value.value === 'number' &&
                String(cell.value.value) === v.value
              )
                target.value = cell.value.value;
            }
            target.expression = null;
            target.binding = null;
          }
          if (v.diagonal && (target.binding || target.expression))
            throw new Error(
              $t('designer.clearTheBindingOrExpressionBeforeAdding'),
            );
          target.diagonal = v.diagonal
            ? { direction: v.diagonal, first: v.first, second: v.second }
            : null;
          target.dynamicMerge = v.mergeMode
            ? { mode: v.mergeMode, regionId: v.mergeRegion }
            : null;
        }
        if (changed('format'))
          next = executeSheetCommand(
            next,
            formRange.value,
            { type: 'style', patch: { format: v.format || null } },
            draft.value,
          );
        for (const target of next.cells.filter(
          (c) =>
            c.row >= formRange.value.startRow &&
            c.row <= formRange.value.endRow &&
            c.column >= formRange.value.startColumn &&
            c.column <= formRange.value.endColumn,
        )) {
          if (changed('hidden')) target.hidden = v.hidden;
          if (changed('hiddenExpression'))
            target.hiddenExpression = v.hiddenExpression || null;
        }
        next.hiddenRows ??= {};
        next.hiddenColumns ??= {};
        next.rowHiddenExpressions ??= {};
        for (
          let r = formRange.value.startRow;
          r <= formRange.value.endRow;
          r++
        ) {
          if (changed('rowHidden')) next.hiddenRows[r] = v.rowHidden;
          if (changed('rowHiddenExpression'))
            next.rowHiddenExpressions[r] = v.rowHiddenExpression || '';
        }
        for (
          let c = formRange.value.startColumn;
          c <= formRange.value.endColumn;
          c++
        )
          if (changed('columnHidden')) next.hiddenColumns[c] = v.columnHidden;
        initialCellValues = { ...v };
        Object.assign(currentSheet.value, next);
        emitChange();
        return true;
      } catch (error) {
        message.error(
          error instanceof Error
            ? error.message
            : $t('designer.couldNotApplyCellSettings'),
        );
        return false;
      }
    };
    const source = (() => {
      if (cell.value.binding) {
        return 'BINDING';
      }
      if (cell.value.expression) {
        return 'EXPRESSION';
      }
      return 'STATIC';
    })();
    if (
      singleCell.value &&
      (source !== v.source || (source === 'BINDING' && changed('binding'))) &&
      (source !== 'STATIC' ||
        (cell.value.value !== '' &&
          cell.value.value !== null &&
          cell.value.value !== undefined))
    )
      return new Promise<boolean>((resolve) =>
        Modal.confirm({
          title: $t('designer.changeContentSource'),
          okText: $t('designer.confirmReplacement'),
          cancelText: $t('designer.cancel'),
          content: $t('designer.replacement', [
            cell.value.binding
              ? bindingName(initial.binding ?? '')
              : (cell.value.expression ??
                String(cell.value.value ?? $t('designer.blank'))),
            (() => {
              if (v.source === 'BINDING') {
                return bindingName(v.binding);
              }
              if (v.source === 'EXPRESSION') {
                return v.expression;
              }
              return v.value || $t('designer.blank');
            })(),
          ]),
          onOk: () => {
            resolve(apply());
          },
          onCancel: () => {
            void cellFormApi.setValues(initial);
            resolve(false);
          },
        }),
      );
    return apply();
  }

  return { cell, singleCell, applyCellForm, CellForm };
}
