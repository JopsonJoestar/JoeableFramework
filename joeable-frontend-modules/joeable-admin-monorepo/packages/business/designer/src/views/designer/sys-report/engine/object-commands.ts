import type {
  Merge,
  Region,
  ReportCell,
  ReportDataset,
  ReportDefinition,
  ReportLayer,
  ReportLink,
  ReportSheet,
} from '../../../../api/designer/sys-report/model';

import { $t } from '@joeable/core/locales';

import { address, rangeAddress, selectedCell } from './grid';
import { clone, newId } from './model';

export const charts = {
  get bar() {
    return $t('designer.barChart');
  },
  get line() {
    return $t('designer.lineChart');
  },
  get pie() {
    return $t('designer.pieChart');
  },
};
export const codes = {
  get QR_CODE() {
    return $t('designer.qrCode');
  },
  CODE_128: 'Code 128',
  EAN_13: 'EAN-13',
};
export const regionLabels = {
  get DETAIL() {
    return $t('designer.detail');
  },
  get GROUP() {
    return $t('designer.group');
  },
  get CROSSTAB() {
    return $t('designer.crosstab');
  },
};
export const linkLabels = {
  get DATASET_RELATION() {
    return $t('designer.masterDetailLabel');
  },
  get REPORT_DRILL() {
    return $t('designer.drillDown');
  },
  get URL() {
    return $t('designer.externalUrl');
  },
};
export const arrangeLabels = {
  get front() {
    return $t('designer.bringFront');
  },
  get up() {
    return $t('designer.layerUp');
  },
  get down() {
    return $t('designer.layerDown');
  },
  get back() {
    return $t('designer.sendBack');
  },
};
export type LayerOrder = keyof typeof arrangeLabels;
export type InsertKind =
  | 'IMAGE'
  | 'TEXT'
  | keyof typeof charts
  | keyof typeof codes
  | Region['type']
  | ReportLink['linkType'];
export type ObjectDraft =
  | { kind: 'layers'; value: ReportLayer }
  | { kind: 'links'; value: ReportLink; cell?: ReportCell }
  | { kind: 'regions'; value: Region };
export interface ObjectTarget {
  kind: ObjectDraft['kind'];
  id: string;
}
export interface ObjectItem extends ObjectTarget {
  title: string;
  label: string;
  icon: string;
  location: string;
  range?: Merge;
  relation?: boolean;
  sourceId?: string;
}
export function layerTitle(layer: ReportLayer) {
  switch (layer.type) {
    case 'IMAGE': {
      return $t('designer.image');
    }
    case 'TEXT': {
      return $t('designer.textBox');
    }
    case 'BARCODE': {
      return codes[layer.barcodeFormat] ?? $t('designer.barcode');
    }
    case 'CHART': {
      return charts[layer.chartType] ?? $t('designer.chart');
    }
  }
  return $t('designer.needsSetup');
}
export function layerInfo(layer: ReportLayer, datasets: ReportDataset[]) {
  const title = layerTitle(layer);
  const dataset = datasets.find(
    (d) => d.sysReportDatasetId === layer.datasetId,
  );
  const field = (id?: null | string) =>
    dataset?.fields.find((f) => f.sysReportDatasetFieldId === id)?.fieldName;
  const category = field(layer.categoryFieldId);
  const value = field(layer.valueFieldId);
  const text = layer.type === 'CHART' ? value : layer.expression || layer.text;
  let icon = 'type';
  let pending = !text?.trim();
  if (layer.type === 'CHART') {
    icon =
      { bar: 'chart-column', line: 'chart-line', pie: 'chart-pie' }[
        layer.chartType
      ] ?? 'chart-column';
    pending = !category || !value || !dataset;
  } else if (layer.type === 'IMAGE') {
    icon = 'image';
    pending = !layer.fileId;
  } else if (layer.type === 'BARCODE') {
    icon = layer.barcodeFormat === 'QR_CODE' ? 'qr-code' : 'barcode';
  }
  return {
    icon,
    title,
    category,
    value,
    dataset: dataset?.datasetName,
    pending,
    label: [title, text?.slice(0, 40), pending ? $t('designer.needsSetup') : '']
      .filter(Boolean)
      .join(' · '),
  };
}

