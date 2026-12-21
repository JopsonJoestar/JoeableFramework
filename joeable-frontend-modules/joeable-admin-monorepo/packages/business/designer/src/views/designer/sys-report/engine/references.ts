import type {
  ReportDataset,
  ReportDefinition,
  ReportSheet,
} from '../../../../api/designer/sys-report/model';

import { $t } from '@joeable/core/locales';

import { address } from './grid';

// 先识别完整字符串，只有字段下标中的引号可以参与路径匹配。
function expressionPath(text: string) {
  return text
    .replaceAll(
      /\[\s*(?:'(\w+)'|"(\w+)")\s*\]|'(?:\\.|[^'\\])*'|"(?:\\.|[^"\\])*"/g,
      (_match, a?: string, b?: string) => (a || b ? `.${a ?? b}` : ' '),
    )
    .replaceAll(/\s*\.\s*/g, '.');
}
function contextDataset(sheet: ReportSheet, row: number, column?: number) {
  let owner: ReportSheet['regions'][number] | undefined;
  for (const r of sheet.regions) {
    if (
      row < r.startRow ||
      row > r.endRow ||
      (column !== undefined && (column < r.startColumn || column > r.endColumn))
    )
      continue;
    if (
      !owner ||
      (r.startRow >= owner.startRow &&
        r.endRow <= owner.endRow &&
        r.startColumn >= owner.startColumn &&
        r.endColumn <= owner.endColumn)
    )
      owner = r;
  }
  return owner?.datasetId;
}
export interface ReferenceTarget {
  label: string;
  sheetId?: string;
  row?: number;
  column?: number;
  objectId?: string;
  section: 'cell' | 'layers' | 'links' | 'regions';
}
// 同步期间只遍历一次模板。索引不会在编辑会话之间共享。
export function referenceIndex(
  definition: ReportDefinition,
  dataset: ReportDataset,
  options: { includeDirectBindings?: boolean } = {},
) {
  const references = new Map<string, Map<string, ReferenceTarget>>();
  const datasetId = dataset.sysReportDatasetId;
  const fields = new Map(
    dataset.fields.map((f) => [f.fieldCode, f.sysReportDatasetFieldId]),
  );
  function add(target: ReferenceTarget, id?: null | string) {
    for (const key of id ? [datasetId, id] : [datasetId]) {
      let values = references.get(key);
      if (!values) {
        values = new Map();
        references.set(key, values);
      }
      values.set(target.label, target);
    }
  }
  const sheets = new Map(definition.sheets.map((s) => [s.sysReportSheetId, s]));
  function scan(target: ReferenceTarget, source?: null | string) {
    if (!source) return;
    const normalized = expressionPath(source);
    for (const m of normalized.matchAll(
      /\b(data|params|row|group)\.(\w+)(?:\.(\w+))?/g,
    )) {
      const [, scope, name, code] = m;
      if (!name) continue;
      if (scope === 'row' || scope === 'group') {
        if (!fields.has(name)) continue;
        const sheet = target.sheetId && sheets.get(target.sheetId);
        const owner =
          sheet && target.row !== undefined
            ? contextDataset(sheet, target.row, target.column)
            : undefined;
        if (!owner || owner === datasetId) add(target, fields.get(name));
      } else if (name === dataset.datasetCode) {
        add(
          target,
          (() => {
            if (code) {
              if (scope === 'params') {
                return `param:${code}`;
              }
              return fields.get(code);
            }
            return undefined;
          })(),
        );
      }
    }
  }
  for (const sheet of definition.sheets) {
    const sheetId = sheet.sysReportSheetId;
    const prefix = `${sheet.sheetName} · `;
    for (const [row, expression] of Object.entries(
      sheet.rowHiddenExpressions ?? {},
    ))
      scan(
        {
          sheetId,
          row: Number(row),
          section: 'cell',
          label: $t('designer.rowVisibility', [prefix, Number(row) + 1]),
        },
        expression,
      );
    for (const c of sheet.cells) {
      if (
        !c.binding &&
        !c.expression &&
        !c.hiddenExpression &&
        c.conditions.length === 0
      )
        continue;
      const target: ReferenceTarget = {
        sheetId,
        row: c.row,
        column: c.column,
        section: 'cell',
        label: prefix + address(c.row, c.column),
      };
      if (
        options.includeDirectBindings !== false &&
        c.binding?.datasetId === datasetId
      )
        add(target, c.binding.fieldId);
      scan(target, c.expression);
      scan(target, c.hiddenExpression);
      for (const condition of c.conditions) scan(target, condition.expression);
    }
    for (const r of sheet.regions) {
      if (r.datasetId !== datasetId) continue;
      const target: ReferenceTarget = {
        sheetId,
        row: r.startRow,
        column: r.startColumn,
        section: 'regions',
        objectId: r.id,
        label: $t('designer.referencedRegion', [
          prefix,
          address(r.startRow, r.startColumn),
        ]),
      };
      add(target);
      for (const id of [
        ...r.groupFieldIds,
        r.rowFieldId,
        r.columnFieldId,
        r.valueFieldId,
      ])
        if (id) add(target, id);
    }
    for (const l of sheet.layers) {
      const target: ReferenceTarget = {
        sheetId,
        row: l.anchorRow,
        column: l.anchorColumn,
        section: 'layers',
        objectId: l.id,
        label: $t('designer.referencedLayer', [
          prefix + l.type,
          address(l.anchorRow, l.anchorColumn),
        ]),
      };
      if (l.datasetId === datasetId) {
        add(target, l.categoryFieldId);
        add(target, l.valueFieldId);
      }
      scan(target, l.expression);
    }
  }
  for (const link of definition.links) {
    const target: ReferenceTarget = {
      section: 'links',
      objectId: link.sysReportLinkId,
      sheetId: link.sysReportSheetId ?? undefined,
      label: $t('designer.linkName', [link.linkName]),
    };
    const values = JSON.stringify(link.config);
    if (values.includes(datasetId)) add(target);
    for (const id of fields.values())
      if (values.includes(`"${id}"`)) add(target, id);
    for (const expr of Object.values(link.config.parameterMappings ?? {}))
      scan(target, expr);
    scan(target, link.config.url);
  }
  return (key = datasetId) => [...(references.get(key)?.values() ?? [])];
}
