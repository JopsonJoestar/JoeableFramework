<script setup lang="ts">
import type {
  DataProvider,
  DatasetDescription,
  DatasetPreview,
  ReportDataset,
  ReportDefinition,
  ReportParam,
} from '../../../../api/designer/sys-report/model';
import type { FieldChange } from '../engine/datasets';
import type { ReportIssue } from '../engine/issues';
import type { ReferenceTarget } from '../engine/references';

import {
  computed,
  nextTick,
  onBeforeUnmount,
  onMounted,
  ref,
  watch,
} from 'vue';

import { useVbenModal } from '@vben/common-ui';

import { useVbenForm, z } from '@joeable/core/adapter/form';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { useJoeDict } from '@joeable/ui';
import {
  Alert,
  Button,
  Empty,
  Input,
  Modal,
  Select,
  Spin,
  Switch,
  TabPane,
  Tabs,
} from 'antdv-next';

import {
  doDatasetApiParse,
  doDatasetDescribe,
  doDatasetPreview,
} from '../../../../api/designer/sys-report';
import { extractRequestErrorMessage } from '../../../../api/designer/sys-report/sys-report-error';
import { useDatasetOptions } from '../composables/use-dataset-options';
import {
  API,
  datasetReferences,
  sourceName,
  STATIC_JSON,
  synchronizeFields,
  validateDatasetChange,
} from '../engine/datasets';
import { reportIssue } from '../engine/issues';
import { clone, newId } from '../engine/model';
import {
  compatibleControl,
  parameterControls,
  parameterProblems,
  parameterTarget,
  validateParameters,
} from '../engine/parameters';
import { referenceIndex } from '../engine/references';
import { requiredValue } from '../engine/required-value';
import JsonInput from './sys-report-json-input.vue';
import ParameterForm from './sys-report-parameter-form.vue';
import ParameterInput from './sys-report-parameter-input.vue';

const props = defineProps<{
  initial: ReportDataset;
  definition: ReportDefinition;
  providers: DataProvider[];
  syncOnOpen?: boolean;
  initialTab?: 'basic' | 'fields' | 'parameters' | 'test';
  issue?: ReportIssue;
}>();
const emit = defineEmits<{
  apply: [value: ReportDataset];
  close: [];
  locate: [target: ReferenceTarget];
}>();
const { hasPermission: hasAccessByCodes } = useSysRights();
const draft = ref(clone(props.initial));
const original = props.definition.datasets.find(
  (d) => d.sysReportDatasetId === props.initial.sysReportDatasetId,
);
const json = computed(() => draft.value.providerCode === STATIC_JSON);
const api = computed(() => draft.value.providerCode === API);
const { servicesError, servicesLoading, authReferences, loadOptions } =
  useDatasetOptions();