export function sheetObjects(definition: ReportDefinition, sheet: ReportSheet) {
  const datasets = definition.datasets;
  const name = (id?: string) =>
    datasets.find((d) => d.sysReportDatasetId === id)?.datasetName ??
    $t('designer.needsSetup');
  const items: ObjectItem[] = [];
  for (const r of sheet.regions) {
    const title = regionLabels[r.type];
    items.push({
      kind: 'regions',
      id: r.id,
      icon: 'table-properties',
      title: $t('designer.regionTitle', [title]),
      label: `${title} · ${name(r.datasetId)}`,
      range: r,
      location: rangeAddress(r),
    });
  }
  for (const l of sheet.layers.toSorted((a, b) => b.zIndex - a.zIndex)) {
    const { icon, title, label } = layerInfo(l, datasets);
    items.push({
      kind: 'layers',
      id: l.id,
      icon,
      title,
      label,
      location: address(l.anchorRow, l.anchorColumn),
      range: {
        startRow: l.anchorRow,
        endRow: l.anchorRow,
        startColumn: l.anchorColumn,
        endColumn: l.anchorColumn,
      },
    });
  }
  for (const link of definition.links) {
    const relation = link.linkType === 'DATASET_RELATION';
    if (!relation && link.sysReportSheetId !== sheet.sysReportSheetId) continue;
    const title = linkLabels[link.linkType];
    const source = relation
      ? undefined
      : items.find((i) => i.id === link.sourceKey)?.range;
    const cell =
      relation || source
        ? undefined
        : sheet.cells.find((c) => c.id === link.sourceKey);
    const range = cell
      ? {
          startRow: cell.row,
          endRow: cell.row,
          startColumn: cell.column,
          endColumn: cell.column,
        }
      : source;
    const caption = link.linkName === title ? '' : link.linkName;
    items.push({
      kind: 'links',
      id: link.sysReportLinkId,
      relation,
      sourceId: relation ? undefined : (link.sourceKey ?? undefined),
      icon: relation ? 'workflow' : 'link',
      title,
      label: relation
        ? `${name(
            link.config.sourceDatasetId,
          )} → ${name(link.config.targetDatasetId)}`
        : [title, caption].filter(Boolean).join(' · '),
      location: range ? rangeAddress(range) : '',
      range,
    });
  }
  const counts = new Map<string, number>();
  for (const item of items) {
    const key = `${item.label}@${item.location}`;
    const n = (counts.get(key) ?? 0) + 1;
    counts.set(key, n);
    if (n > 1) item.label += ` (${n})`;
  }
  return items;
}

