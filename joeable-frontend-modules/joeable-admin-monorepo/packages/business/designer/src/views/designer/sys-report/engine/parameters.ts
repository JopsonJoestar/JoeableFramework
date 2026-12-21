import type {
  ReportDataset,
  ReportParam,
  RuntimeParameter,
} from '../../../../api/designer/sys-report/model';

import { $t } from '@joeable/core/locales';

export function missingParameter(value: unknown) {
  return (
    value === null ||
    value === undefined ||
    (typeof value === 'string' && !value.trim()) ||
    (Array.isArray(value) && value.length === 0)
  );
}

export function parameterTarget(dataset: ReportDataset, param: ReportParam) {
  const map = dataset.config.parameterMappings;
  return map && typeof map === 'object' && Object.hasOwn(map, param.paramCode)
    ? String(Reflect.get(map, param.paramCode) ?? '')
    : param.paramCode;
}

export type SourceParameter = Pick<
  ReportParam,
  'dataType' | 'defaultValue' | 'paramCode' | 'paramName' | 'required'
>;

export function parameterProblems(
  dataset: ReportDataset,
  declarations?: SourceParameter[],
) {
  const seen = new Set<string>();
  const targets = new Map<string, string>();
  const problems = new Map<string, string>();
  const source = new Map(declarations?.map((p) => [p.paramCode, p]));
  for (const p of dataset.params) {
    const target = parameterTarget(dataset, p);
    const declared = source.get(target);
    const duplicate = targets.get(target);
    let issue = '';
    if (
      !/^[A-Za-z_][A-Za-z0-9_]{0,49}$/.test(p.paramCode) ||
      seen.has(p.paramCode)
    )
      issue = $t('designer.invalidOrDuplicateParameterCode');
    else if (!target.trim()) issue = $t('designer.enterAMappingTarget');
    else if (duplicate) issue = $t('designer.duplicateMapping', [duplicate]);
    else if (declarations && !declared)
      issue = $t('designer.missingMappingTargetSelectAgainOrSync');
    else if (declared && declared.dataType !== p.dataType)
      issue = $t('designer.parameterTypeChangedSyncParameters');
    else if (declared?.required && !p.required)
      issue = $t('designer.theSourceRequiresThisParameterSyncParameters');
    if (issue) problems.set(p.sysReportDatasetParamId, issue);
    targets.set(target, p.paramCode);
    seen.add(p.paramCode);
  }
  const missing = declarations?.filter(
    (p) =>
      p.required &&
      missingParameter(p.defaultValue) &&
      !targets.has(p.paramCode),
  );
  return { problems, missing: missing ?? [] };
}

export const parameterControls: Record<
  ReportParam['dataType'],
  ReportParam['controlType']
> = {
  STRING: 'Input',
  DECIMAL: 'InputNumber',
  INTEGER: 'InputNumber',
  BOOLEAN: 'Switch',
  DATE: 'DatePicker',
  DATETIME: 'DatePicker',
  STRING_ARRAY: 'MultiSelect',
  DECIMAL_ARRAY: 'MultiSelect',
};
export function compatibleControl(
  type: ReportParam['dataType'],
  control: ReportParam['controlType'],
) {
  return (
    parameterControls[type] === control ||
    (!type.endsWith('_ARRAY') && (control === 'Select' || control === 'Input'))
  );
}

export function parameterDefaults(
  definitions: RuntimeParameter[],
  values: Record<string, unknown> = {},
) {
  return Object.fromEntries(
    definitions.map((param) => [
      param.paramCode,
      (() => {
        if (Object.hasOwn(values, param.paramCode)) {
          return values[param.paramCode];
        }
        if (Array.isArray(param.defaultValue)) {
          return [...param.defaultValue];
        }
        return param.defaultValue ?? null;
      })(),
    ]),
  );
}

export function validateParameters(
  definitions: RuntimeParameter[],
  values: Record<string, unknown>,
) {
  for (const param of definitions) {
    const value = values[param.paramCode];
    if (param.required && missingParameter(value))
      throw new Error($t('designer.enterParameter', [param.paramName]));
    if (missingParameter(value) || !param.dataType.endsWith('_ARRAY')) continue;
    if (
      !Array.isArray(value) ||
      value.length > 1000 ||
      value.some(
        (item) =>
          (typeof item !== 'string' && typeof item !== 'number') ||
          String(item).trim() === '' ||
          (param.dataType === 'STRING_ARRAY'
            ? typeof item !== 'string'
            : !/^[+-]?(?:\d+(?:\.\d*)?|\.\d+)(?:[eE][+-]?\d+)?$/.test(
                String(item),
              )),
      )
    )
      throw new Error($t('designer.invalidList', [param.paramName]));
  }
}