const editableFields = computed(() => json.value || api.value);
const provider = computed(() =>
  props.providers.find((p) => p.code === draft.value.providerCode),
);
const business = computed(() => !json.value && !api.value);
const loadedSchema = ref<DatasetDescription>();
const declaredParameters = computed(
  () => loadedSchema.value?.parameters ?? provider.value?.parameters ?? [],
);
const sourceReady = computed(() => !business.value || !!provider.value);
const issues = computed(() =>
  parameterProblems(
    draft.value,
    business.value && sourceReady.value ? declaredParameters.value : undefined,
  ),
);
function mandatory(param: ReportParam) {
  return declaredParameters.value.some(
    (p) => p.paramCode === mapping(param) && p.required,
  );
}
function mappedOptions(param: ReportParam) {
  const used = new Set(
    draft.value.params
      .filter(
        (p) => p.sysReportDatasetParamId !== param.sysReportDatasetParamId,
      )
      .map((entry) => mapping(entry)),
  );
  return declaredParameters.value.map((p) => ({
    value: p.paramCode,
    label: `${p.paramCode} · ${p.paramName}`,
    disabled: used.has(p.paramCode),
  }));
}
const sourceLocked = computed(
  () => !!original && datasetReferences(props.definition, original).length > 0,
);
const tab = ref<string>(props.initialTab ?? 'basic');
const error = ref(props.issue?.message ?? '');
const issueRow = ref(props.issue?.objectId);
function showIssueRow(el: unknown) {
  if (
    !(el instanceof HTMLElement) ||
    !issueRow.value ||
    el.dataset.objectId !== issueRow.value
  )
    return;
  void nextTick(() => {
    if (!el.isConnected || !issueRow.value) return;
    el.scrollIntoView({ block: 'center' });
    el.querySelector<HTMLElement>(
      'input:not([disabled]),[tabindex="0"]',
    )?.focus({ preventScroll: true });
  });
}
const applying = ref(false);
const describing = ref(false);
const testing = ref(false);
const busy = computed(
  () => describing.value || applying.value || testing.value,
);
const needsSync = ref(false);
const sourceStatus = computed(() => {
  if (describing.value || servicesLoading.value)
    return $t('designer.loadingFieldsAndParameters');
  if (servicesError.value)
    return $t('designer.couldNotLoadDataSourcesTryAgain');
  if (!sourceReady.value) return $t('designer.chooseABusinessDataSource');
  if (
    needsSync.value ||
    issues.value.problems.size > 0 ||
    issues.value.missing.length > 0
  )
    return $t('designer.checkTheSourceSchemaSyncFieldsAnd');
  return $t('designer.schemaLoaded', [
    draft.value.fields.length,
    draft.value.params.length,
  ]);
});
const testParameters = ref<Record<string, unknown>>({});
const testForm = ref<InstanceType<typeof ParameterForm>>();
const testValues = computed(() => {
  const values = { ...testParameters.value };
  return Object.fromEntries(
    draft.value.params.map((param) => [
      param.paramCode,
      Object.hasOwn(values, param.paramCode)
        ? values[param.paramCode]
        : param.defaultValue,
    ]),
  );
});
const testResult = ref<DatasetPreview>();
const pending = ref<{
  fields: ReportDataset['fields'];
  changes: FieldChange[];
  description: DatasetDescription;
}>();
const reviewedJson = ref('');
function jsonKey() {
  return JSON.stringify([
    draft.value.config.jsonText,
    draft.value.config.resultPath,
    draft.value.fields.map((f) => [f.sysReportDatasetFieldId, f.fieldCode]),
  ]);
}
const conflicts = ref<string[]>([]);
const references = computed(() =>
  referenceIndex(props.definition, draft.value),
);
const syncRows = computed(() => {
  const candidate = pending.value;
  if (!candidate) return [];
  const rows: {
    name: string;
    key: string;
    code: string;
    kind: string;
    before?: string;
    after?: string;
    targets: ReferenceTarget[];
  }[] = candidate.changes.map((c) => {
    const old = draft.value.fields.find((f) => f.fieldCode === c.fieldCode);
    const next = candidate.fields.find((f) => f.fieldCode === c.fieldCode);
    return {
      name: $t('designer.fieldTitle', [
        old?.fieldName ?? next?.fieldName ?? '',
      ]),
      key: `field:${c.fieldCode}`,
      code: c.fieldCode,
      kind: {
        新增: $t('designer.add'),
        移除: $t('designer.removeLabel'),
        类型变化: $t('designer.typeChanged'),
      }[c.kind],
      before: old?.dataType,
      after: next?.dataType,
      targets: old ? references.value(old.sysReportDatasetFieldId) : [],
    };
  });
  if (api.value) return rows;
  const available = new Map(
    candidate.description.parameters.map((p) => [p.paramCode, p]),
  );
  for (const p of draft.value.params) {
    const mapped = mapping(p);
    const after = available.get(mapped);
    available.delete(mapped);
    if (after?.dataType === p.dataType) {
      const add = (kind: string, before: string, next: string) => {
        rows.push({
          name: $t('designer.parameterTitle', [p.paramName]),
          key: `${kind}:${p.paramCode}`,
          code: `${p.paramCode} → ${mapped}`,
          kind,
          before,
          after: next,
          targets: [],
        });
      };
      if (p.required !== after.required)
        add(
          $t('designer.requiredRule'),
          p.required ? $t('designer.required') : $t('designer.optional'),
          after.required
            ? $t('designer.requiredBySource')
            : $t('designer.optionalAtSourceRequiredByReport'),
        );
      if (
        JSON.stringify(p.defaultValue ?? null) !==
        JSON.stringify(after.defaultValue ?? null)
      )
        add(
          $t('designer.defaultMismatch'),
          String(p.defaultValue ?? $t('designer.empty')),
          $t('designer.keepReportSettings', [
            String(after.defaultValue ?? $t('designer.empty')),
          ]),
        );
      if (!compatibleControl(after.dataType, p.controlType))
        add(
          $t('designer.inputControl'),
          p.controlType,
          parameterControls[after.dataType],
        );
      continue;
    }
    rows.push({
      name: $t('designer.parameterTitle', [p.paramName]),
      key: `param:${p.paramCode}`,
      code: `${p.paramCode} → ${mapped}`,
      kind: after ? $t('designer.typeChanged') : $t('designer.removeLabel'),
      before: p.dataType,
      after: after?.dataType,
      targets: references.value(`param:${p.paramCode}`),
    });
  }
  for (const p of available.values())
    rows.push({
      name: $t('designer.parameterTitle', [p.paramName]),
      key: `new:${p.paramCode}`,
      code: `${p.paramCode} → ${p.paramCode}`,
      kind: $t('designer.add'),
      before: undefined,
      after: p.dataType,
      targets: [],
    });
  return rows;
});
const blockedSync = computed(() =>
  syncRows.value.filter((row) => row.targets.length),
);
const canKeepMissing = computed(
  () =>
    json.value &&
    pending.value?.changes.some(
      (change) => change.kind === $t('designer.removeLabel'),
    ),
);
function locateReference(target: ReferenceTarget) {
  const go = () => {
    emit('close');
    emit('locate', target);
  };
  if (JSON.stringify(draft.value) === JSON.stringify(props.initial)) go();
  else
    Modal.confirm({
      title: $t('designer.leaveWithoutApplyingDatasetChanges'),
      content: $t('designer.locatingTheItemClosesSettingsAndDiscards'),
      okText: $t('designer.discardAndLocate'),
      cancelText: $t('designer.keepEditing'),
      onOk: go,
    });
}
const basicValues = {
  datasetName: draft.value.datasetName,
  datasetCode: draft.value.datasetCode,
  providerCode: draft.value.providerCode,
  url: String(draft.value.config.url ?? ''),
  authRef: String(draft.value.config.authRef ?? ''),
  method: String(draft.value.config.method ?? 'POST'),
  parameterMode: String(draft.value.config.parameterMode ?? 'JSON'),
  resultPath: String(draft.value.config.resultPath ?? ''),
  jsonText: String(draft.value.config.jsonText ?? ''),
};
const [BasicForm, basicFormApi] = useVbenForm<typeof basicValues>({
  showDefaultActions: false,
  submitOnEnter: false,
  wrapperClass: 'dataset-basic-fields',
  commonConfig: { componentProps: { class: 'w-full' } },
  handleValuesChange(values, changed) {
    if (changed.includes('datasetName'))
      draft.value.datasetName = values.datasetName;
    if (changed.includes('datasetCode'))
      draft.value.datasetCode = values.datasetCode;
    for (const key of [
      'url',
      'authRef',
      'parameterMode',
      'resultPath',
      'jsonText',
    ] as const)
      if (changed.includes(key)) draft.value.config[key] = values[key];
    if (changed.includes('method')) {
      setMethod(values.method);
      void basicFormApi.setFieldValue(
        'parameterMode',
        String(draft.value.config.parameterMode),
      );
    }
    if (
      changed.includes('providerCode') &&
      values.providerCode !== draft.value.providerCode
    )
      selectProvider(values.providerCode);
  },
  schema: [
    {
      fieldName: 'datasetName',
      label: $t('designer.datasetName'),
      component: 'Input',
      defaultValue: basicValues.datasetName,
      componentProps: { maxlength: 100 },
      rules: z
        .string()
        .max(100, $t('designer.limitDatasetNamesTo100Characters'))
        .refine((value) => !!value.trim(), $t('designer.enterADatasetName')),
    },
    {
      fieldName: 'datasetCode',
      label: $t('designer.datasetCode'),
      component: 'Input',
      defaultValue: basicValues.datasetCode,
      componentProps: { maxlength: 50 },
      rules: z
        .string()
        .regex(
          /^[A-Za-z_][A-Za-z0-9_]{0,49}$/,
          $t('designer.startWithALetterOrUnderscoreUse'),
        ),
      description: $t('designer.usedInExpressionsSuchAsDataSales'),
    },
    ...(json.value
      ? [
          {
            fieldName: 'jsonText',
            label: $t('designer.rawJson'),
            component: 'Input' as const,
            defaultValue: basicValues.jsonText,
            formItemClass: 'col-span-full',
            description: $t('designer.upTo1MibProvideAnObject'),
          },
        ]
      : []),
    ...(api.value
      ? [
          {
            fieldName: 'url',
            label: $t('designer.externalApiUrl'),
            component: 'Input' as const,
            defaultValue: basicValues.url,
            rules: z
              .string()
              .url($t('designer.enterAFullHttpOrHttpsUrl'))
              .refine(
                (value) => /^https?:\/\//.test(value),
                $t('designer.enterAFullHttpOrHttpsUrl'),
              ),
            formItemClass: 'col-span-full',
            description: $t('designer.useAFullHttpOrHttpsUrl'),
            componentProps: () => ({
              disabled: sourceLocked.value,
              maxlength: 2048,
              placeholder: 'https://example.com/report/orders',
            }),
          },
          {
            fieldName: 'authRef',
            label: $t('designer.credentialReference'),
            component: 'Select' as const,
            defaultValue: basicValues.authRef,
            componentProps: () => ({
              disabled: sourceLocked.value,
              allowClear: true,
              options: [
                { value: '', label: $t('designer.anonymousAccess') },
                ...authReferences.value.map((item) => ({
                  value: item.authRef,
                  label: item.description || item.authRef,
                })),
              ],
            }),
          },
          {
            fieldName: 'method',
            label: $t('designer.requestMethod'),
            component: 'Select' as const,
            defaultValue: basicValues.method,
            rules: 'selectRequired',
            componentProps: () => ({
              disabled: sourceLocked.value,
              options: [
                { value: 'GET', label: 'GET' },
                { value: 'POST', label: 'POST' },
              ],
            }),
          },
          {
            fieldName: 'parameterMode',
            label: $t('designer.parameterLocation'),
            component: 'Select' as const,
            defaultValue: basicValues.parameterMode,
            rules: 'selectRequired',
            componentProps: () => ({
              disabled:
                sourceLocked.value || draft.value.config.method === 'GET',
              options: [
                { value: 'QUERY', label: 'Query' },
                { value: 'JSON', label: 'JSON Body' },
              ],
            }),
          },
        ]
      : []),
    ...(!json.value && !api.value
      ? [
          {
            fieldName: 'providerCode',
            label: $t('designer.businessSource'),
            component: 'Select' as const,
            defaultValue: basicValues.providerCode,
            rules: 'required',
            formItemClass: 'col-span-full',
            componentProps: () => ({
              disabled: sourceLocked.value,
              showSearch: true,
              optionFilterProp: 'label',
              placeholder: $t('designer.chooseARegisteredSource'),
              options: props.providers.map((item) => ({
                value: item.code,
                label: item.label,
              })),
            }),
          },
        ]
      : []),
    {
      fieldName: 'resultPath',
      label: $t('designer.dataPath'),
      component: 'Input',
      defaultValue: basicValues.resultPath,
      formItemClass: 'col-span-full',
      componentProps: () => ({
        disabled: api.value && sourceLocked.value,
        placeholder: $t('designer.leaveBlankForRootOrEnterA'),
      }),
      ...(api.value
        ? {
            rules: z
              .string()
              .refine(
                (value) =>
                  !value ||
                  /^[A-Za-z_][A-Za-z0-9_]*(?:\.[A-Za-z_][A-Za-z0-9_]*|\[\d{1,5}\])*$/.test(
                    value,
                  ),
                $t('designer.invalidDataPath'),
              )
              .optional(),
          }
        : {}),
    },
  ],
});
const [DatasetModal, datasetModalApi] = useVbenModal({
  title: original ? $t('designer.editDataset') : $t('designer.addDataset'),
  confirmText: $t('designer.apply'),
  closeOnClickModal: false,
  onConfirm: apply,
  onBeforeClose() {
    close();
    return false;
  },
});
watch([applying, describing, testing], ([saving, loading, sampling]) =>
  datasetModalApi.setState({
    confirmLoading: saving,
    confirmDisabled: loading || sampling,
  }),
);
let alive = true;
let describeSequence = 0;
let testSequence = 0;
watch(
  () => [
    draft.value.providerCode,
    draft.value.config,
    api.value ? draft.value.params : null,
    api.value ? testParameters.value : null,
  ],
  () => {
    describeSequence++;
    describing.value = false;
    pending.value = undefined;
    reviewedJson.value = '';
    conflicts.value = [];
  },
  { deep: true, flush: 'sync' },
);
watch(
  [draft, testParameters],
  () => {
    testSequence++;
    testing.value = false;
    testResult.value = undefined;
  },
  { deep: true, flush: 'sync' },
);
onBeforeUnmount(() => {
  alive = false;
  describeSequence++;
  testSequence++;
});
onMounted(() => {
  datasetModalApi.open();
  if (api.value) void loadOptions();
  if (props.syncOnOpen && !api.value) void synchronize();
  else if (
    !original &&
    business.value &&
    draft.value.providerCode &&
    draft.value.fields.length === 0 &&
    draft.value.params.length === 0
  ) {
    needsSync.value = true;
    void synchronize(true);
  }
});
function setMethod(value: string) {
  draft.value.config.method = value;
  draft.value.config.parameterMode = value === 'GET' ? 'QUERY' : 'JSON';
}
const typeDictionary = useJoeDict('REPORT_DATA_TYPE');
const parameterTypes = computed(() =>
  typeDictionary.options.value.filter((option) =>
    [
      'BOOLEAN',
      'DATE',
      'DATETIME',
      'DECIMAL',
      'DECIMAL_ARRAY',
      'INTEGER',
      'STRING',
      'STRING_ARRAY',
    ].includes(String(option.value)),
  ),
);
const dataTypes = computed(() =>
  parameterTypes.value.filter(
    (option) => !String(option.value).endsWith('_ARRAY'),
  ),
);
const controlTypes: { value: ReportParam['controlType']; label: string }[] = [
  { value: 'Input', label: $t('designer.textInput') },
  { value: 'InputNumber', label: $t('designer.numberInput') },
  { value: 'DatePicker', label: $t('designer.datePicker') },
  { value: 'Switch', label: $t('designer.switchLabel') },
  { value: 'Select', label: $t('designer.singleSelect') },
  { value: 'MultiSelect', label: $t('designer.multiSelect') },
];
function fail(reason: unknown) {
  error.value = extractRequestErrorMessage(
    reason,
    $t('designer.datasetOperationFailed'),
  );
  const issue = reportIssue(reason);
  if (issue?.section === 'dataset') {
    issueRow.value = issue.objectId;
    tab.value = (() => {
      if (issue.field === 'params') {
        return 'parameters';
      }
      if (issue.field === 'fields') {
        return 'fields';
      }
      return 'basic';
    })();
  }
}
function mapping(param: ReportParam) {
  return parameterTarget(draft.value, param);
}
function setMapping(param: ReportParam, value: string) {
  const current = draft.value.config.parameterMappings;
  const next =
    current && typeof current === 'object' && !Array.isArray(current)
      ? { ...current }
      : {};
  draft.value.config.parameterMappings = { ...next, [param.paramCode]: value };
  const declared = declaredParameters.value.find((p) => p.paramCode === value);
  if (declared) {
    if (param.dataType !== declared.dataType)
      setParameterType(param, declared.dataType);
    if (declared.required) param.required = true;
  }
}
function renameParameter(param: ReportParam, code: string) {
  const target = mapping(param);
  if (Object.hasOwn(testParameters.value, param.paramCode)) {
    const value = testParameters.value[param.paramCode];
    Reflect.deleteProperty(testParameters.value, param.paramCode);
    testParameters.value[code] = value;
  }
  const map = draft.value.config.parameterMappings;
  if (map && typeof map === 'object')
    Reflect.deleteProperty(map, param.paramCode);
  param.paramCode = code;
  setMapping(param, target);
}
function acceptSync(keepMissing = false, showFields = true) {
  if (!pending.value) return;
  const candidate = pending.value;
  const blocked = blockedSync.value;
  if (blocked.length > 0 && !(keepMissing && canKeepMissing.value)) {
    error.value = blocked
      .map((c) => `${c.code} ${c.targets.map((t) => t.label).join('、')}`)
      .join('；');
    return;
  }
  const metadata = candidate.description;
  if (!api.value) {
    const params = metadata.parameters.map((source) => {
      const current = draft.value.params.find(
        (param) => mapping(param) === source.paramCode,
      );
      return current
        ? {
            ...clone(current),
            dataType: source.dataType,
            required: current.required || source.required,
            controlType: compatibleControl(source.dataType, current.controlType)
              ? current.controlType
              : parameterControls[source.dataType],
          }
        : { ...clone(source), sysReportDatasetParamId: newId() };
    });
    if (new Set(params.map((p) => p.paramCode)).size !== params.length) {
      pending.value = undefined;
      tab.value = 'parameters';
      error.value = $t('designer.aSourceParameterConflictsWithAReport');
      return;
    }
    const mappings = Object.fromEntries(
      params.map((param, index) => [
        param.paramCode,
        requiredValue(metadata.parameters[index]).paramCode,
      ]),
    );
    draft.value.params = params;
    const retained = new Set(params.map((p) => p.paramCode));
    testParameters.value = Object.fromEntries(
      Object.entries(testParameters.value).filter(([key]) => retained.has(key)),
    );
    if (!json.value) draft.value.config.parameterMappings = mappings;
  }
  if (keepMissing && json.value) {
    const existing = new Set(
      draft.value.fields.map((field) => field.fieldCode),
    );
    draft.value.fields.push(
      ...candidate.fields.filter((field) => !existing.has(field.fieldCode)),
    );
  } else {
    draft.value.fields = candidate.fields;
  }
  if (json.value) reviewedJson.value = jsonKey();
  if (business.value) {
    loadedSchema.value = metadata;
    needsSync.value = false;
  }
  error.value = '';
  conflicts.value = metadata.conflictingPaths;
  pending.value = undefined;
  if (showFields) tab.value = 'fields';
}
// 只有明确确认的这份原文、路径和字段声明可以继续按空值处理。
function inspectJson(description: DatasetDescription) {
  if (reviewedJson.value === jsonKey()) return true;
  const candidate = synchronizeFields(
    props.definition,
    draft.value,
    description,
    references.value,
  );
  if (candidate.changes.length > 0 && draft.value.fields.length > 0) {
    pending.value = { ...candidate, description };
    return false;
  }
  if (draft.value.fields.length === 0) draft.value.fields = candidate.fields;
  reviewedJson.value = jsonKey();
  conflicts.value = description.conflictingPaths;
  validate();
  return true;
}
async function synchronize(automatic = false) {
  if (busy.value && !automatic) return;
  const sequence = ++describeSequence;
  describing.value = true;
  error.value = '';
  try {
    if (!automatic && !(await validateConfiguration())) return;
    if (business.value) {
      const conflict = parameterProblems(draft.value)
        .problems.entries()
        .next().value;
      if (conflict) {
        issueRow.value = conflict[0];
        tab.value = 'parameters';
        throw new Error(conflict[1]);
      }
    }
    if (api.value && !(await validateTestValues())) return;
    if (!alive || sequence !== describeSequence) return;
    if (api.value) validate();
    const description = api.value
      ? await doDatasetApiParse(clone(draft.value), clone(testParameters.value))
      : await doDatasetDescribe(clone(draft.value));
    if (!alive || sequence !== describeSequence) return;
    pending.value = {
      ...synchronizeFields(
        props.definition,
        draft.value,
        description,
        references.value,
      ),
      description,
    };
    if (draft.value.fields.length === 0 && draft.value.params.length === 0)
      acceptSync(false, !automatic);
    else if (business.value && syncRows.value.length === 0) {
      loadedSchema.value = description;
      needsSync.value = false;
      pending.value = undefined;
      if (!automatic) tab.value = 'fields';
    }
  } catch (error_) {
    if (alive && sequence === describeSequence) fail(error_);
  } finally {
    if (alive && sequence === describeSequence) describing.value = false;
  }
}
function selectProvider(code: string) {
  draft.value.providerCode = code;
  needsSync.value = true;
  loadedSchema.value = undefined;
  if (code) void synchronize(true);
}
function removeField(index: number) {
  const field = draft.value.fields[index];
  if (!field) return;
  const previous = original?.fields.find(
    (f) => f.sysReportDatasetFieldId === field.sysReportDatasetFieldId,
  );
  const used =
    original && previous
      ? datasetReferences(props.definition, original, previous)
      : [];
  if (used.length > 0) {
    error.value = $t('designer.fieldReferences', [used.join('、')]);
    return;
  }
  draft.value.fields.splice(index, 1);
}
function addField() {
  draft.value.fields.push({
    sysReportDatasetFieldId: newId(),
    fieldCode: '',
    fieldName: '',
    dataType: 'STRING',
    format: {},
  });
}
function addParameter() {
  if (draft.value.params.length >= 100) {
    error.value = $t('designer.upTo100ParametersAllowed');
    return;
  }
  let index = 1;
  while (draft.value.params.some((p) => p.paramCode === `param${index}`))
    index++;
  draft.value.params.push({
    sysReportDatasetParamId: newId(),
    paramCode: `param${index}`,
    paramName: $t('designer.newParameter', [index]),
    dataType: 'STRING',
    required: false,
    queryVisible: true,
    controlType: 'Input',
    control: {},
  });
}
function removeParameter(index: number) {
  const param = draft.value.params[index];
  if (!param) return;
  const next = clone(draft.value);
  next.params.splice(index, 1);
  if (
    next.config.parameterMappings &&
    typeof next.config.parameterMappings === 'object'
  )
    Reflect.deleteProperty(next.config.parameterMappings, param.paramCode);
  try {
    validateDatasetChange(props.definition, next, original);
    draft.value = next;
    Reflect.deleteProperty(testParameters.value, param.paramCode);
  } catch (error) {
    fail(error);
  }
}
function setParameterType(param: ReportParam, value: ReportParam['dataType']) {
  param.dataType = value;
  param.defaultValue = null;
  param.controlType = parameterControls[value];
}
function validate() {
  if (!sourceReady.value || needsSync.value) {
    tab.value = 'basic';
    throw new Error(sourceStatus.value);
  }
  const first = issues.value.problems.entries().next().value;
  if (first) {
    issueRow.value = first[0];
    tab.value = 'parameters';
    throw new Error(first[1]);
  }
  if (issues.value.missing.length > 0) {
    tab.value = 'parameters';
    throw new Error(
      $t('designer.syncRequiredMappings', [
        issues.value.missing.map((p) => p.paramName).join('、'),
      ]),
    );
  }
  validateDatasetChange(props.definition, draft.value, original);
  const unresolved = conflicts.value.filter((path) =>
    draft.value.fields.some((f) => f.fieldCode === path),
  );
  if (unresolved.length > 0) {
    tab.value = 'fields';
    throw new Error(
      $t('designer.chooseConflictTypes', [unresolved.join('、')]),
    );
  }
}
async function validateConfiguration() {
  const { valid } = await basicFormApi.validate();
  if (!alive) return false;
  if (!valid) tab.value = 'basic';
  return valid;
}
async function validateTestValues() {
  try {
    validateParameters(draft.value.params, testValues.value);
  } catch (error_) {
    tab.value = 'test';
    await nextTick();
    await testForm.value?.validate();
    throw error_;
  }
  const result = await testForm.value?.validate();
  return result?.valid ?? true;
}
// 远端描述每次会分配新的内部 ID，只比较提供方声明。
function schemaChanged(before: DatasetDescription, after: DatasetDescription) {
  const signature = (d: DatasetDescription) =>
    JSON.stringify([
      d.fields.map((f) => [f.fieldCode, f.dataType]),
      d.parameters.map((p) => [
        p.paramCode,
        p.dataType,
        p.required,
        p.defaultValue,
      ]),
    ]);
  return signature(before) !== signature(after);
}
async function apply() {
  if (busy.value || pending.value) return;
  applying.value = true;
  error.value = '';
  try {
    if (!(await validateConfiguration())) return;
    validate();
    const value = clone(draft.value);
    const fingerprint = JSON.stringify(value);
    const description = await doDatasetDescribe(value, true);
    if (!alive || fingerprint !== JSON.stringify(draft.value)) return;
    if (json.value && !inspectJson(description)) return;
    if (
      business.value &&
      (!loadedSchema.value || schemaChanged(loadedSchema.value, description))
    ) {
      pending.value = {
        ...synchronizeFields(
          props.definition,
          draft.value,
          description,
          references.value,
        ),
        description,
      };
      if (syncRows.value.length > 0) return;
      pending.value = undefined;
    }
    emit('apply', clone(draft.value));
  } catch (error_) {
    if (alive) fail(error_);
  } finally {
    if (alive) applying.value = false;
  }
}
async function test() {
  if (testing.value || applying.value || describing.value || pending.value)
    return;
  let sequence = ++testSequence;
  error.value = '';
  testResult.value = undefined;
  try {
    if (!(await validateConfiguration()) || !alive || sequence !== testSequence)
      return;
    validate();
    if (!(await validateTestValues()) || !alive || sequence !== testSequence)
      return;
    testing.value = true;
    if (json.value && reviewedJson.value !== jsonKey()) {
      const description = await doDatasetDescribe(clone(draft.value));
      if (!alive || sequence !== testSequence) return;
      // 初始化字段会清空旧样本，当前操作继续使用初始化后的声明。
      try {
        if (!inspectJson(description)) return;
      } finally {
        sequence = testSequence;
      }
      testing.value = true;
    }
    const result = await doDatasetPreview(
      clone(draft.value),
      clone(testParameters.value),
    );
    if (alive && sequence === testSequence) testResult.value = result;
  } catch (error_) {
    if (alive && sequence === testSequence) fail(error_);
  } finally {
    if (alive && sequence === testSequence) testing.value = false;
  }
}
function close() {
  if (applying.value) return;
  if (JSON.stringify(draft.value) === JSON.stringify(props.initial))
    emit('close');
  else
    Modal.confirm({
      title: $t('designer.discardDatasetChanges'),
      content: $t('designer.closingDiscardsTheEditsInThisDialog'),
      okText: $t('designer.discardChanges'),
      cancelText: $t('designer.keepEditing'),
      onOk: () => emit('close'),
    });
}
</script>
<template>
  <DatasetModal class="report-dataset-modal w-[min(1100px,calc(100vw-2rem))]">
    <div class="dataset-editor" data-testid="dataset-editor">
      <p class="draft-note">
        <strong>{{ sourceName(draft.providerCode) }}</strong>
        {{ $t('designer.applyToPreviewInTheDesignerSave') }}
      </p>
      <Alert
        v-if="
          !typeDictionary.loading.value && !typeDictionary.options.value.length
        "
        type="error"
        :message="$t('designer.couldNotLoadTheDataTypeDictionary')"
        show-icon
      >
        <template #action>
          <Button
            size="small"
            :loading="typeDictionary.loading.value"
            @click="typeDictionary.refresh()"
          >
            {{ $t('designer.retry') }}
          </Button>
        </template>
      </Alert>
      <Alert
        v-if="error"
        type="error"
        :message="error"
        show-icon
        role="alert"
      />
      <Tabs v-model:active-key="tab">
        <TabPane key="basic" :tab="$t('designer.dataSource')">
          <BasicForm>
            <template #jsonText="{ componentField }">
              <JsonInput
                class="w-full"
                :result-path="String(draft.config.resultPath ?? '')"
                :model-value="String(componentField.modelValue ?? '')"
                @update:model-value="componentField.onChange"
              />
            </template>
          </BasicForm>
          <Alert
            v-if="servicesError"
            type="error"
            :message="servicesError"
            show-icon
          >
            <template #action>
              <Button size="small" @click="loadOptions">
                {{ $t('designer.retry') }}
              </Button>
            </template>
          </Alert>

          <Alert
            v-if="
              api && ('serviceId' in draft.config || 'path' in draft.config)
            "
            type="error"
            :message="
              $t('designer.reconfigureThisLegacyInternalApiSourceBefore')
            "
          />
          <p v-if="api" class="hint">
            {{ $t('designer.externalApisOnlyQueryDataThePlatform') }}
          </p>
          <Alert
            v-if="!json && !api && !providers.length"
            type="info"
            :message="
              $t('designer.noBusinessDataSourceAvailableCheckPermissions')
            "
          />
          <p v-if="business && !servicesError" role="status" class="hint">
            {{ sourceStatus }}
          </p>
          <small v-if="sourceLocked">
            {{ $t('designer.removeDatasetReferences') }}
          </small>
          <Button
            :disabled="
              !draft.providerCode ||
              (business && !sourceReady) ||
              (api && !hasAccessByCodes(['Admin:Designer:SysReport:Preview']))
            "
            :loading="describing"
            @click="synchronize()"
          >
            {{
              json
                ? $t('designer.parseJsonFields')
                : api
                  ? $t('designer.parseApi')
                  : $t('designer.syncFieldsAndParameters')
            }}
          </Button>
        </TabPane>
        <TabPane
          key="fields"
          :tab="$t('designer.outputFields', [draft.fields.length])"
        >
          <div class="tab-actions">
            <span>{{
              $t('designer.manageSourceFieldsAndInputParametersSeparately')
            }}</span>
            <Button
              :loading="describing"
              :disabled="
                !draft.providerCode ||
                (api && !hasAccessByCodes(['Admin:Designer:SysReport:Preview']))
              "
              @click="synchronize()"
            >
              {{
                json
                  ? $t('designer.parseAgain')
                  : api
                    ? $t('designer.parseApi')
                    : $t('designer.syncFields')
              }}
            </Button>
            <Button v-if="editableFields" @click="addField">
              {{ $t('designer.addFieldLabel') }}
            </Button>
          </div>
          <Alert
            v-if="conflicts.length"
            type="warning"
            :message="$t('designer.typeConflictHint', [conflicts.join('、')])"
          />
          <div class="table-scroll">
            <table class="config-table">
              <thead>
                <tr>
                  <th>{{ $t('designer.fieldCode') }}</th>
                  <th>{{ $t('designer.chineseFieldName') }}</th>
                  <th>{{ $t('designer.type') }}</th>
                  <th>{{ $t('designer.defaultFormat') }}</th>
                  <th>{{ $t('designer.actions') }}</th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="(field, index) in draft.fields"
                  :key="field.sysReportDatasetFieldId"
                  :data-object-id="field.sysReportDatasetFieldId"
                  :ref="showIssueRow"
                  :class="{
                    invalid: issueRow === field.sysReportDatasetFieldId,
                  }"
                  @input="issueRow = undefined"
                >
                  <td>
                    <Input
                      v-if="editableFields"
                      v-model:value="field.fieldCode"
                      :aria-label="$t('designer.fieldCodeAt', [index + 1])"
                    /><span v-else>{{ field.fieldCode }}</span>
                  </td>
                  <td>
                    <Input
                      v-model:value="field.fieldName"
                      :aria-label="$t('designer.fieldNameAt', [index + 1])"
                    />
                  </td>
                  <td>
                    <Select
                      v-if="editableFields"
                      v-model:value="field.dataType"
                      :options="dataTypes"
                      :aria-label="$t('designer.fieldTypeAt', [index + 1])"
                      @change="
                        conflicts = conflicts.filter(
                          (p) => p !== field.fieldCode,
                        )
                      "
                    />
                    <span v-else>
                      {{
                        dataTypes.find((t) => t.value === field.dataType)
                          ?.label ?? field.dataType
                      }}
                    </span>
                    <Button
                      v-if="conflicts.includes(field.fieldCode)"
                      type="link"
                      size="small"
                      @click="
                        conflicts = conflicts.filter(
                          (p) => p !== field.fieldCode,
                        )
                      "
                    >
                      {{ $t('designer.useThisType') }}
                    </Button>
                  </td>
                  <td>
                    <Input
                      :value="String(field.format.pattern ?? '')"
                      :aria-label="$t('designer.fieldFormatAt', [index + 1])"
                      :placeholder="$t('designer.decimalExample')"
                      @update:value="field.format.pattern = $event"
                    />
                  </td>
                  <td>
                    <Button danger type="link" @click="removeField(index)">
                      {{ $t('designer.removeLabel') }}
                    </Button>
                  </td>
                </tr>
              </tbody>
            </table>
            <Empty
              v-if="!draft.fields.length"
              :description="$t('designer.noFieldsSyncTheSourceOrDeclare')"
            />
          </div>
        </TabPane>
        <TabPane
          key="parameters"
          :tab="$t('designer.filterCount', [draft.params.length])"
        >
          <div v-if="api" class="tab-actions">
            <span>{{
              $t('designer.mapParameterNamesToFlatApiParameters')
            }}</span>
            <Button @click="addParameter">
              {{ $t('designer.addParameter') }}
            </Button>
          </div>
          <Alert
            v-if="json"
            type="info"
            :message="$t('designer.staticJsonHasNoQueryParameters')"
          />
          <Empty
            v-else-if="!draft.params.length"
            :description="
              business &&
              (!sourceReady ||
                needsSync ||
                describing ||
                declaredParameters.length)
                ? sourceStatus
                : $t('designer.thisSourceDeclaresNoParameters')
            "
          />
          <div v-else class="table-scroll">
            <table class="config-table parameter-table">
              <thead>
                <tr>
                  <th>{{ $t('designer.reportParameterCode') }}</th>
                  <th>
                    {{
                      api
                        ? $t('designer.apiParameter')
                        : $t('designer.providerParameter')
                    }}
                  </th>
                  <th>{{ $t('designer.nameType') }}</th>
                  <th>{{ $t('designer.default') }}</th>
                  <th>{{ $t('designer.requiredShowFilter') }}</th>
                  <th>{{ $t('designer.inputOptions') }}</th>
                  <th v-if="api">{{ $t('designer.actions') }}</th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="(param, index) in draft.params"
                  :key="param.sysReportDatasetParamId"
                  :data-object-id="param.sysReportDatasetParamId"
                  :ref="showIssueRow"
                  :class="{
                    invalid:
                      issueRow === param.sysReportDatasetParamId ||
                      issues.problems.has(param.sysReportDatasetParamId),
                  }"
                  @input="issueRow = undefined"
                >
                  <td>
                    <Input
                      :value="param.paramCode"
                      :aria-label="$t('designer.parameterCodeAt', [index + 1])"
                      @update:value="renameParameter(param, $event)"
                    />
                  </td>
                  <td>
                    <Input
                      v-if="api"
                      :value="mapping(param)"
                      :aria-label="
                        $t('designer.parameterMappingAt', [index + 1])
                      "
                      @update:value="setMapping(param, $event)"
                    />
                    <Select
                      v-else
                      :value="mapping(param)"
                      :options="mappedOptions(param)"
                      :aria-label="
                        $t('designer.parameterMappingAt', [index + 1])
                      "
                      @change="setMapping(param, $event)"
                    />
                    <small
                      v-if="issues.problems.has(param.sysReportDatasetParamId)"
                      class="mapping-error"
                      role="alert"
                      >{{ issues.problems.get(param.sysReportDatasetParamId) }}
                    </small>
                  </td>
                  <td>
                    <Input
                      v-model:value="param.paramName"
                      :aria-label="$t('designer.parameterNameAt', [index + 1])"
                    /><Select
                      v-if="api"
                      :value="param.dataType"
                      :options="parameterTypes"
                      :aria-label="$t('designer.parameterTypeAt', [index + 1])"
                      @change="setParameterType(param, $event)"
                    />
                    <small v-else>
                      {{
                        parameterTypes.find((t) => t.value === param.dataType)
                          ?.label ?? param.dataType
                      }}
                    </small>
                  </td>
                  <td>
                    <ParameterInput
                      :parameter="param"
                      :value="param.defaultValue"
                      @change="param.defaultValue = $event"
                    /><Button
                      type="link"
                      size="small"
                      @click="param.defaultValue = null"
                    >
                      {{ $t('designer.clearDefault') }}
                    </Button>
                  </td>
                  <td>
                    <label class="switch-label">
                      {{
                        mandatory(param)
                          ? $t('designer.requiredBySource')
                          : $t('designer.required')
                      }}<Switch
                        v-model:checked="param.required"
                        :disabled="mandatory(param)"
                        :title="
                          mandatory(param)
                            ? $t(
                                'designer.theBusinessSourceRequiresThisParameter',
                              )
                            : undefined
                        "
                      />
                    </label>
                    <label class="switch-label">
                      {{ $t('designer.showFilter')
                      }}<Switch v-model:checked="param.queryVisible" />
                    </label>
                  </td>
                  <td>
                    <Select
                      v-model:value="param.controlType"
                      :options="
                        controlTypes.filter((c) =>
                          compatibleControl(param.dataType, c.value),
                        )
                      "
                      :aria-label="
                        $t('designer.parameterControlAt', [index + 1])
                      "
                    /><Input.TextArea
                      v-if="
                        ['Select', 'MultiSelect'].includes(param.controlType)
                      "
                      :value="
                        Array.isArray(param.control.options)
                          ? param.control.options.join('\n')
                          : ''
                      "
                      :placeholder="$t('designer.oneOptionPerLine')"
                      :aria-label="
                        $t('designer.parameterOptionsAt', [index + 1])
                      "
                      @update:value="
                        param.control.options = String($event ?? '')
                          .split('\n')
                          .filter((v: string) => v.trim())
                      "
                    />
                  </td>
                  <td v-if="api">
                    <Button danger type="link" @click="removeParameter(index)">
                      {{ $t('designer.removeLabel') }}
                    </Button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </TabPane>
        <TabPane key="test" :tab="$t('designer.testData')">
          <p class="hint">
            {{ $t('designer.queryTestNote') }}
          </p>
          <ParameterForm
            ref="testForm"
            :definitions="
              draft.params.map((param) => ({ ...param, queryVisible: true }))
            "
            :values="testValues"
            @change="(code, value) => (testParameters[code] = value)"
          >
            <template #actions="{ parameter }">
              <div class="parameter-actions">
                <Button
                  size="small"
                  type="link"
                  @click="testParameters[parameter.paramCode] = null"
                >
                  {{ $t('designer.clearTestValue') }}
                </Button>
                <Button
                  size="small"
                  type="link"
                  @click="delete testParameters[parameter.paramCode]"
                >
                  {{ $t('designer.useDefault') }}
                </Button>
              </div>
            </template>
          </ParameterForm>
          <Button
            type="primary"
            :loading="testing"
            :disabled="
              describing ||
              applying ||
              (business && (!sourceReady || needsSync)) ||
              !hasAccessByCodes(['Admin:Designer:SysReport:Preview'])
            "
            @click="test"
          >
            {{ $t('designer.testQuery') }}
          </Button>
          <Button
            v-if="api"
            :loading="describing"
            :disabled="!hasAccessByCodes(['Admin:Designer:SysReport:Preview'])"
            @click="synchronize()"
          >
            {{ $t('designer.parseApi') }}
          </Button>
          <small v-if="!hasAccessByCodes(['Admin:Designer:SysReport:Preview'])">
            {{ $t('designer.reportPreviewPermissionIsRequiredToTest') }}
          </small>
          <Spin :spinning="testing">
            <template v-if="testResult">
              <p role="status">
                {{ $t('designer.time') }} {{ testResult.elapsedMs }}
                {{ $t('designer.showingRows') }} {{ testResult.rows.length }}
                {{ $t('designer.rows')
                }}{{ testResult.hasMore ? $t('designer.moreAvailable') : '' }}
              </p>
              <Empty
                v-if="!testResult.rows.length"
                :description="$t('designer.queryReturnedNoRows')"
              />
              <Empty
                v-else-if="!testResult.fields.length"
                :description="
                  $t('designer.recordsHaveNoDisplayableFieldsCheckThe')
                "
              />
              <div v-else class="table-scroll">
                <table class="sample-table">
                  <thead>
                    <tr>
                      <th
                        v-for="field in testResult.fields"
                        :key="field.fieldCode"
                      >
                        {{ field.fieldName
                        }}<small>{{ field.fieldCode }}</small>
                      </th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr v-for="(row, index) in testResult.rows" :key="index">
                      <td
                        v-for="field in testResult.fields"
                        :key="field.fieldCode"
                      >
                        {{
                          row[field.fieldCode] === null
                            ? $t('designer.null')
                            : String(row[field.fieldCode] ?? '')
                        }}
                      </td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </template>
            <Empty
              v-else-if="!testing"
              :description="$t('designer.enterTestConditionsAndRunAQuery')"
            />
          </Spin>
        </TabPane>
      </Tabs>
    </div>
    <Modal
      :open="!!pending"
      :title="$t('designer.reviewSyncChanges')"
      :width="680"
      :ok-text="$t('designer.acceptChanges')"
      :cancel-text="$t('designer.cancelSync')"
      :ok-button-props="{ disabled: blockedSync.length > 0 }"
      @ok="acceptSync()"
      @cancel="pending = undefined"
    >
      <p v-if="!syncRows.length">
        {{ $t('designer.fieldAndParameterDefinitionsAreUnchanged') }}
      </p>
      <p v-else>
        {{ $t('designer.fieldChanges') }} {{ pending?.changes.length }}
        {{ $t('designer.parameterChanges') }}
        {{ syncRows.length - (pending?.changes.length ?? 0) }}
        {{ $t('designer.referenceConflicts') }} {{ blockedSync.length }}
        {{ $t('designer.items') }}
      </p>
      <ul class="sync-changes">
        <li v-for="item in syncRows" :key="item.key">
          <strong>{{ item.kind }} · {{ item.name }}（{{ item.code }}）</strong>
          {{ item.before ?? '—' }} → {{ item.after ?? '—' }}
          <span v-if="item.targets.length">
            {{ $t('designer.stillInUseRemoveReferencesFirst') }}
            <Button
              v-for="target in item.targets"
              :key="target.label"
              size="small"
              type="link"
              @click="locateReference(target)"
              >{{ target.label }} {{ $t('designer.locate') }}
            </Button>
          </span>
        </li>
      </ul>
      <div v-if="canKeepMissing" class="missing-fields">
        <p>
          {{ $t('designer.someFieldsAreMissingInTheseRecords') }}
        </p>
        <Button @click="acceptSync(true)">
          {{ $t('designer.keepMissingFields') }}
        </Button>
      </div>
      <p>{{ $t('designer.matchingFieldsKeepTheirSettingsClickApply') }}</p>
    </Modal>
  </DatasetModal>