export function newObject(
  kind: InsertKind,
  sheet: ReportSheet,
  selection: Merge,
  datasetId?: string,
  sourceId?: string,
): ObjectDraft {
  const { startRow: row, startColumn: column } = selection;
  switch (kind) {
    case 'DETAIL':
    case 'GROUP':
    case 'CROSSTAB': {
      return {
        kind: 'regions',
        value: {
          ...selection,
          id: newId(),
          type: kind,
          datasetId: datasetId ?? '',
          direction: 'ROWS',
          headerRows: 0,
          footerRows: 0,
          groupFieldIds: [],
          aggregate: 'SUM',
        },
      };
    }
    case 'DATASET_RELATION': {
      return {
        kind: 'links',
        value: {
          sysReportLinkId: newId(),
          linkType: kind,
          linkName: linkLabels[kind],
          config: { sourceDatasetId: datasetId },
        },
      };
    }
    case 'URL':
    case 'REPORT_DRILL': {
      // 空单元格仅在确认时和交互一起提交。
      const existing = sheet.cells.find(
        (c) => c.row === row && c.column === column,
      );
      const cell =
        sourceId || existing
          ? undefined
          : selectedCell({ ...sheet, cells: [] }, row, column);
      return {
        kind: 'links',
        cell,
        value: {
          sysReportLinkId: newId(),
          linkName: linkLabels[kind],
          linkType: kind,
          sourceKey: sourceId ?? existing?.id ?? cell?.id,
          sysReportSheetId: sheet.sysReportSheetId,
          config: {},
        },
      };
    }
    default: {
      const chart = kind === 'bar' || kind === 'line' || kind === 'pie';
      let type: ReportLayer['type'] = 'BARCODE';
      if (kind === 'IMAGE' || kind === 'TEXT') type = kind;
      else if (chart) type = 'CHART';
      return {
        kind: 'layers',
        value: {
          id: newId(),
          type,
          anchorRow: row,
          anchorColumn: column,
          offsetX: 0,
          offsetY: 0,
          width: chart ? 80 : 40,
          height: { BARCODE: 40, CHART: 50, IMAGE: 20, TEXT: 20 }[type],
          imageFit: 'CONTAIN',
          chartType: chart ? kind : 'bar',
          chartData: [],
          datasetId: chart ? datasetId : undefined,
          barcodeFormat:
            kind === 'QR_CODE' || kind === 'CODE_128' || kind === 'EAN_13'
              ? kind
              : 'QR_CODE',
          zIndex: Math.max(-1, ...sheet.layers.map((l) => l.zIndex)) + 1,
        },
      };
    }
  }
}
export function objectTarget(draft: ObjectDraft): ObjectTarget {
  return {
    kind: draft.kind,
    id: draft.kind === 'links' ? draft.value.sysReportLinkId : draft.value.id,
  };
}
export function draftTitle(draft: ObjectDraft) {
  if (draft.kind === 'layers') return layerTitle(draft.value);
  if (draft.kind === 'links') return linkLabels[draft.value.linkType];
  return $t('designer.regionTitle', [regionLabels[draft.value.type]]);
}
export function objectIssue(
  draft: ObjectDraft,
  definition: ReportDefinition,
  sheet: ReportSheet,
) {
  const issue = (field: string, message: string) => ({ field, message });
  const dataset = (id?: null | string) =>
    definition.datasets.find((d) => d.sysReportDatasetId === id);
  const field = (ds?: null | string, id?: null | string) =>
    dataset(ds)?.fields.find((f) => f.sysReportDatasetFieldId === id);
  if (draft.kind === 'layers') {
    const l = draft.value;
    if (l.type === 'CHART') {
      if (!dataset(l.datasetId))
        return issue('dataset', $t('designer.chartDatasetRequired'));
      if (!field(l.datasetId, l.categoryFieldId))
        return issue('category', $t('designer.chooseCategory'));
      const value = field(l.datasetId, l.valueFieldId);
      if (!value) return issue('value', $t('designer.chooseValue'));
      if (
        !['DECIMAL', 'INTEGER'].includes(value.dataType) &&
        !sheet.layers.some(
          (old) => old.id === l.id && old.valueFieldId === l.valueFieldId,
        )
      )
        return issue('value', $t('designer.numberFieldRequired'));
    }
    if (l.type === 'IMAGE' && !l.fileId)
      return issue('image', $t('designer.uploadImageFirst'));
    if ((l.type === 'TEXT' || l.type === 'BARCODE') && !l.expression?.trim()) {
      if (!l.text?.trim()) return issue('text', $t('designer.contentRequired'));
      if (
        l.type === 'BARCODE' &&
        l.barcodeFormat === 'EAN_13' &&
        !/^\d{12,13}$/.test(l.text)
      )
        return issue('text', $t('designer.eanDigits'));
    }
  } else if (draft.kind === 'regions') {
    const r = draft.value;
    if (!dataset(r.datasetId))
      return issue('dataset', $t('designer.regionSourceRequired'));
    if (
      r.type === 'GROUP' &&
      (r.groupFieldIds.length === 0 ||
        r.groupFieldIds.some((id) => !field(r.datasetId, id)))
    )
      return issue('group', $t('designer.groupFieldRequired'));
    if (r.type === 'CROSSTAB') {
      if (!field(r.datasetId, r.rowFieldId))
        return issue('row', $t('designer.rowFieldRequired'));
      if (!field(r.datasetId, r.columnFieldId))
        return issue('column', $t('designer.columnFieldRequired'));
      if (!field(r.datasetId, r.valueFieldId))
        return issue('value', $t('designer.aggregateFieldRequired'));
    }
    if (
      !Number.isInteger(r.headerRows) ||
      !Number.isInteger(r.footerRows) ||
      r.headerRows + r.footerRows > r.endRow - r.startRow
    )
      return issue('header', $t('designer.keepDetailRow'));
    if (r.parentId) {
      const parent = sheet.regions.find((p) => p.id === r.parentId);
      if (
        !parent ||
        parent.startRow + parent.headerRows > r.startRow ||
        parent.endRow - parent.footerRows < r.endRow ||
        parent.startColumn > r.startColumn ||
        parent.endColumn < r.endColumn ||
        (parent.startRow === r.startRow && parent.endRow === r.endRow)
      )
        return issue('parent', $t('designer.childRegionBounds'));
      const relation = definition.links.find(
        (l) =>
          l.sysReportLinkId === r.relationId &&
          l.linkType === 'DATASET_RELATION',
      );
      if (
        !relation ||
        relation.config.sourceDatasetId !== parent.datasetId ||
        relation.config.targetDatasetId !== r.datasetId
      )
        return issue('relation', $t('designer.matchingRelation'));
    }
    for (const other of sheet.regions) {
      if (
        other.id === r.id ||
        (other.parentId || null) !== (r.parentId || null)
      )
        continue;
      if (other.direction !== r.direction)
        return issue('direction', $t('designer.siblingDirection'));
      const overlap =
        r.direction === 'ROWS'
          ? r.startRow <= other.endRow && other.startRow <= r.endRow
          : r.startColumn <= other.endColumn &&
            other.startColumn <= r.endColumn;
      if (overlap)
        return issue(
          'range',
          $t('designer.overlapWithRegion', [rangeAddress(other)]),
        );
    }
  } else {
    const l = draft.value;
    const c = l.config;
    if (!l.linkName.trim() || l.linkName.length > 100)
      return issue('name', $t('designer.linkNameRequired'));
    if (l.linkType === 'DATASET_RELATION') {
      if (!dataset(c.sourceDatasetId))
        return issue('sourceDataset', $t('designer.masterRequired'));
      if (!field(c.sourceDatasetId, c.sourceFieldId))
        return issue('sourceField', $t('designer.masterKeyRequired'));
      if (!dataset(c.targetDatasetId))
        return issue('targetDataset', $t('designer.detailRequired'));
      if (!field(c.targetDatasetId, c.targetFieldId))
        return issue('targetField', $t('designer.detailKeyRequired'));
    } else {
      if (
        !l.sourceKey ||
        !(
          draft.cell?.id === l.sourceKey ||
          sheet.cells.some((x) => x.id === l.sourceKey) ||
          sheet.layers.some((x) => x.id === l.sourceKey) ||
          sheet.regions.some((x) => x.id === l.sourceKey)
        )
      )
        return issue('source', $t('designer.sourceOnSheet'));
      if (
        l.linkType === 'URL' &&
        (!c.url ||
          !/^https?:\/\//.test(c.url) ||
          !URL.canParse(c.url) ||
          c.url.length > 2000)
      )
        return issue('url', $t('designer.urlRequired'));
      if (
        l.linkType === 'REPORT_DRILL' &&
        !/^[0-9a-f]{32}$/.test(c.targetReportId ?? '')
      )
        return issue('target', $t('designer.drillIdRequired'));
    }
  }
  return undefined;
}

