import type {
  DatasetDescription,
  ReportDataset,
  ReportDefinition,
  ReportField,
} from '../../../../api/designer/sys-report/model';

import { $t } from '@joeable/core/locales';

import { clone, newId } from './model';
import { parameterProblems } from './parameters';
import { referenceIndex } from './references';

export const STATIC_JSON = 'designer.static-json';
export const API = 'designer.api';
export type DatasetSource = 'api' | 'business' | 'json';
export const datasetSources = [
  {
    key: 'business',
    get label() {
      return $t('designer.localBusinessData');
    },
  },
  {
    key: 'api',
    get label() {
      return $t('designer.externalApi');
    },
  },
  {
    key: 'json',
    get label() {
      return $t('designer.staticData');
    },
  },
] satisfies { key: DatasetSource; label: string }[];
export function sourceName(provider: string) {
  switch (provider) {
    case STATIC_JSON: {
      return $t('designer.staticDataJson');
    }
    case API: {
      return $t('designer.externalDataApi');
    }
    default: {
      return $t('designer.localBusinessDataJava');
    }
  }
}
const resultPathPattern =
  /^[A-Za-z_][A-Za-z0-9_]*(?:\.[A-Za-z_][A-Za-z0-9_]*|\[\d{1,5}\])*$/;
// 跟随 ReportValues.path 读取结果。保留原文中的数字字面量，预览不改写数据源。
export function jsonTable(raw: string, path = '') {
  if (path.trim() && !resultPathPattern.test(path)) return undefined;
  try {
    JSON.parse(raw);
    let selected: unknown = JSON.parse(
      raw.replaceAll(
        /"(?:\\.|[^"\\])*"|-?\d+(?:\.\d+)?(?:[Ee][+-]?\d+)?/g,
        (t) => (t.startsWith('"') ? t : `"${t}"`),
      ),
    );
    if (path.trim()) {
      for (const key of path
        .replaceAll('[', '.')
        .replaceAll(']', '')
        .split('.')) {
        if (!selected || typeof selected !== 'object') return undefined;
        if (Array.isArray(selected)) {
          if (!/^\d+$/.test(key)) return undefined;
          selected = selected[Number(key)];
        } else {
          if (!Object.hasOwn(selected, key)) return undefined;
          selected = Reflect.get(selected, key);
        }
      }
    }
    const values = Array.isArray(selected) ? selected : [selected];
    if (
      !values.every(
        (r): r is Record<string, unknown> =>
          !!r && typeof r === 'object' && !Array.isArray(r),
      )
    )
      return undefined;
    const rows = values.slice(0, 50);
    return {
      rows,
      columns: [...new Set(rows.flatMap((r) => Object.keys(r)))].slice(0, 200),
    };
  } catch {
    return undefined;
  }
}
function apiSource(dataset: ReportDataset) {
  return ['url', 'method', 'parameterMode', 'resultPath', 'authRef'].map(
    (key) => Reflect.get(dataset.config, key),
  );
}
export function newDataset(
  definition: ReportDefinition,
  source: DatasetSource = 'business',
): ReportDataset {
  let index = 0;
  let datasetCode = 'data';
  while (definition.datasets.some((d) => d.datasetCode === datasetCode))
    datasetCode = `data${++index}`;
  const dataset: ReportDataset = {
    sysReportDatasetId: newId(),
    datasetCode,
    datasetName: $t('designer.businessData'),
    providerCode: '',
    config: {},
    fields: [],
    params: [],
  };
  if (source === 'json') {
    dataset.datasetName = $t('designer.staticData');
    dataset.providerCode = STATIC_JSON;
    dataset.config = { jsonText: '[\n  { "name": "示例", "amount": 100 }\n]' };
  } else if (source === 'api') {
    dataset.datasetName = $t('designer.externalApiData');
    dataset.providerCode = API;
    dataset.config = {
      url: '',
      authRef: '',
      method: 'POST',
      parameterMode: 'JSON',
      resultPath: '',
      parameterMappings: {},
    };
  }
  return dataset;
}

export function datasetReferences(
  definition: ReportDefinition,
  dataset: ReportDataset,
  field?: ReportField,
): string[] {
  return referenceIndex(
    definition,
    dataset,
  )(field?.sysReportDatasetFieldId).map((t) => t.label);
}

export interface FieldChange {
  fieldCode: string;
  kind: '新增' | '移除' | '类型变化';
  references: string[];
}
export function synchronizeFields(
  definition: ReportDefinition,
  dataset: ReportDataset,
  description: DatasetDescription,
  refs = referenceIndex(definition, dataset),
) {
  const changes: FieldChange[] = [];
  const byCode = new Map(dataset.fields.map((f) => [f.fieldCode, f]));
  const editable = [API, STATIC_JSON].includes(dataset.providerCode);
  const fields = description.fields.map((source) => {
    const current = byCode.get(source.fieldCode);
    if (!current) {
      changes.push({
        fieldCode: source.fieldCode,
        kind: '新增',
        references: [],
      });
      return { ...clone(source), sysReportDatasetFieldId: newId() };
    }
    if (!editable && current.dataType !== source.dataType)
      changes.push({
        fieldCode: source.fieldCode,
        kind: '类型变化',
        references: refs(current.sysReportDatasetFieldId).map((t) => t.label),
      });
    return {
      ...clone(current),
      dataType: editable ? current.dataType : source.dataType,
    };
  });
  // 空 JSON 不能证明原字段消失，保留手工声明的结构。
  if (editable && description.fields.length === 0 && !description.rowCount)
    return { fields: clone(dataset.fields), changes };
  for (const current of dataset.fields)
    if (!fields.some((field) => field.fieldCode === current.fieldCode))
      changes.push({
        fieldCode: current.fieldCode,
        kind: '移除',
        references: refs(current.sysReportDatasetFieldId).map((t) => t.label),
      });
  return { fields, changes };
}