</template>
<style scoped>
.missing-fields {
  padding: 8px 12px;
  background: var(--ant-color-warning-bg);
  border-inline-start: 3px solid var(--ant-color-warning);
}
.dataset-editor small.mapping-error {
  color: var(--ant-color-error);
}
.dataset-editor tr.invalid {
  outline: 1px solid hsl(var(--destructive));
  outline-offset: -1px;
}
.dataset-editor small,
.hint {
  display: block;
  font-size: 12px;
  color: var(--ant-color-text-secondary, #64748b);
  line-height: 1.7;
}
.dataset-editor {
  min-width: 0;
}
.draft-note {
  color: var(--ant-color-text-secondary, #64748b);
  font-size: 12px;
  margin: 0 0 12px;
}
.dataset-editor :deep(.ant-tabs-nav) {
  position: sticky;
  top: 0;
  z-index: 1;
  background: var(--ant-color-bg-container, #fff);
}
.dataset-editor :deep(.ant-tabs-tabpane) {
  min-height: 280px;
}
.dataset-editor :deep(.dataset-basic-fields) {
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 360px), 1fr));
  gap: 8px 16px;
}
.parameter-actions {
  display: flex;
  flex-wrap: wrap;
}
.tab-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin: 8px 0 16px;
}
.tab-actions span {
  margin-right: auto;
  color: var(--ant-color-text-secondary, #64748b);
}
.table-scroll {
  max-width: 100%;
  overflow: auto;
  margin-top: 12px;
}
.config-table,
.sample-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
}
.config-table {
  min-width: 850px;
}
.config-table th,
.config-table td,
.sample-table th,
.sample-table td {
  text-align: left;
  padding: 10px 8px;
  border-bottom: 1px solid var(--ant-color-border-secondary, #e5e7eb);
  vertical-align: top;
}
.config-table th,
.sample-table th {
  background: var(--ant-color-fill-quaternary, #f8fafc);
  white-space: nowrap;
}
.config-table td {
  min-width: 130px;
}
.config-table td:last-child {
  min-width: 70px;
}
.config-table :deep(.ant-select) {
  width: 100%;
  min-width: 100px;
}
.parameter-table {
  min-width: 1000px;
}
.parameter-table td {
  min-width: 155px;
}
.sample-table td {
  max-width: 360px;
  overflow-wrap: anywhere;
  min-width: 120px;
}
.dataset-editor .switch-label {
  display: flex;
  flex-direction: row;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin: 0 0 10px;
}
.sync-changes {
  max-height: 45vh;
  overflow: auto;
  padding-left: 20px;
}
.sync-changes li {
  margin: 10px 0;
}
.sync-changes span {
  display: block;
  color: #b45309;
}
</style>
<style>
.report-dataset-modal {
  max-width: calc(100vw - 32px);
}
</style>