export function insertObject(
  draft: ObjectDraft,
  definition: ReportDefinition,
  sheet: ReportSheet,
) {
  const problem = objectIssue(draft, definition, sheet);
  if (problem) throw new Error(problem.message);
  if (draft.kind === 'layers') {
    if (sheet.layers.length >= 200) throw new Error($t('designer.maxLayers'));
    sheet.layers.push(clone(draft.value));
  } else if (draft.kind === 'regions') {
    if (sheet.regions.length >= 100) throw new Error($t('designer.maxRegions'));
    sheet.regions.push(clone(draft.value));
  } else {
    if (definition.links.length >= 200)
      throw new Error($t('designer.maxLinks'));
    if (draft.cell && draft.value.sourceKey === draft.cell.id) {
      if (definition.sheets.reduce((n, s) => n + s.cells.length, 0) >= 20_000)
        throw new Error($t('designer.tooManyCells'));
      sheet.cells = [...sheet.cells, clone(draft.cell)];
    }
    definition.links.push(clone(draft.value));
  }
}
export function removeObject(
  target: ObjectTarget,
  definition: ReportDefinition,
  sheet: ReportSheet,
) {
  const { kind, id } = target;
  if (kind === 'links') {
    if (
      definition.sheets.some((s) => s.regions.some((r) => r.relationId === id))
    )
      throw new Error($t('designer.childRegionsStillUseThisLink'));
    definition.links = definition.links.filter((l) => l.sysReportLinkId !== id);
  } else {
    if (
      definition.links.some(
        (l) => l.sourceKey === id && l.linkType !== 'DATASET_RELATION',
      )
    )
      throw new Error($t('designer.removeInteraction'));
    if (kind === 'layers')
      sheet.layers = sheet.layers.filter((l) => l.id !== id);
    else {
      if (sheet.regions.some((r) => r.parentId === id))
        throw new Error($t('designer.removeChildRegionsFirstLabel'));
      if (sheet.cells.some((c) => c.dynamicMerge?.regionId === id))
        throw new Error($t('designer.removeDynamicMergesUsingThisRegionFirst'));
      sheet.regions = sheet.regions.filter((r) => r.id !== id);
    }
  }
}
export function arrangeLayer(
  sheet: ReportSheet,
  id: string,
  order: LayerOrder,
) {
  const sorted = sheet.layers.toSorted((a, b) => a.zIndex - b.zIndex);
  const index = sorted.findIndex((x) => x.id === id);
  const last = sorted.length - 1;
  const dest = { front: last, back: 0, up: index + 1, down: index - 1 }[order];
  if (index === -1 || index === dest || dest < 0 || dest > last) return false;
  sorted.splice(dest, 0, ...sorted.splice(index, 1));
  sorted.forEach((l, i) => {
    l.zIndex = i;
  });
  return true;
}
export function millimeters(n: number) {
  return Math.round((n + Number.EPSILON) * 100) / 100;
}