export function validateDatasetChange(
  definition: ReportDefinition,
  draft: ReportDataset,
  original?: ReportDataset,
) {
  const code = /^[A-Za-z_][A-Za-z0-9_]{0,49}$/;
  if (!draft.datasetName.trim() || draft.datasetName.length > 100)
    throw new Error($t('designer.enterADatasetNameOfUpTo'));
  if (!code.test(draft.datasetCode))
    throw new Error($t('designer.startTheDatasetCodeWithALetter'));
  if (
    definition.datasets.some(
      (d) =>
        d.sysReportDatasetId !== draft.sysReportDatasetId &&
        d.datasetCode === draft.datasetCode,
    )
  )
    throw new Error($t('designer.duplicateDatasetCode'));
  if (!draft.providerCode)
    throw new Error($t('designer.selectABusinessDataSource'));
  if (draft.providerCode === API) {
    const config = draft.config;
    if ('serviceId' in config || 'path' in config)
      throw new Error($t('designer.reconfigureTheLegacyInternalSourceAsLocal'));
    try {
      const target = new URL(String(config.url));
      if (
        !['http:', 'https:'].includes(target.protocol) ||
        target.username ||
        target.password ||
        target.search ||
        target.hash
      )
        throw new Error($t('designer.invalidApiUrl'));
    } catch {
      throw new Error($t('designer.enterAFullHttpOrHttpsUrl'));
    }
    if (
      !['GET', 'POST'].includes(String(config.method)) ||
      !['JSON', 'QUERY'].includes(String(config.parameterMode)) ||
      (config.method === 'GET' && config.parameterMode !== 'QUERY')
    )
      throw new Error($t('designer.invalidRequestMethodOrParameterLocation'));
    if (
      config.resultPath &&
      (typeof config.resultPath !== 'string' ||
        !resultPathPattern.test(config.resultPath))
    )
      throw new Error($t('designer.invalidApiDataPath'));
    const mappings = config.parameterMappings;
    const targets = draft.params.map((p) =>
      String(
        mappings && typeof mappings === 'object'
          ? (Reflect.get(mappings, p.paramCode) ?? p.paramCode)
          : p.paramCode,
      ),
    );
    if (
      targets.some(
        (name) =>
          !code.test(name) ||
          ['__proto__', 'constructor', 'prototype'].includes(name),
      ) ||
      new Set(targets).size !== targets.length
    )
      throw new Error($t('designer.invalidOrDuplicateParameterMapping'));
  }
  if (![API, STATIC_JSON].includes(draft.providerCode)) {
    const problem = parameterProblems(draft).problems.values().next().value;
    if (problem) throw new Error(problem);
  }
  if (draft.fields.length > 200 || draft.params.length > 100)
    throw new Error($t('designer.upTo200FieldsAnd100Parameters'));
  if (
    draft.fields.some((field) =>
      ['__proto__', 'constructor', 'prototype'].includes(field.fieldCode),
    )
  )
    throw new Error($t('designer.invalidFieldCode'));
  for (const [values, label] of [
    [draft.fields.map((f) => f.fieldCode), $t('designer.field')],
    [draft.params.map((p) => p.paramCode), $t('designer.parameter')],
  ] as const) {
    if (
      values.some((v) => !code.test(v)) ||
      new Set(values).size !== values.length
    )
      throw new Error($t('designer.duplicateCode', [label]));
  }
  if (
    draft.fields.some((f) => !f.fieldName.trim()) ||
    draft.params.some((p) => !p.paramName.trim())
  )
    throw new Error($t('designer.enterFieldAndParameterNames'));
  if (!original) return;
  const refs = referenceIndex(definition, original);
  const references = refs().map((t) => t.label);
  if (
    (draft.datasetCode !== original.datasetCode ||
      draft.providerCode !== original.providerCode ||
      (draft.providerCode === API &&
        JSON.stringify(apiSource(draft)) !==
          JSON.stringify(apiSource(original)))) &&
    references.length > 0
  )
    throw new Error(
      $t('designer.datasetInUseMessage', [references.join('、')]),
    );
  for (const old of original.fields) {
    const next = draft.fields.find(
      (f) => f.sysReportDatasetFieldId === old.sysReportDatasetFieldId,
    );
    if (
      !next ||
      next.fieldCode !== old.fieldCode ||
      next.dataType !== old.dataType
    ) {
      const used = refs(old.sysReportDatasetFieldId).map((t) => t.label);
      if (used.length > 0)
        throw new Error(
          $t('designer.fieldUsedBy', [old.fieldName, used.join('、')]),
        );
    }
  }
  for (const old of original.params) {
    const next = draft.params.find(
      (p) => p.sysReportDatasetParamId === old.sysReportDatasetParamId,
    );
    if (
      (!next ||
        next.paramCode !== old.paramCode ||
        next.dataType !== old.dataType) &&
      refs(`param:${old.paramCode}`).length > 0
    )
      throw new Error($t('designer.parameterInExpression', [old.paramName]));
  }
}
