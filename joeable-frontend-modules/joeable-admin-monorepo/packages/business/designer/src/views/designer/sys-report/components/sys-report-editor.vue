<script setup lang="ts">
import type {
  DataProvider,
  Merge,
  ReportDefinition,
  ReportLayer,
  ReportSheet,
} from '../../../../api/designer/sys-report/model';
import type { BatchRequest } from '../engine/batch';
import type { GwSheetAction, GwSheetState } from '../engine/gwsheet';
import type { ReportIssue } from '../engine/issues';
import type { InsertKind, ObjectItem } from '../engine/object-commands';
import type { PrintFinding, PrintFix } from '../engine/print-diagnostics';
import type { MenuEntry } from './sys-report-context-menu.vue';

import {
  computed,
  markRaw,
  nextTick,
  onActivated,
  onBeforeUnmount,
  onDeactivated,
  onMounted,
  ref,
  shallowRef,
  watch,
} from 'vue';
import { onBeforeRouteLeave } from 'vue-router';

import { useVbenModal } from '@vben/common-ui';
import { IconifyIcon } from '@vben/icons';
import {
  preferences,
  updatePreferences,
  usePreferences,
} from '@vben/preferences';

import { useVbenForm, z } from '@joeable/core/adapter/form';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { Alert, Button, Dropdown, Input, message, Modal } from 'antdv-next';

import {
  doGetById,
  doProviders,
  doSave,
} from '../../../../api/designer/sys-report';
import { extractRequestErrorMessage } from '../../../../api/designer/sys-report/sys-report-error';
import { useDetailEditing } from '../composables/use-detail-editing';
import { useFieldBinding } from '../composables/use-field-binding';
import { useObjectCreation } from '../composables/use-object-creation';
import { useObjectSelection } from '../composables/use-object-selection';
import { useWorkspace } from '../composables/use-report-workspace';
import { loadFontCatalog, loadFonts, loadImages } from '../engine/assets';
import { fieldWidth, generateFields } from '../engine/batch';
import { nextSheetName } from '../engine/commands';
import { inspectDetail } from '../engine/detail';
import {
  address,
  cellText,
  locateRange,
  PX_PER_MM,
  rangeAddress,
  singleCellRange,
} from '../engine/grid';
import { GwSheet } from '../engine/gwsheet';
import { editorDocument } from '../engine/history';
import { bindingResolved, issueLabel, reportIssue } from '../engine/issues';
import {
  clone,
  defaultStyle,
  newId,
  newSheet,
  ReportHistory,
} from '../engine/model';
import { millimeters, regionLabels } from '../engine/object-commands';
import { validatePrintSettings } from '../engine/paper';
import {
  diagnosePrint,
  percent,
  proposePrintFix,
} from '../engine/print-diagnostics';
import { requiredValue } from '../engine/required-value';
import DetailOverlay from './detail-overlay.vue';
import LayerPlaceholder from './layer-placeholder.vue';
import ObjectToolbar from './object-toolbar.vue';
import ObjectTree from './object-tree.vue';
import PrintDiagnostics from './print-diagnostics.vue';
import BatchFields from './sys-report-batch-fields.vue';
import ContextMenu from './sys-report-context-menu.vue';
import DataPanel from './sys-report-data-panel.vue';
import Expression from './sys-report-expression.vue';
import FormatEditor from './sys-report-format-editor.vue';
import Preview from './sys-report-preview.vue';
import Properties from './sys-report-properties.vue';
import SaveConflict from './sys-report-save-conflict.vue';
import SheetTabs from './sys-report-sheet-tabs.vue';
import Toolbar from './sys-report-toolbar.vue';
const props = defineProps<{ initial: ReportDefinition; userId?: string }>();
const emit = defineEmits<{
  close: [];
  saved: [definition: ReportDefinition];
}>();
const { hasPermission: hasAccessByCodes } = useSysRights();
const definition = ref(editorDocument(clone(props.initial)));
const history = new ReportHistory(definition.value, true);
const undoVersion = ref(0);
const saveFailed = ref(false);
const saveDialog = shallowRef<{
  latest: ReportDefinition;
  copyOnly: boolean;
}>();
const dirty = computed(() => {
  void undoVersion.value;
  return history.dirty;
});
const draftPreview = computed(
  () =>
    dirty.value || !definition.value.sysReportId || definition.value.disabled,
);
const saveState = computed(() => {
  if (saving.value) {
    return $t('designer.saving');
  }
  if (saveFailed.value) {
    return $t('designer.saveFailed');
  }
  if (dirty.value) {
    return $t('designer.unsaved');
  }
  if (definition.value.sysReportId) {
    return $t('designer.saved');
  }
  return $t('designer.newUnsaved');
});
const initialSheet = props.initial.sheets[0];
if (!initialSheet) throw new Error($t('designer.aReportNeedsAtLeastOneSheet'));
const selectedSheet = ref(initialSheet.sysReportSheetId);
const sheet = computed(() => {
  const current =
    definition.value.sheets.find(
      (s) => s.sysReportSheetId === selectedSheet.value,
    ) ?? definition.value.sheets[0];
  if (!current) throw new Error($t('designer.aReportNeedsAtLeastOneSheet'));
  return current;
});
const selection = ref<Merge>({
  startRow: 0,
  endRow: 0,
  startColumn: 0,
  endColumn: 0,
});
const leftTab = ref<'data' | 'objects'>('data');
const datasetChoice = ref<string>();
const currentDataset = computed(() => {
  const all = definition.value.datasets;
  return (
    all.find((ds) => ds.sysReportDatasetId === datasetChoice.value)
      ?.sysReportDatasetId ??
    (all.length === 1 ? all[0]?.sysReportDatasetId : undefined)
  );
});
function commitObject() {
  commit(false);
  grid?.setGuides(guides.value);
}
const {
  items: objects,
  current: currentObject,
  selectedLayer,
  layer: activeLayer,
  order: layerOrder,
  page: pageSection,
  target: objectTarget,
  select: selectObject,
  menu: objectMenu,
  menuItems: objectMenuItems,
  showMenu,
  remove: removeObject,
  arrange,
} = useObjectSelection(definition, sheet, commitObject);
const {
  draft: creation,
  title: creationTitle,
  deciding,
  submitting,
  begin,
  cancel: cancelCreation,
  submit: confirmCreation,
  guard,
  decide,
} = useObjectCreation({
  definition,
  sheet,
  selection,
  dataset: currentDataset,
  validate: async () => !!(await properties.value?.flush()),
  apply: (target) => {
    markRaw(sheet.value.cells);
    selectObject(target);
    commitObject();
    if (target.kind === 'links') grid?.update(sheet.value);
    if (target.kind === 'layers') {
      void nextTick(() => {
        if (selectedLayer.value === target.id && !preview.value)
          canvas.value
            ?.querySelector<HTMLElement>('.layer.selected')
            ?.focus({ preventScroll: true });
      });
    }
  },
});
const inspectorTitle = computed(() => {
  if (creation.value)
    return $t('designer.newObjectTitle', [creationTitle.value]);
  if (pageSection.value)
    return pageSection.value === 'diagnostics'
      ? $t('designer.printDiagnostics')
      : $t('designer.pageSettings');
  if (currentObject.value)
    return currentObject.value.kind === 'links'
      ? $t('designer.objectSettingsTitle', [currentObject.value.title])
      : $t('designer.objectPropertiesTitle', [currentObject.value.title]);
  return `${
    singleSelection.value
      ? $t('designer.cellProperties')
      : $t('designer.regionProperties')
  } · ${rangeAddress(selection.value)}`;
});
const linkSource = computed(() =>
  currentObject.value?.kind === 'links'
    ? definition.value.links.find(
        (l) => l.sysReportLinkId === currentObject.value?.id,
      )?.sourceKey
    : undefined,
);
const layerNames = computed(
  () =>
    new Map(
      objects.value
        .filter((o) => o.kind === 'layers')
        .map((o) => [o.id, o.label]),
    ),
);
function selectDataset(id: string) {
  datasetChoice.value = id;
}
function focusObject(item: ObjectItem, locate = false) {
  closeDetail();
  if (item.range && (locate || item.kind === 'links')) grid?.reveal(item.range);
  selectObject(item);
  if (locate || !compact.value || !dataOpen.value) inspectorOpen.value = true;
  if (locate) void nextTick(() => properties.value?.focusObject());
}
function pickObject(item: ObjectItem, locate = false) {
  void afterEditing(() => focusObject(item, locate));
}
function editLink(id: string) {
  const item = objects.value.find((o) => o.id === id);
  if (item) pickObject(item, true);
}
function objectAction(key: string) {
  const item = objectMenu.value?.item;
  objectMenu.value = undefined;
  if (!item) return;
  if (key === 'edit') pickObject(item, true);
  else if (key.startsWith('interaction:'))
    editLink(key.slice('interaction:'.length));
  else if (key === 'delete') removeObject(item);
  else if (key === 'REPORT_DRILL' || key === 'URL') requestPanel(key);
  else if (key === 'up' || key === 'down' || key === 'front' || key === 'back')
    arrange(item.id, key);
}
function objectContext(event: MouseEvent, id: string) {
  if (creation.value) {
    const entry = objects.value.find((o) => o.id === id);
    if (entry) pickObject(entry, true);
    return;
  }
  const item = objects.value.find((o) => o.id === id);
  if (!item) return;
  selectObject(item);
  showMenu(event, item);
}
function revealLayer(id: string, focus = false) {
  const item = objects.value.find((o) => o.id === id);
  if (!item) return;
  closeDetail();
  selectObject(item);
  inspectorOpen.value = true;
  if (focus) void nextTick(() => properties.value?.focusObject());
}
function switchLeft(next: 'data' | 'objects') {
  if (creation.value) {
    void afterEditing(() => switchLeft(next));
    return;
  }
  if (dataOpen.value && next === leftTab.value) dataOpen.value = false;
  else {
    leftTab.value = next;
    dataOpen.value = true;
  }
}
function requestPanel(key: string) {
  if (creation.value && key === lastInsert.value) {
    inspectorOpen.value = true;
    return;
  }
  void afterEditing(() => {
    void openPanel(key);
  });
}
const lastInsert = ref('');
const insertKinds: InsertKind[] = [
  'TEXT',
  'IMAGE',
  'bar',
  'line',
  'pie',
  'QR_CODE',
  'CODE_128',
  'EAN_13',
  'DETAIL',
  'GROUP',
  'CROSSTAB',
  'DATASET_RELATION',
  'REPORT_DRILL',
  'URL',
];
function createAt(kind: InsertKind) {
  if (kind === 'IMAGE' && !definition.value.sysReportId) {
    message.warning($t('designer.saveTheTemplateBeforeUploadingImages'));
    return;
  }
  closeDetail();
  pageSection.value = undefined;
  inspectorOpen.value = true;
  lastInsert.value = kind;
  const source = objectTarget.value;
  begin(
    kind,
    source?.kind === 'layers' || source?.kind === 'regions'
      ? source.id
      : undefined,
  );
}
const draftLayer = computed(() =>
  creation.value?.kind === 'layers' ? creation.value.value : undefined,
);
const draftRegion = computed(() =>
  creation.value?.kind === 'regions' ? creation.value.value : undefined,
);
const ghost = computed(() => draftLayer.value ?? draftRegion.value);
const moving = shallowRef<ReportLayer>();
const activeGeometry = computed(() => moving.value ?? activeLayer.value);
const layerBox = computed(() =>
  selectedLayer.value ? overlays.value[selectedLayer.value] : undefined,
);
function creationHit(event: MouseEvent) {
  if (!creation.value || !grid) return;
  event.preventDefault();
  event.stopPropagation();
  const layer = (event.target as Element).closest<HTMLElement>('[data-layer]');
  const r = host.value
    ?.querySelector('.x-spreadsheet-overlayer')
    ?.getBoundingClientRect();
  if (!r) return;
  const { ri, ci } = grid.hit(
    ((event.clientX - r.left) * 100) / zoom.value,
    ((event.clientY - r.top) * 100) / zoom.value,
  );
  void afterEditing(() => {
    if (layer?.dataset.layer) revealLayer(layer.dataset.layer);
    else if (
      ri >= 0 &&
      ci >= 0 &&
      ri < sheet.value.rowCount &&
      ci < sheet.value.columnCount
    ) {
      grid?.reveal(locateRange(sheet.value, address(ri, ci)));
    }
  });
}
watch(
  () => [
    draftLayer.value?.anchorColumn,
    draftLayer.value?.anchorRow,
    draftLayer.value?.offsetX,
    draftLayer.value?.offsetY,
    draftLayer.value?.width,
    draftLayer.value?.height,
    draftRegion.value && rangeAddress(draftRegion.value),
  ],
  scheduleOverlay,
);
watch(creation, (value) => {
  if (!preview.value && !suspended) grid?.pause(!!value);
  scheduleOverlay();
});

const diagnostics = computed(() => diagnosePrint(sheet.value));
function applySheet(next: ReportSheet) {
  if (
    next.sysReportSheetId !== selectedSheet.value ||
    saving.value ||
    preview.value
  )
    throw new Error($t('designer.theActiveSheetChangedTryAgain'));
  const index = definition.value.sheets.indexOf(sheet.value);
  markRaw(next.cells);
  definition.value.sheets[index] = next;
  commit();
}
function showDiagnostics() {
  void afterEditing(() => {
    closeDetail();
    void openPanel('print:diagnostics');
  });
}
function locatePrint(item: PrintFinding) {
  closeDetail();
  grid?.reveal(item.range);
  const id = item.layerId ?? item.regionId;
  if (id) selectObject({ kind: item.layerId ? 'layers' : 'regions', id });
}
async function previewLocation(
  id: string,
  finding?: PrintFinding,
  uncertain = false,
) {
  await closePreview();
  if (id !== selectedSheet.value) switchSheet(id);
  await openPanel('print:diagnostics');
  const item =
    finding ?? (uncertain ? undefined : diagnostics.value.findings[0]);
  if (item) locatePrint(item);
}
function confirmFix(fix: PrintFix) {
  void afterEditing(() => {
    const s = sheet.value;
    const revision = undoVersion.value;
    const { change, after } = proposePrintFix(definition.value, s, fix);
    Modal.confirm({
      title: $t('designer.confirmPrintLayoutChanges'),
      content: `${
        change
      } ${$t('designer.estimatedScale')} ${percent(diagnostics.value.scale)} → ${percent(after.scale)}。${
        after.split
          ? $t('designer.theReportWillStillSpanPagesHorizontally')
          : ''
      }`,
      okText: $t('designer.applyChanges'),
      cancelText: $t('designer.keepSettings'),
      onOk: () =>
        afterEditing(() => {
          if (
            s.sysReportSheetId !== selectedSheet.value ||
            revision !== undoVersion.value
          )
            throw new Error($t('designer.theLayoutChangedReviewItAgain'));
          applySheet(proposePrintFix(definition.value, sheet.value, fix).next);
        }),
    });
  });
}
const providers = ref<DataProvider[]>([]);
const providersLoading = ref(false);
const providersError = ref('');
async function reloadProviders() {
  providersLoading.value = true;
  providersError.value = '';
  try {
    const values = await doProviders();
    if (!disposed) providers.value = values;
  } catch (error_) {
    if (!disposed)
      providersError.value = extractRequestErrorMessage(
        error_,
        $t('designer.couldNotLoadBusinessDataSources'),
      );
  } finally {
    if (!disposed) providersLoading.value = false;
  }
}
const fonts = ref<
  import('../../../../api/designer/sys-report/model').ReportFontInfo[]
>([]);
const loading = ref(true);
const saving = ref(false);
const error = ref('');
const lastIssue = ref<ReportIssue>();
const issueText = computed(() =>
  [
    lastIssue.value && issueLabel(definition.value, lastIssue.value),
    error.value,
  ]
    .filter(Boolean)
    .join('　'),
);
function dismissIssue() {
  error.value = '';
  lastIssue.value = undefined;
}
const preview = ref(false);
const openingPreview = ref(false);
const host = ref<HTMLElement>();
let grid: GwSheet | undefined;
const properties = ref<InstanceType<typeof Properties>>();
const editorRoot = ref<HTMLElement>();
const dataPanel = ref<InstanceType<typeof DataPanel>>();
const {
  compact,
  left,
  right,
  zoom,
  changeZoom,
  resetLayout,
  startResize,
  setWidth,
  dataOpen,
  inspectorOpen,
} = useWorkspace(editorRoot, props.userId);
const showHidden = ref(true);
const guides = ref(true);

const canvas = ref<HTMLElement>();
const {
  detail,
  geometry,
  beginDetail,
  closeDetail,
  applyDetail,
  measureDetail,
} = useDetailEditing({
  sheet,
  definition,
  revision: undoVersion,
  grid: () => grid,
  commit: applySheet,
  run: afterEditing,
  refresh: scheduleOverlay,
});
function finishDetail() {
  closeDetail();
  host.value?.focus({ preventScroll: true });
}
function selectRegion(id: string) {
  inspectorOpen.value = true;
  selectObject({ kind: 'regions', id });
}
function selectAddress(event: FocusEvent) {
  const target = event.currentTarget as HTMLElement;
  window.getSelection()?.selectAllChildren(target);
}
function goToAddress(event: KeyboardEvent) {
  if (event.isComposing) return;
  const el = event.currentTarget as HTMLElement;
  try {
    const target = locateRange(sheet.value, el.textContent ?? '');
    el.blur();
    void afterEditing(() => {
      grid?.reveal(target);
      host.value?.focus({ preventScroll: true });
    });
  } catch (error_) {
    message.warning(
      extractRequestErrorMessage(error_, $t('designer.enterAValidAddress')),
    );
    window.getSelection()?.selectAllChildren(el);
  }
}
function resetAddress(event: Event) {
  (event.currentTarget as HTMLElement).textContent = rangeAddress(
    selection.value,
  );
}
const outsidePrint = computed(() => {
  if (sheet.value.print.rangeMode !== 'MANUAL') return false;
  if (activeLayer.value)
    return diagnostics.value.omittedLayerIds.has(activeLayer.value.id);
  const r = sheet.value.print.range;
  const v = selection.value;
  return (
    r &&
    (v.startRow < r.startRow ||
      v.endRow > r.endRow ||
      v.startColumn < r.startColumn ||
      v.endColumn > r.endColumn)
  );
});
function toggleHidden() {
  showHidden.value = !showHidden.value;
  grid?.setShowHidden(showHidden.value);
}
const expressionDraft = ref('');
const expressionOpen = ref(false);
const numberDialog = ref<{
  title: string;
  type: 'column-width' | 'insert-column' | 'insert-row' | 'row-height';
  value: number;
}>();
const numberLimit = computed(() => {
  const type = numberDialog.value?.type;
  if (type === 'insert-row') return 10_000;
  if (type === 'insert-column') return 200;
  return 500;
});
const context = ref<{ x: number; y: number; axis?: 'column' | 'row' }>();
const state = ref<GwSheetState>({
  range: selection.value,
  style: defaultStyle(),
  mixed: [],
  painting: false,
  merged: false,
});
const { contentIsMaximize } = usePreferences();
let originalLayout: undefined | { header: boolean; sidebar: boolean };
const activeCell = computed(() =>
  sheet.value.cells.find(
    (c) =>
      c.row === selection.value.startRow &&
      c.column === selection.value.startColumn,
  ),
);
const labels = computed(() =>
  Object.fromEntries(
    definition.value.datasets.flatMap((ds) =>
      ds.fields.map((field) => [
        field.sysReportDatasetFieldId,
        field.fieldName,
      ]),
    ),
  ),
);
const boundField = computed(() => {
  const b = activeCell.value?.binding;
  const ds = definition.value.datasets.find(
    (d) => d.sysReportDatasetId === b?.datasetId,
  );
  const field = ds?.fields.find(
    (f) => f.sysReportDatasetFieldId === b?.fieldId,
  );
  return ds && field
    ? {
        name: `${ds.datasetName} · ${field.fieldName}`,
        code: `${ds.datasetCode}.${field.fieldCode}`,
      }
    : undefined;
});
const contentType = computed(() => {
  if (activeCell.value?.diagonal) return $t('designer.diagonalHeader');
  if (activeCell.value?.binding) return $t('designer.dataBinding');
  if (activeCell.value?.expression === 'ROWNO()')
    return $t('designer.rowNumber');
  return activeCell.value?.expression
    ? $t('designer.expression')
    : $t('designer.plainContent');
});
const contentText = computed(
  () =>
    boundField.value?.name ??
    (activeCell.value ? cellText(activeCell.value, labels.value) : ''),
);
const [SettingsForm, settingsFormApi] = useVbenForm({
  scrollToFirstError: true,
  wrapperClass: 'grid-cols-1',
  showDefaultActions: false,
  submitOnEnter: false,
  schema: [
    {
      fieldName: 'reportName',
      label: $t('designer.reportName'),
      component: 'Input',
      componentProps: { maxlength: 100 },
      rules: z
        .string()
        .max(100, $t('designer.limitReportNamesTo100Characters'))
        .refine((value) => !!value.trim(), $t('designer.enterAReportName')),
    },
    {
      fieldName: 'reportCode',
      label: $t('designer.reportCode'),
      component: 'Input',
      componentProps: { maxlength: 50 },
      rules: z
        .string()
        .max(50, $t('designer.limitReportCodesTo50Characters'))
        .refine((value) => !!value.trim(), $t('designer.enterAReportCode')),
    },
    {
      fieldName: 'reportDesc',
      label: $t('designer.description'),
      component: 'Textarea',
      componentProps: { maxlength: 500, rows: 3 },
    },
  ],
});
const [SettingsModal, settingsModalApi] = useVbenModal({
  title: $t('designer.settings'),
  onConfirm: saveSettings,
  onOpenChange(open) {
    if (open)
      void settingsFormApi.setValues({
        reportCode: definition.value.reportCode,
        reportName: definition.value.reportName,
        reportDesc: definition.value.reportDesc ?? '',
      });
  },
});
let settingsApplying = false;
const formatTarget = ref<{
  sheetId: string;
  range: Merge;
  format: string;
  sampleValue: string;
  sampleType: 'NUMBER' | 'TEXT';
}>();
watch([selectedSheet, () => JSON.stringify(selection.value)], () => {
  formatTarget.value = undefined;
});
const [NumberForm, numberFormApi] = useVbenForm({
  wrapperClass: 'grid-cols-1',
  showDefaultActions: false,
  submitOnEnter: false,
  schema: [
    {
      fieldName: 'value',
      label: $t('designer.quantity'),
      component: 'InputNumber',
      componentProps: () => ({
        min: numberDialog.value?.type.startsWith('insert') ? 1 : 2,
        max: numberLimit.value,
        precision: numberDialog.value?.type.startsWith('insert') ? 0 : 2,
        class: 'w-full',
      }),
      rules: z
        .number({ error: $t('designer.enterAValidNumber') })
        .min(1, $t('designer.enterAValueOfAtLeast1'))
        .superRefine((value, context) => {
          const type = numberDialog.value?.type;
          const max = numberLimit.value;
          if (
            value > max ||
            value < (type?.startsWith('insert') ? 1 : 2) ||
            (type?.startsWith('insert') && !Number.isInteger(value))
          )
            context.addIssue({
              code: 'custom',
              message: $t('designer.enterRange', [
                max,
                type?.startsWith('insert')
                  ? $t('designer.integer')
                  : $t('designer.number'),
              ]),
            });
        }),
    },
  ],
});
const [NumberModal, numberModalApi] = useVbenModal({
  onConfirm: applyNumber,
  onOpenChange(open) {
    if (open && numberDialog.value) {
      numberFormApi.updateSchema([
        { fieldName: 'value', label: numberDialog.value.title },
      ]);
      void numberFormApi.setValues({ value: numberDialog.value.value });
    }
    if (!open) numberDialog.value = undefined;
  },
});
let numberApplying = false;
let frame = 0;
let disposed = false;
let suspended = false;
const overlays = shallowRef<
  Record<string, { left: number; top: number; width: number; height: number }>
>({});
const images = ref<Record<string, string>>({});
const canUndo = computed(() => {
  void undoVersion.value;
  return history.canUndo;
});
const canRedo = computed(() => {
  void undoVersion.value;
  return history.canRedo;
});
const completions = computed(() => [
  ...definition.value.datasets.flatMap((ds) => [
    ...ds.fields.flatMap((f) => [
      `row.${f.fieldCode}`,
      `data.${ds.datasetCode}.${f.fieldCode}`,
      `group.${f.fieldCode}`,
    ]),
    ...ds.params.map((p) => `params.${ds.datasetCode}.${p.paramCode}`),
  ]),
  ...sheet.value.cells.map((c) => `cells['${c.id}']`),
]);
const batch = ref<BatchRequest>();
const batchError = ref('');
const batchDataset = computed(() =>
  definition.value.datasets.find(
    (ds) => ds.sysReportDatasetId === batch.value?.datasetId,
  ),
);
function openBatch(datasetId: string, ids: string[], detail: boolean) {
  void afterEditing(() => {
    if (!singleSelection.value) {
      message.warning($t('designer.selectAStartCell'));
      return;
    }
    const dataset = definition.value.datasets.find(
      (ds) => ds.sysReportDatasetId === datasetId,
    );
    const fields = new Map(
      dataset?.fields.map((f) => [f.sysReportDatasetFieldId, f]),
    );
    if (ids.some((id) => !fields.has(id))) {
      message.warning($t('designer.fieldsChangedSelectAgain'));
      dataPanel.value?.clearBatch();
      return;
    }
    batchError.value = '';
    batch.value = {
      datasetId,
      sheetId: selectedSheet.value,
      start: address(selection.value.startRow, selection.value.startColumn),
      fields: ids.map((id) => ({
        id,
        width: fieldWidth(requiredValue(fields.get(id))),
      })),
      headers: detail,
      detail,
      serial: false,
      autoWidth: detail,
      border: detail,
    };
  });
}
function editDetail(id: string) {
  void afterEditing(() => {
    const { request } = inspectDetail(definition.value, sheet.value, id);
    batchError.value = '';
    batch.value = request;
  });
}
function applyBatch(request: BatchRequest) {
  if (saving.value || selectedSheet.value !== request.sheetId) return;
  try {
    const result = generateFields(definition.value, request);
    applySheet(result.sheet);
    grid?.reveal(result.range);
    batch.value = undefined;
    dataPanel.value?.clearBatch();
  } catch (error_) {
    batchError.value = extractRequestErrorMessage(
      error_,
      $t('designer.cannotInsertFields'),
    );
  }
}
function applyProperties(value: ReportDefinition) {
  definition.value = value;
  commit(false);
  grid?.update(sheet.value);
}
let formula:
  | undefined
  | {
      group: symbol;
      controller: AbortController;
      original: string;
      last?: Promise<void>;
    };
function chooseContent(key: string) {
  if (key === 'static') {
    if (activeCell.value?.binding || activeCell.value?.expression)
      replaceContent(selection.value, { type: 'clear-content' });
    else
      editorRoot.value
        ?.querySelector<HTMLInputElement>('.formula-bar input')
        ?.focus();
  } else if (key === 'data') {
    leftTab.value = 'data';
    dataOpen.value = true;
    void nextTick(() =>
      editorRoot.value
        ?.querySelector<HTMLElement>(
          '.data .field[tabindex],.data button.field,.data input',
        )
        ?.focus(),
    );
  } else if (key === 'sequence' || key === 'expression') void openPanel(key);
}
function beginFormula() {
  formula = {
    group: Symbol('formula'),
    controller: new AbortController(),
    original: contentText.value,
  };
}
function revertFormula() {
  if (!formula) return;
  formula.controller.abort();
  const restored = history.cancelGroup(formula.group);
  if (restored) restore(restored);
  formula.controller = new AbortController();
}
function changeFormula(value: string) {
  if (!formula || !singleSelection.value) return;
  if (value === formula.original) {
    revertFormula();
    return;
  }
  formula.last = grid?.execute(
    { type: 'content', value },
    { group: formula.group, signal: formula.controller.signal },
  );
}
function finishFormula() {
  const edit = formula;
  formula = undefined;
  if (edit) void edit.last?.then(() => history.finishGroup(edit.group));
}
function cancelFormula(event: KeyboardEvent) {
  if (event.isComposing) return;
  revertFormula();
  host.value?.focus({ preventScroll: true });
}
function commit(reload = true, group?: symbol) {
  if (!history.commit(definition.value, group)) return;
  if (lastIssue.value) {
    if (lastIssue.value.section === 'print') validateSheetsAfterChange();
    else if (bindingResolved(definition.value, lastIssue.value)) dismissIssue();
  }
  saveFailed.value = false;
  undoVersion.value++;
  scheduleOverlay();
  if (reload) grid?.load(sheet.value, showError);
}
function showError(value: string) {
  lastIssue.value = undefined;
  error.value = value;
}
function restore(value: ReportDefinition) {
  const oldLabels = labels.value;
  saveFailed.value = false;
  definition.value = value;
  if (!value.sheets.some((s) => s.sysReportSheetId === selectedSheet.value)) {
    const first = value.sheets[0];
    if (!first) throw new Error($t('designer.sheetMissingFromEditHistory'));
    selectedSheet.value = first.sysReportSheetId;
  }
  undoVersion.value++;
  if (JSON.stringify(oldLabels) === JSON.stringify(labels.value))
    grid?.update(sheet.value);
  else grid?.load(sheet.value, showError);
  scheduleOverlay();
}
function undo() {
  restore(history.undo());
}
function redo() {
  restore(history.redo());
}
const { bind, replaceContent, dragOver, drop, dropStyle } = useFieldBinding({
  grid: () => grid,
  definition,
  sheet,
  selection,
  labels,
  host,
  zoom,
  saving,
  preview,
  showError,
});
async function flushEditor() {
  cancelDrag?.();
  if (!(await guard())) return false;
  const active = document.activeElement;
  if (
    active instanceof HTMLElement &&
    editorRoot.value?.contains(active) &&
    !active.closest('.field-handles')
  )
    active.blur();
  await nextTick();
  grid?.finishEditing();
  if ((await grid?.settled()) === false) return false;
  const valid = await properties.value?.flush();
  await nextTick();
  return valid !== false && (await grid?.settled()) !== false;
}
function savedCopy(result: ReportDefinition) {
  const index = definition.value.sheets.findIndex(
    (s) => s.sysReportSheetId === selectedSheet.value,
  );
  definition.value = editorDocument(result);
  selectedSheet.value = (
    result.sheets[index] ?? requiredValue(result.sheets[0])
  ).sysReportSheetId;
  selectObject();
  saveDialog.value = undefined;
  dismissIssue();
  saveFailed.value = false;
  history.reset(definition.value, true);
  undoVersion.value++;
  grid?.clearClipboard();
  grid?.load(sheet.value);
  emit('saved', result);
  message.success($t('designer.savedAsADisabledTemplate'));
}
async function save(asCopy = false) {
  await transitions;
  if (
    saving.value ||
    openingPreview.value ||
    preview.value ||
    saveDialog.value ||
    disposed
  )
    return false;
  saving.value = true;
  if (!lastIssue.value) error.value = '';
  try {
    if (!(await flushEditor())) return false;
    if (properties.value && !(await properties.value.validatePrint()))
      return false;
    if (
      !definition.value.reportCode.trim() ||
      !definition.value.reportName.trim()
    ) {
      settingsModalApi.open();
      await nextTick();
      await settingsFormApi.validate();
      return false;
    }
    if (!validateSheets()) return false;
    if (asCopy) {
      saveDialog.value = { latest: definition.value, copyOnly: true };
      return false;
    }
    grid?.pause(true);
    const result = await doSave(clone(definition.value));
    definition.value = editorDocument(result);
    dismissIssue();
    history.reset(definition.value, true);
    saveFailed.value = false;
    undoVersion.value++;
    grid?.load(sheet.value, showError);
    emit('saved', result);
    message.success($t('designer.reportSaved'));
    return true;
  } catch (caughtError) {
    showError(
      extractRequestErrorMessage(caughtError, $t('designer.saveFailed')),
    );
    saveFailed.value = true;
    const issue = reportIssue(caughtError);
    if (issue?.section === 'version' && definition.value.sysReportId) {
      try {
        saveDialog.value = {
          latest: await doGetById(definition.value.sysReportId),
          copyOnly: false,
        };
      } catch (error_) {
        showError(
          extractRequestErrorMessage(
            error_,
            $t('designer.couldNotLoadTheLatestVersionYour'),
          ),
        );
      }
    } else locate(caughtError);
    return false;
  } finally {
    saving.value = false;
    if (!preview.value && !suspended && !disposed) grid?.pause(false);
  }
}
function validateSheetsAfterChange() {
  const current = definition.value.sheets.find(
    (s) => s.sysReportSheetId === lastIssue.value?.sheetId,
  );
  try {
    if (current) validatePrintSettings(current);
    dismissIssue();
  } catch (error_) {
    lastIssue.value = reportIssue(error_);
    error.value = extractRequestErrorMessage(
      error_,
      $t('designer.checkPageSettings'),
    );
  }
}
function validateSheets() {
  for (const item of definition.value.sheets) {
    try {
      validatePrintSettings(item);
    } catch (error_) {
      showError(
        extractRequestErrorMessage(error_, $t('designer.checkPageSettings')),
      );
      locate(error_);
      return false;
    }
  }
  return true;
}
function locate(reason: unknown) {
  const issue = reportIssue(reason);
  if (!issue) return;
  if (issue.message) {
    lastIssue.value = issue;
    error.value = issue.message;
  }
  void revealIssue(issue);
}
async function revealIssue(issue: ReportIssue) {
  if (issue.section === 'dataset' && issue.datasetId) {
    leftTab.value = 'data';
    selectDataset(issue.datasetId);
    dataOpen.value = true;
    await nextTick();
    dataPanel.value?.openById(issue.datasetId, 'edit', issue);
    return;
  }
  const target = definition.value.sheets.find(
    (s) => s.sysReportSheetId === issue.sheetId,
  );
  if (target && target.sysReportSheetId !== selectedSheet.value)
    switchSheet(target.sysReportSheetId);
  const current = sheet.value;
  if (issue.sheetId && !target) return;
  const cell =
    issue.section === 'cell' && issue.objectId
      ? current.cells.find((c) => c.id === issue.objectId)
      : undefined;
  const region = current.regions.find((r) => r.id === issue.objectId);
  const layer = current.layers.find((l) => l.id === issue.objectId);
  const row = cell?.row ?? issue.row ?? region?.startRow ?? layer?.anchorRow;
  const column =
    cell?.column ??
    issue.column ??
    region?.startColumn ??
    layer?.anchorColumn ??
    (issue.section === 'cell' && row !== undefined ? 0 : undefined);
  if (
    row !== undefined &&
    column !== undefined &&
    row < current.rowCount &&
    column < current.columnCount
  ) {
    grid?.reveal(
      region ?? {
        startRow: row,
        endRow: row,
        startColumn: column,
        endColumn: column,
      },
    );
  }
  selectObject(objects.value.find((o) => o.id === issue.objectId));
  if (issue.section === 'print') pageSection.value = issue.field || 'paper';
  inspectorOpen.value = true;
  await nextTick();
  await properties.value?.openTab(issue.section, issue.field, !!issue.message);
  if (issue.section === 'cell' && issue.field === 'expression')
    openExpression();
}
async function openPreview() {
  await transitions;
  if (
    openingPreview.value ||
    disposed ||
    suspended ||
    resolveClose ||
    saveDialog.value
  )
    return;
  openingPreview.value = true;
  try {
    if (
      preview.value ||
      saving.value ||
      !(await flushEditor()) ||
      !((await properties.value?.validatePrint()) ?? true) ||
      !validateSheets() ||
      disposed ||
      suspended
    )
      return;
    if (!definition.value.reportName.trim()) {
      settingsModalApi.open();
      return;
    }
    grid?.pause(true);
    preview.value = true;
    cancelAnimationFrame(frame);
    frame = 0;
  } finally {
    openingPreview.value = false;
  }
}
async function closePreview() {
  preview.value = false;
  await nextTick();
  grid?.pause(false);
  scheduleOverlay();
  host.value?.focus({ preventScroll: true });
}
const closing = ref(false);
let resolveClose: ((leave: boolean) => void) | undefined;
function finishClose(leave: boolean) {
  const resolve = resolveClose;
  resolveClose = undefined;
  closing.value = false;
  resolve?.(leave);
}
async function saveBeforeClose() {
  if (saving.value) return;
  closing.value = false;
  if (preview.value) await closePreview();
  finishClose(await save());
}
async function canLeave() {
  await transitions;
  if (saving.value || openingPreview.value || resolveClose || saveDialog.value)
    return false;
  if (!(await guard())) return false;
  const valid = preview.value || (await flushEditor());
  if (valid && !dirty.value) return true;
  return new Promise<boolean>((resolve) => {
    resolveClose = resolve;
    closing.value = true;
  });
}
async function close() {
  if (await canLeave()) emit('close');
}
onBeforeRouteLeave(async () => {
  if (!(await canLeave())) return false;
  emit('close');
  return true;
});
function beforeUnload(event: BeforeUnloadEvent) {
  grid?.finishEditing();
  if (dirty.value || creation.value) {
    event.preventDefault();
    event.returnValue = '';
  }
}
function mountGrid() {
  if (!host.value || grid) return;
  grid = new GwSheet(
    host.value,
    sheet.value,
    (next, source, group) => {
      const index = definition.value.sheets.findIndex(
        (s) => s.sysReportSheetId === next.sysReportSheetId,
      );
      markRaw(next.cells);
      definition.value.sheets[index] = next;
      if (source) {
        const sourceIndex = definition.value.sheets.findIndex(
          (s) => s.sysReportSheetId === source.sysReportSheetId,
        );
        markRaw(source.cells);
        definition.value.sheets[sourceIndex] = source;
      }
      commit(false, group);
    },
    (range) => {
      selection.value = range;
      selectObject();
    },
    undo,
    redo,
    showError,
    () => labels.value,
    {
      definition: () => definition.value,
      rendered: scheduleOverlay,
      printInfo: () => diagnostics.value,
      scale: () => zoom.value / 100,
      replace: (range, value) =>
        replaceContent(range, { type: 'content', value }),
      prepare: (next) => loadFonts([next]),
      context: (value) => {
        context.value = value;
      },
      state: (value) => {
        state.value = value;
        selection.value = value.range;
      },
    },
  );
}
let transitions = Promise.resolve();
function afterEditing(action: () => void) {
  transitions = transitions
    .then(async () => {
      if (
        disposed ||
        suspended ||
        openingPreview.value ||
        preview.value ||
        saving.value ||
        saveDialog.value
      )
        return;
      if ((await flushEditor()) && !disposed && !saving.value && !preview.value)
        action();
    })
    .catch((error_) =>
      showError(
        extractRequestErrorMessage(error_, $t('designer.sheetOperationFailed')),
      ),
    );
  return transitions;
}
function switchSheet(id: string) {
  if (!definition.value.sheets.some((s) => s.sysReportSheetId === id)) return;
  grid?.finishEditing();
  selectedSheet.value = id;
  selectObject();
  selection.value = { startRow: 0, endRow: 0, startColumn: 0, endColumn: 0 };
  grid?.load(sheet.value, showError);
}
function addSheet() {
  if (definition.value.sheets.length >= 20) {
    showError($t('designer.aTemplateCanContainUpTo20'));
    return;
  }
  let n = 1;
  while (
    definition.value.sheets.some(
      (s) => s.sheetName.toLocaleLowerCase() === `sheet${n}`,
    )
  )
    n++;
  const next = newSheet(`Sheet${n}`);
  definition.value.sheets.push(next);
  switchSheet(next.sysReportSheetId);
  commit();
}
const singleSelection = computed(() =>
  singleCellRange(sheet.value, selection.value),
);
function command(action: GwSheetAction) {
  if (creation.value) {
    void afterEditing(() => command(action));
    return;
  }
  if (
    (action.type === 'content' || action.type === 'binding') &&
    !singleSelection.value
  ) {
    message.warning($t('designer.selectOneCellToChangeItsContent'));
    return;
  }

  if (
    action.type === 'merge' &&
    !action.discard &&
    sheet.value.cells.some(
      (c) =>
        c.row >= selection.value.startRow &&
        c.row <= selection.value.endRow &&
        c.column >= selection.value.startColumn &&
        c.column <= selection.value.endColumn &&
        (c.row !== selection.value.startRow ||
          c.column !== selection.value.startColumn) &&
        (c.binding || c.expression || (c.value !== '' && c.value !== null)),
    )
  ) {
    Modal.confirm({
      title: $t('designer.mergeCells'),
      content: $t('designer.confirmMergeNote'),
      okText: $t('designer.merge'),
      onOk: () => grid?.execute({ type: 'merge', discard: true }),
    });
    return;
  }
  void grid?.execute(action);
}
function enterFocus() {
  if (originalLayout) return;
  originalLayout = {
    header: preferences.header.hidden,
    sidebar: preferences.sidebar.hidden,
  };
  updatePreferences({ header: { hidden: true }, sidebar: { hidden: true } });
}
function leaveFocus() {
  if (!originalLayout) return;
  updatePreferences({
    header: { hidden: originalLayout.header },
    sidebar: { hidden: originalLayout.sidebar },
  });
  originalLayout = undefined;
}
function toggleFocus() {
  const hidden = !contentIsMaximize.value;
  updatePreferences({ header: { hidden }, sidebar: { hidden } });
}
function openSettings() {
  settingsModalApi.open();
}
async function saveSettings() {
  if (settingsApplying) return;
  settingsApplying = true;
  settingsModalApi.lock();
  try {
    const validation = await settingsFormApi.validate();
    if (!validation.valid) return;
    const values = await settingsFormApi.getValues<{
      reportCode: string;
      reportName: string;
      reportDesc: string;
    }>();
    Object.assign(definition.value, values);
    commit(false);
    await settingsModalApi.close();
  } finally {
    settingsApplying = false;
    settingsModalApi.unlock();
  }
}
function openExpression() {
  if (activeCell.value?.diagonal) {
    message.warning($t('designer.turnOffTheDiagonalHeaderBeforeSetting'));
    return;
  }
  if (!singleSelection.value) {
    message.warning($t('designer.selectACellFirst'));
    return;
  }
  grid?.finishEditing();
  expressionDraft.value = activeCell.value?.expression ?? '';
  expressionOpen.value = true;
}
function saveExpression() {
  if (!singleSelection.value) return;
  replaceContent(selection.value, {
    type: 'expression',
    value: expressionDraft.value,
  });
  expressionOpen.value = false;
}
function openFormat() {
  grid?.finishEditing();
  const cell = activeCell.value;
  const value =
    cell && !cell.binding && !cell.expression ? cell.value : undefined;
  const format = state.value.style.format ?? '';
  formatTarget.value = {
    sheetId: selectedSheet.value,
    range: clone(selection.value),
    format,
    sampleValue: (() => {
      if (value === undefined) {
        if (format.startsWith('date:')) {
          return '2026-10-15 10:11:12';
        }
        return '1234.5678';
      }
      return String(value ?? '');
    })(),
    sampleType: (() => {
      if (value === undefined) {
        if (format.startsWith('date:')) {
          return 'TEXT';
        }
        return 'NUMBER';
      }
      if (typeof value === 'number') {
        return 'NUMBER';
      }
      return 'TEXT';
    })(),
  };
}
function applyFormat(format: string) {
  const target = formatTarget.value;
  if (
    !target ||
    target.sheetId !== selectedSheet.value ||
    JSON.stringify(target.range) !== JSON.stringify(selection.value)
  )
    return;
  command({ type: 'style', patch: { format: format || null } });
  formatTarget.value = undefined;
}
function toggleView(
  target: 'data' | 'guides' | 'hidden' | 'inspector' | 'objects' | 'reset',
) {
  if (creation.value) {
    void afterEditing(() => toggleView(target));
    return;
  }
  if (target === 'data' || target === 'objects') switchLeft(target);
  else if (target === 'inspector') inspectorOpen.value = !inspectorOpen.value;
  else if (target === 'guides') {
    guides.value = !guides.value;
    grid?.setGuides(guides.value);
  } else if (target === 'reset') {
    leftTab.value = 'data';
    resetLayout();
    guides.value = true;
    grid?.setGuides(true);
    if (!showHidden.value) toggleHidden();
    if (contentIsMaximize.value) leaveFocus();
  } else toggleHidden();
}
async function openDataset(id: string, action: 'edit' | 'sync' | 'test') {
  if (!(await guard())) return;
  leftTab.value = 'data';
  selectDataset(id);
  dataOpen.value = true;
  await nextTick();
  dataPanel.value?.openById(id, action);
}
async function openPanel(tab: string) {
  const kind = insertKinds.find((k) => k === tab);
  if (kind) {
    createAt(kind);
    return;
  }
  if (tab === 'batch') {
    leftTab.value = 'data';
    dataOpen.value = true;
    await nextTick();
    if (currentDataset.value) dataPanel.value?.startBatch(currentDataset.value);
    return;
  }
  if (tab.startsWith('add-')) {
    leftTab.value = 'data';
    dataOpen.value = true;
    await nextTick();
    const source = tab.slice(4);
    if (source === 'business' || source === 'api' || source === 'json')
      dataPanel.value?.add(source);
    return;
  }
  if (tab === 'data') {
    leftTab.value = 'data';
    dataOpen.value = true;
    return;
  }
  if (tab === 'expression' || tab === 'sequence') {
    openExpression();
    if (tab === 'sequence' && expressionOpen.value)
      expressionDraft.value = 'ROWNO()';
    return;
  }
  inspectorOpen.value = true;
  const [key, section] = tab.split(':');
  if (key === 'print') pageSection.value = section || 'paper';
  else selectObject();
  await nextTick();
  await properties.value?.openTab(requiredValue(key), section);
}
const contextItems = computed<MenuEntry[]>(() => {
  const axis = context.value?.axis;
  const cols = selection.value.endColumn - selection.value.startColumn + 1;
  const rows = selection.value.endRow - selection.value.startRow + 1;
  return [
    { key: 'cut', label: $t('designer.cut'), shortcut: 'Ctrl+X' },
    { key: 'copy', label: $t('designer.copy'), shortcut: 'Ctrl+C' },
    { key: 'paste', label: $t('designer.paste'), shortcut: 'Ctrl+V' },
    {
      key: 'paste-text',
      label: $t('designer.pasteTextOnly'),
      shortcut: 'Ctrl+Shift+V',
    },
    {
      key: 'paste-format',
      label: $t('designer.pasteFormatOnly'),
      shortcut: 'Ctrl+Alt+V',
    },
    ...(axis === 'column'
      ? []
      : [
          {
            key: 'insert-row',
            label: $t('designer.insertRows', [rows]),
            separator: true,
          },
          {
            key: 'delete-row',
            label: $t('designer.deleteSelectedRows'),
            danger: true,
          },
        ]),
    ...(axis === 'row'
      ? []
      : [
          {
            key: 'insert-column',
            label: $t('designer.insertColumns', [cols]),
            separator: true,
          },
          {
            key: 'delete-column',
            label: $t('designer.deleteSelectedColumns'),
            danger: true,
          },
        ]),
    ...(axis
      ? [
          {
            key: axis === 'row' ? 'row-height' : 'column-width',
            label:
              axis === 'row'
                ? $t('designer.setRowHeight')
                : $t('designer.setColumnWidth'),
          },
        ]
      : []),
    {
      key: 'clear-content',
      label: $t('designer.clearContent'),
      shortcut: 'Delete',
      separator: true,
    },
    { key: 'clear-format', label: $t('designer.clearFormat') },
    { key: 'auto-column-width', label: $t('designer.fitWidthToStaticContent') },
    { key: 'auto-row-height', label: $t('designer.fitHeightToStaticContent') },
    {
      key: state.value.merged ? 'unmerge' : 'merge',
      label: state.value.merged
        ? $t('designer.unmerge')
        : $t('designer.mergeCells'),
    },
    {
      key: 'cell-properties',
      label: $t('designer.advancedCellSettings'),
      separator: true,
    },
  ];
});
function contextAction(key: string) {
  if (key === 'auto-column-width' || key === 'auto-row-height') {
    command({ type: key });
    return;
  }
  if (key === 'cell-properties') {
    void openPanel('cell');
    return;
  }
  if (key === 'paste-text' || key === 'paste-format') {
    command({ type: 'paste', mode: key === 'paste-text' ? 'text' : 'format' });
    return;
  }
  if (
    key === 'insert-row' ||
    key === 'insert-column' ||
    key === 'row-height' ||
    key === 'column-width'
  ) {
    const row = key === 'insert-row' || key === 'row-height';
    const insert = key.startsWith('insert');
    let value: number;
    if (insert)
      value = row
        ? selection.value.endRow - selection.value.startRow + 1
        : selection.value.endColumn - selection.value.startColumn + 1;
    else
      value = row
        ? (sheet.value.rowHeights[selection.value.startRow] ?? 7)
        : (sheet.value.columnWidths[selection.value.startColumn] ?? 22);
    numberDialog.value = {
      title: {
        'insert-row': $t('designer.rowsToInsert'),
        'insert-column': $t('designer.columnsToInsert'),
        'row-height': $t('designer.heightMm'),
        'column-width': $t('designer.widthMm'),
      }[key],
      type: key,
      value,
    };
    numberModalApi.setState({ title: numberDialog.value.title });
    numberModalApi.open();
    return;
  }
  if (
    key === 'cut' ||
    key === 'copy' ||
    key === 'paste' ||
    key === 'delete-row' ||
    key === 'delete-column' ||
    key === 'clear-content' ||
    key === 'clear-format' ||
    key === 'merge' ||
    key === 'unmerge'
  )
    command({ type: key });
}
async function applyNumber() {
  if (numberApplying) return;
  const dialog = numberDialog.value;
  if (!dialog) return;
  numberApplying = true;
  numberModalApi.lock();
  try {
    const validation = await numberFormApi.validate();
    if (!validation.valid) return;
    const values = await numberFormApi.getValues<{ value: number }>();
    if (dialog.type === 'insert-row' || dialog.type === 'insert-column')
      command({ type: dialog.type, count: values.value });
    else command({ type: dialog.type, value: values.value });
    await numberModalApi.close();
  } finally {
    numberApplying = false;
    numberModalApi.unlock();
  }
}
function reorder(from: string, to: string) {
  const list = definition.value.sheets;
  const source = list.findIndex((s) => s.sysReportSheetId === from);
  const target = list.findIndex((s) => s.sysReportSheetId === to);
  const item = list[source];
  if (!item || target === -1) return;
  list.splice(source, 1);
  list.splice(target, 0, item);
  commit(false);
}
function renameSheet(id: string, name: string) {
  const item = definition.value.sheets.find((s) => s.sysReportSheetId === id);
  if (item) {
    item.sheetName = name;
    commit();
  }
}
function shortcut(event: KeyboardEvent) {
  if (
    suspended ||
    preview.value ||
    event.isComposing ||
    closing.value ||
    saveDialog.value
  )
    return;
  const form =
    event.target instanceof Element &&
    event.target.closest(
      '[role="dialog"],[role="menu"],.ant-select-dropdown,.ant-select-open,.cm-editor',
    );
  if (!form && event.key === 'Escape' && !deciding.value && creation.value) {
    event.preventDefault();
    event.stopImmediatePropagation();
    cancelCreation();
    return;
  }
  if (
    !form &&
    !creation.value &&
    !objectMenu.value &&
    !saving.value &&
    !openingPreview.value &&
    (objectTarget.value ||
      event.target === document.body ||
      (event.target instanceof Element &&
        event.target.closest('.sheet-toolbar,.object-tree'))) &&
    !(
      event.target instanceof Element &&
      event.target.closest('input,textarea,[contenteditable=true],.ant-select')
    )
  ) {
    if (event.key === 'Escape' && !cancelDrag && objectTarget.value) {
      event.preventDefault();
      event.stopImmediatePropagation();
      selectObject();
      host.value?.focus({ preventScroll: true });
      return;
    }
    if (
      (event.ctrlKey || event.metaKey) &&
      ['y', 'z'].includes(event.key.toLowerCase())
    ) {
      event.preventDefault();
      event.stopImmediatePropagation();
      void afterEditing(
        event.shiftKey || event.key.toLowerCase() === 'y' ? redo : undo,
      );
      return;
    }
  }
  if (cancelDrag && event.key === 'Escape') {
    event.stopImmediatePropagation();
    event.preventDefault();
    cancelDrag();
    return;
  }
  if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 's') {
    event.preventDefault();
    event.stopImmediatePropagation();
    if (
      event.target instanceof Element &&
      event.target.closest('[role="dialog"]')
    )
      return;
    if (!saving.value && !loading.value) void save();
  }
}
function copySheet() {
  if (definition.value.sheets.length >= 20) {
    showError($t('designer.aTemplateCanContainUpTo20'));
    return;
  }
  const source = sheet.value;
  if (
    definition.value.sheets.reduce(
      (total, s) => total + s.cells.length,
      source.cells.length,
    ) > 20_000
  ) {
    showError($t('designer.copyWouldExceedThe20000Cell'));
    return;
  }
  const copy = clone(source);
  copy.sysReportSheetId = newId();
  copy.sheetName = nextSheetName(source.sheetName, definition.value.sheets);
  const mapping = new Map<string, string>();
  [...copy.cells, ...copy.regions, ...copy.layers].forEach((object) =>
    mapping.set(object.id, newId()),
  );
  const rewrite = (expression: string) =>
    expression.replaceAll(
      /\bcells\s*\[\s*(['"])([\w-]+)\1\s*\]/g,
      (match: string, _quote: string, id: string) => {
        const next = mapping.get(id);
        return next ? match.replace(id, next) : match;
      },
    );
  const mappedId = (id: string) => {
    const value = mapping.get(id);
    if (!value)
      throw new Error($t('designer.invalidInternalReferenceWhileCopyingSheet'));
    return value;
  };
  for (const cell of copy.cells) {
    cell.id = mappedId(cell.id);
    if (cell.expression) cell.expression = rewrite(cell.expression);
    if (cell.hiddenExpression)
      cell.hiddenExpression = rewrite(cell.hiddenExpression);
    if (cell.dynamicMerge)
      cell.dynamicMerge.regionId = mappedId(cell.dynamicMerge.regionId);
    cell.conditions.forEach(
      (condition) => (condition.expression = rewrite(condition.expression)),
    );
  }
  for (const region of copy.regions) {
    region.id = mappedId(region.id);
    if (region.parentId) region.parentId = mapping.get(region.parentId);
  }
  copy.rowHiddenExpressions = Object.fromEntries(
    Object.entries(copy.rowHiddenExpressions ?? {}).map(([row, value]) => [
      row,
      rewrite(value),
    ]),
  );
  copy.layers.forEach((layer) => {
    layer.id = mappedId(layer.id);
    if (layer.expression) layer.expression = rewrite(layer.expression);
  });
  const copiedLinks = definition.value.links
    .filter(
      (link) =>
        link.sysReportSheetId === source.sysReportSheetId &&
        link.linkType !== 'DATASET_RELATION',
    )
    .map((link) => ({
      ...clone(link),
      sysReportLinkId: newId(),
      sysReportSheetId: copy.sysReportSheetId,
      sourceKey: mapping.get(link.sourceKey ?? ''),
    }));
  definition.value.links.push(...copiedLinks);
  definition.value.sheets.push(copy);
  switchSheet(copy.sysReportSheetId);
  commit();
}
function removeSheet() {
  if (definition.value.sheets.length === 1) {
    message.error($t('designer.keepAtLeastOneSheet'));
    return;
  }
  if (
    definition.value.links.some(
      (l) => l.sysReportSheetId === sheet.value.sysReportSheetId,
    )
  ) {
    message.error($t('designer.removeLinksToTheSheetFirst'));
    return;
  }
  Modal.confirm({
    title: $t('designer.deleteThisSheet'),
    content: $t('designer.youCanUndoThisDeletion'),
    onOk: () => {
      definition.value.sheets.splice(
        definition.value.sheets.indexOf(sheet.value),
        1,
      );
      const first = definition.value.sheets[0];
      if (!first) throw new Error($t('designer.aReportNeedsAtLeastOneSheet'));
      switchSheet(first.sysReportSheetId);
      commit();
    },
  });
}
function moveSheet(delta: number) {
  const list = definition.value.sheets;
  const index = list.indexOf(sheet.value);
  const next = index + delta;
  if (next < 0 || next >= list.length) return;
  const currentSheet = list[index];
  const nextSheet = list[next];
  if (!currentSheet || !nextSheet) return;
  [list[index], list[next]] = [nextSheet, currentSheet];
  commit(false);
}
function scheduleOverlay() {
  if (!frame && !disposed && !suspended && !preview.value)
    frame = requestAnimationFrame(overlayFrame);
}
function overlayFrame() {
  frame = 0;
  if (disposed || suspended || preview.value) return;
  if (
    sheet.value.layers.length === 0 &&
    sheet.value.regions.length === 0 &&
    !ghost.value
  ) {
    if (Object.keys(overlays.value).length > 0) overlays.value = {};
    return;
  }
  const base = host.value?.getBoundingClientRect();
  const over = host.value
    ?.querySelector('.x-spreadsheet-overlayer')
    ?.getBoundingClientRect();
  const next: Record<
    string,
    { left: number; top: number; width: number; height: number }
  > = {};
  if (grid && base && over) {
    const origin = grid.origin();
    const positions = new Map<string, ReturnType<GwSheet['rect']>>();
    const rectAt = (row: number, col: number) => {
      const key = `${row}:${col}`;
      const cached = positions.get(key);
      if (cached) return cached;
      const result = requiredValue(grid).rect(row, col);
      positions.set(key, result);
      return result;
    };
    measureDetail(
      origin.left + (over.left - base.left) / (zoom.value / 100),
      origin.top + (over.top - base.top) / (zoom.value / 100),
      rectAt,
    );
    const layers = draftLayer.value
      ? [...sheet.value.layers, draftLayer.value]
      : sheet.value.layers;
    for (const source of layers) {
      const layer = moving.value?.id === source.id ? moving.value : source;
      const rect = rectAt(layer.anchorRow, layer.anchorColumn);
      next[layer.id] = {
        left:
          origin.left +
          (over.left - base.left) / (zoom.value / 100) +
          rect.left +
          layer.offsetX * PX_PER_MM,
        top:
          origin.top +
          (over.top - base.top) / (zoom.value / 100) +
          rect.top +
          layer.offsetY * PX_PER_MM,
        width: layer.width * PX_PER_MM,
        height: layer.height * PX_PER_MM,
      };
    }
    const regions = draftRegion.value
      ? [...sheet.value.regions, draftRegion.value]
      : sheet.value.regions;
    for (const r of regions) {
      const start = rectAt(r.startRow, r.startColumn);
      const end = rectAt(r.endRow, r.endColumn);
      next[r.id] = {
        left:
          origin.left +
          (over.left - base.left) / (zoom.value / 100) +
          start.left,
        top:
          origin.top + (over.top - base.top) / (zoom.value / 100) + start.top,
        width: end.left + end.width - start.left,
        height: end.top + end.height - start.top,
      };
    }
  }
  if (JSON.stringify(next) !== JSON.stringify(overlays.value))
    overlays.value = next;
}
function position(id: string) {
  const r = overlays.value[id];
  return r
    ? {
        left: `${r.left}px`,
        top: `${r.top}px`,
        width: `${r.width}px`,
        height: `${r.height}px`,
      }
    : { display: 'none' };
}
function nudge(event: KeyboardEvent, layer: ReportLayer) {
  if (creation.value || moving.value || saving.value || preview.value) return;
  if (event.key === 'Delete' || event.key === 'Enter' || event.key === 'F2') {
    event.preventDefault();
    event.stopPropagation();
    if (event.key === 'Delete' && currentObject.value)
      removeObject(currentObject.value);
    else revealLayer(layer.id, true);
    return;
  }
  if (!['ArrowDown', 'ArrowLeft', 'ArrowRight', 'ArrowUp'].includes(event.key))
    return;
  event.preventDefault();
  event.stopPropagation();
  const step = event.shiftKey ? 1 : 0.1;
  const horizontal = event.key === 'ArrowLeft' || event.key === 'ArrowRight';
  const key = horizontal ? 'offsetX' : 'offsetY';
  layer[key] = millimeters(
    Math.max(
      -1000,
      Math.min(
        1000,
        layer[key] +
          (event.key === 'ArrowLeft' || event.key === 'ArrowUp' ? -step : step),
      ),
    ),
  );
  commitObject();
}
let cancelDrag: (() => void) | undefined;
function startDrag(event: PointerEvent, layer: ReportLayer, resize = false) {
  if (event.button !== 0 || creation.value || saving.value) return;
  event.preventDefault();
  event.stopPropagation();
  cancelDrag?.();
  const target = event.currentTarget as HTMLElement;
  target.focus({ preventScroll: true });
  revealLayer(layer.id);
  target.setPointerCapture(event.pointerId);
  const start = {
    x: event.clientX,
    y: event.clientY,
    offsetX: layer.offsetX,
    offsetY: layer.offsetY,
    width: layer.width,
    height: layer.height,
  };
  const move = (e: PointerEvent) => {
    scheduleOverlay();
    const dx = (e.clientX - start.x) / PX_PER_MM / (zoom.value / 100);
    const dy = (e.clientY - start.y) / PX_PER_MM / (zoom.value / 100);
    const bounded = (original: number, delta: number, min: number) =>
      delta === 0
        ? original
        : millimeters(Math.min(1000, Math.max(min, original + delta)));
    moving.value = resize
      ? {
          ...layer,
          width: bounded(start.width, dx, 1),
          height: bounded(start.height, dy, 1),
        }
      : {
          ...layer,
          offsetX: bounded(start.offsetX, dx, -1000),
          offsetY: bounded(start.offsetY, dy, -1000),
        };
  };
  const abort = new AbortController();
  const stop = (accept = false) => {
    if (abort.signal.aborted) return;
    abort.abort();
    cancelDrag = undefined;
    const change = moving.value;
    moving.value = undefined;
    if (accept && change && selectedLayer.value === layer.id) {
      const current = sheet.value.layers.find((l) => l.id === layer.id);
      if (current) {
        if (resize)
          Object.assign(current, {
            width: change.width,
            height: change.height,
          });
        else
          Object.assign(current, {
            offsetX: change.offsetX,
            offsetY: change.offsetY,
          });
        commitObject();
      }
    }
    scheduleOverlay();
  };
  cancelDrag = () => stop();
  const options = { signal: abort.signal };
  target.addEventListener('pointermove', move, options);
  target.addEventListener('pointerup', () => stop(true), options);
  target.addEventListener('pointercancel', cancelDrag, options);
  target.addEventListener('lostpointercapture', cancelDrag, options);
  window.addEventListener('blur', cancelDrag, options);
}
watch(
  () =>
    [
      definition.value.sysReportId,
      sheet.value.sysReportSheetId,
      ...sheet.value.layers.map((l) => l.fileId ?? ''),
    ].join(':'),
  async (key, _, onCleanup) => {
    const owner = sheet.value.sysReportSheetId;
    let current = true;
    onCleanup(() => {
      current = false;
    });
    images.value = {};
    if (!definition.value.sysReportId || !key) return;
    try {
      const result = await loadImages(
        definition.value.sysReportId,
        sheet.value.layers.map((l) => l.fileId ?? ''),
      );
      if (current && !disposed && sheet.value.sysReportSheetId === owner)
        images.value = result;
    } catch (error_) {
      if (current && !disposed && sheet.value.sysReportSheetId === owner)
        showError(
          extractRequestErrorMessage(
            error_,
            $t('designer.couldNotLoadDesignImage'),
          ),
        );
    }
  },
  { immediate: true },
);
onMounted(async () => {
  enterFocus();
  window.addEventListener('beforeunload', beforeUnload);
  window.addEventListener('keydown', shortcut, true);
  try {
    await Promise.all([
      reloadProviders(),
      loadFontCatalog().then((catalog) => {
        if (!disposed) fonts.value = catalog;
      }),
      loadFonts(definition.value.sheets),
    ]);
  } catch (caughtError) {
    showError(
      extractRequestErrorMessage(
        caughtError,
        $t('designer.initializationFailed'),
      ),
    );
  } finally {
    if (!disposed) {
      loading.value = false;
      await nextTick();
      if (!suspended) {
        mountGrid();
        overlayFrame();
      }
    }
  }
});
onBeforeUnmount(() => {
  cancelDrag?.();
  finishClose(false);
  grid?.finishEditing();
  leaveFocus();
  disposed = true;
  cancelAnimationFrame(frame);
  window.removeEventListener('beforeunload', beforeUnload);
  window.removeEventListener('keydown', shortcut, true);
  grid?.destroy();
});
onActivated(async () => {
  suspended = false;
  window.addEventListener('keydown', shortcut, true);
  enterFocus();
  if (!loading.value && !preview.value) {
    await nextTick();
    mountGrid();
    cancelAnimationFrame(frame);
    overlayFrame();
  }
});
onDeactivated(() => {
  closeDetail();
  cancelDrag?.();
  grid?.finishEditing();
  suspended = true;
  window.removeEventListener('keydown', shortcut, true);
  leaveFocus();
  cancelAnimationFrame(frame);
  grid?.destroy();
  grid = undefined;
  context.value = undefined;
});
</script>
<template>
  <SaveConflict
    v-if="saveDialog"
    :local="definition"
    :latest="saveDialog.latest"
    :copy-only="saveDialog.copyOnly"
    @close="saveDialog = undefined"
    @saved="savedCopy"
  />
  <Preview
    v-if="preview"
    :definition="definition"
    designer
    :draft="draftPreview"
    :initial-sheet-id="selectedSheet"
    @diagnose="previewLocation"
    @locate="
      async (reason) => {
        await closePreview();
        locate(reason);
      }
    "
    @validated="dismissIssue"
    @close="closePreview"
    @thumbnail="
      (fileId) => {
        definition.thumbnailFileId = fileId;
        commit(false);
      }
    "
  />
  <BatchFields
    v-if="batch && batchDataset"
    :initial="batch"
    :sheet="sheet"
    :dataset="batchDataset"
    :error="batchError"
    @close="batch = undefined"
    @apply="applyBatch"
  />
  <section
    v-show="!preview"
    ref="editorRoot"
    class="report-editor"
    :class="{ focused: contentIsMaximize }"
    @keydown.capture="shortcut"
  >
    <Toolbar
      :inert="saving || openingPreview"
      :loading="loading"
      :state="state"
      :fonts="fonts"
      :can-undo="canUndo"
      :can-redo="canRedo"
      :datasets="definition.datasets"
      :data-open="dataOpen"
      :inspector-open="inspectorOpen"
      :show-hidden="showHidden"
      :guides="guides"
      :objects-open="dataOpen && leftTab === 'objects'"
      :current-id="currentDataset"
      :unsaved="!definition.sysReportId"
      @select-dataset="selectDataset"
      @command="command"
      @panel="requestPanel"
      @format="afterEditing(openFormat)"
      @dataset="openDataset"
      @toggle="toggleView"
    >
      <template #document>
        <Button
          type="text"
          size="small"
          :aria-label="$t('designer.returnCenter')"
          :disabled="saving"
          :title="$t('designer.returnCenter')"
          @click="close"
        >
          <IconifyIcon icon="lucide:arrow-left" />
        </Button>
        <IconifyIcon icon="lucide:sheet" class="report-icon" />
        <strong class="report-name" :title="definition.reportName">{{
          definition.reportName || $t('designer.untitledReport')
        }}</strong>
        <span
          class="state"
          :class="{
            dirty: dirty || !definition.sysReportId,
            failed: saveFailed,
          }"
          role="status"
        >
          {{ saveState }}
        </span>
      </template>
      <template #actions>
        <div class="actions">
          <Button
            size="small"
            type="text"
            :title="$t('designer.settings')"
            :disabled="saving"
            :aria-label="$t('designer.settings')"
            @click="afterEditing(openSettings)"
          >
            <IconifyIcon icon="lucide:settings-2" />{{
              $t('designer.settings')
            }}
          </Button>
          <Button
            size="small"
            type="text"
            :title="
              contentIsMaximize
                ? $t('designer.exitFocusMode')
                : $t('designer.focusMode')
            "
            :aria-label="
              contentIsMaximize
                ? $t('designer.exitFocusMode')
                : $t('designer.focusMode')
            "
            @click="toggleFocus"
          >
            <IconifyIcon
              :icon="
                contentIsMaximize ? 'lucide:minimize-2' : 'lucide:maximize-2'
              "
            />
          </Button>
          <Button
            v-if="hasAccessByCodes(['Admin:Designer:SysReport:Preview'])"
            size="small"
            :disabled="loading || saving"
            @click="openPreview"
          >
            <IconifyIcon icon="lucide:eye" />{{ $t('designer.preview') }}
          </Button>
          <Button
            v-if="
              definition.sysReportId &&
              hasAccessByCodes('Admin:Designer:SysReport:Create') &&
              hasAccessByCodes('Admin:Designer:SysReport:Design')
            "
            size="small"
            type="text"
            :title="$t('designer.saveAs')"
            :aria-label="$t('designer.saveAs')"
            :disabled="loading || saving"
            @click="save(true)"
          >
            <IconifyIcon icon="lucide:save-all" />
          </Button>
          <Button
            size="small"
            type="primary"
            :loading="saving"
            :disabled="loading"
            :title="$t('designer.saveCtrlS')"
            @click="save()"
          >
            <IconifyIcon icon="lucide:save" />{{ $t('designer.save') }}
          </Button>
        </div>
      </template>
    </Toolbar>
    <Alert
      v-if="error"
      type="error"
      show-icon
      closable
      :message="issueText"
      @close="dismissIssue"
    >
      <template v-if="lastIssue" #action>
        <Button
          size="small"
          type="link"
          @click="afterEditing(() => lastIssue && revealIssue(lastIssue))"
        >
          {{ $t('designer.locateIssue') }}
        </Button>
      </template>
    </Alert>
    <p v-if="loading" role="status" class="loading">
      {{ $t('designer.loadingEditorAndFonts') }}
    </p>
    <template v-else>
      <div class="formula-bar" :inert="saving || openingPreview || !!creation">
        <template v-if="activeGeometry && currentObject">
          <strong class="object-summary">
            <IconifyIcon :icon="`lucide:${currentObject.icon}`" />
            {{ currentObject.label }}
          </strong>
          <span class="object-size">
            {{ $t('designer.anchor') }} {{ currentObject.location }} ·
            {{ activeGeometry.width.toFixed(2) }} ×
            {{ activeGeometry.height.toFixed(2) }} mm
          </span>
          <span v-if="moving" class="object-size">
            {{ $t('designer.offset') }} {{ moving.offsetX.toFixed(2) }} /
            {{ moving.offsetY.toFixed(2) }} mm
          </span>
          <small v-if="outsidePrint" class="outside-print">{{
            $t('designer.layerOutsidePrint')
          }}</small>
        </template>
        <template v-else>
          <span
            class="selection-address"
            role="textbox"
            :aria-label="$t('designer.goToCellOrRange')"
            :title="$t('designer.enterD7OrA1F20AndPress')"
            contenteditable="plaintext-only"
            spellcheck="false"
            @focus="selectAddress"
            @blur="resetAddress"
            @keydown.enter.stop.prevent="goToAddress"
            @keydown.esc.stop.prevent="
              ($event.currentTarget as HTMLElement).blur()
            "
          >
            {{ rangeAddress(selection) }}
          </span>
          <small v-if="guides && outsidePrint" class="outside-print">{{
            $t('designer.outsidePrintArea')
          }}</small>
          <Dropdown
            :trigger="['click']"
            :menu="{
              items: [
                { key: 'static', label: $t('designer.plainContent') },
                { key: 'data', label: $t('designer.dataBinding') },
                { key: 'expression', label: $t('designer.expression') },
                { key: 'sequence', label: $t('designer.rowNumber') },
              ],
              onClick: ({ key }) => chooseContent(String(key)),
            }"
            :disabled="!singleSelection || !!activeCell?.diagonal"
          >
            <Button
              size="small"
              type="text"
              :aria-label="$t('designer.selectSource')"
              class="content-type"
              :disabled="!singleSelection || !!activeCell?.diagonal"
              :title="
                !singleSelection
                  ? $t('designer.selectSingleCell')
                  : activeCell?.diagonal
                    ? $t('designer.clearDiagonal')
                    : (boundField?.code ?? $t('designer.switchSource'))
              "
            >
              {{ contentType }}<IconifyIcon icon="lucide:chevron-down" />
            </Button>
          </Dropdown>
          <Button
            type="text"
            size="small"
            class="fx"
            :aria-label="$t('designer.editExpression')"
            :title="$t('designer.editReportExpression')"
            @click="openExpression"
          >
            fx
          </Button>
          <Input
            :value="contentText"
            :aria-label="$t('designer.cellContent')"
            @focus="beginFormula"
            @blur="finishFormula"
            @keydown.enter="
              (event) =>
                !event.isComposing && host?.focus({ preventScroll: true })
            "
            @keydown.esc="cancelFormula"
            :readonly="
              !singleSelection ||
              !!activeCell?.binding ||
              !!activeCell?.expression ||
              !!activeCell?.diagonal
            "
            :title="
              contentType === $t('designer.plainContent')
                ? $t('designer.pressEnterOrLeaveTheFieldTo')
                : $t('designer.useTheFieldOrExpressionEditorTo')
            "
            @change="(e) => changeFormula(e.target.value ?? '')"
          />
          <Button
            v-if="activeCell?.binding"
            size="small"
            @click="openPanel('data')"
          >
            {{ $t('designer.replaceField') }}
          </Button>
          <Button
            v-if="activeCell?.binding"
            size="small"
            @click="replaceContent(selection, { type: 'clear-content' })"
          >
            {{ $t('designer.unbind') }}
          </Button>
        </template>
      </div>
      <div class="workspace" :inert="saving || openingPreview">
        <nav
          class="panel-rail"
          :aria-label="$t('designer.dataAndObjects')"
          v-if="!dataOpen"
        >
          <button
            v-for="key in ['data', 'objects'] as const"
            :key="key"
            type="button"
            :aria-label="
              key === 'data'
                ? $t('designer.dataPanel')
                : $t('designer.objectsPanel')
            "
            @click="switchLeft(key)"
          >
            <IconifyIcon
              :icon="key === 'data' ? 'lucide:database' : 'lucide:layers'"
            />
            <span>{{
              key === 'data' ? $t('designer.data') : $t('designer.objects')
            }}</span>
          </button>
        </nav>
        <aside v-show="dataOpen" class="data" :style="{ width: `${left}px` }">
          <div class="panel-title">
            <div
              class="side-tabs"
              role="group"
              :aria-label="$t('designer.resourcesPane')"
            >
              <button
                type="button"
                :aria-pressed="leftTab === 'data'"
                @click="leftTab = 'data'"
              >
                <IconifyIcon icon="lucide:database" />{{ $t('designer.data') }}
              </button>
              <button
                type="button"
                :aria-pressed="leftTab === 'objects'"
                @click="leftTab = 'objects'"
              >
                <IconifyIcon icon="lucide:layers" />{{ $t('designer.objects') }}
              </button>
            </div>
            <Button
              type="text"
              size="small"
              :aria-label="$t('designer.collapseDataPanel')"
              @click="dataOpen = false"
            >
              <IconifyIcon icon="lucide:panel-left-close" />
            </Button>
          </div>
          <ObjectTree
            v-show="leftTab === 'objects'"
            :items="objects"
            :selected="currentObject?.id"
            @pick="pickObject"
            @context="(event, item) => objectContext(event, item.id)"
          />
          <div v-show="leftTab === 'data'" :inert="!!creation">
            <DataPanel
              ref="dataPanel"
              :definition="definition"
              :current-id="currentDataset"
              @select="selectDataset"
              :providers="providers"
              :providers-loading="providersLoading"
              :providers-error="providersError"
              @bind="bind"
              @batch="openBatch"
              @locate="(target) => locate({ data: target })"
              @prepare="grid?.finishEditing()"
              @reload="reloadProviders"
              @change="
                (datasets) => {
                  definition.datasets = datasets;
                  commit();
                }
              "
            />
          </div>
        </aside>
        <div
          v-if="dataOpen"
          role="separator"
          aria-orientation="vertical"
          tabindex="0"
          class="splitter"
          :aria-label="$t('designer.resizeDataPanel')"
          :aria-valuenow="left"
          aria-valuemin="200"
          aria-valuemax="360"
          @pointerdown.prevent="startResize($event, 'data')"
          @keydown.left.prevent="setWidth('data', left - 10)"
          @keydown.right.prevent="setWidth('data', left + 10)"
        ></div>
        <main>
          <DetailOverlay
            v-if="
              detail &&
              canvas &&
              !preview &&
              !saving &&
              !openingPreview &&
              !batch
            "
            :key="detail.region.id"
            :canvas="canvas"
            :edit="detail"
            :geometry="geometry"
            :sheet="sheet"
            :info="diagnostics"
            :zoom="zoom"
            :revision="undoVersion"
            :labels="labels"
            @change="applyDetail"
            @close="finishDetail"
            @clear-drop="dropStyle = undefined"
            @history="(isRedo) => afterEditing(isRedo ? redo : undo)"
            @more="editDetail(detail.region.id)"
          />
          <div
            ref="canvas"
            class="canvas-area"
            @pointerdown.capture="creationHit"
            @contextmenu.capture="
              (event) => {
                if (creation) {
                  event.preventDefault();
                  event.stopPropagation();
                }
              }
            "
            @dragleave="dropStyle = undefined"
            @dragover="(event) => !creation && dragOver(event)"
            @drop="(event) => !creation && drop(event)"
          >
            <div
              class="scaled"
              :style="{
                width: `${10000 / zoom}%`,
                height: `${10000 / zoom}%`,
                transform: `scale(${zoom / 100})`,
              }"
            >
              <div ref="host" class="grid-host" :inert="!!creation"></div>
              <div class="overlay">
                <div
                  v-if="ghost"
                  class="ghost"
                  :style="position(ghost.id)"
                  aria-hidden="true"
                >
                  {{ creationTitle }}
                </div>
                <div
                  v-if="dropStyle"
                  class="drop-target"
                  :style="dropStyle"
                ></div>
                <div
                  v-for="region in sheet.regions"
                  :key="region.id"
                  class="region"
                  :class="{
                    selected:
                      objectTarget?.id === region.id ||
                      linkSource === region.id,
                  }"
                  :data-kind="region.type"
                  :style="position(region.id)"
                >
                  <button
                    type="button"
                    :title="`${rangeAddress(region)} · ${
                      definition.datasets.find(
                        (ds) => ds.sysReportDatasetId === region.datasetId,
                      )?.datasetName ?? ''
                    }`"
                    v-show="detail?.region.id !== region.id"
                    @click.stop="
                      afterEditing(() => {
                        beginDetail(region.id);
                        void selectRegion(region.id);
                      })
                    "
                  >
                    {{ regionLabels[region.type] }}
                  </button>
                </div>
                <div
                  v-for="layer in sheet.layers"
                  :key="layer.id"
                  class="layer"
                  :data-layer="layer.id"
                  :class="{
                    selected:
                      layer.id === selectedLayer || layer.id === linkSource,
                  }"
                  :style="{ ...position(layer.id), zIndex: layer.zIndex + 10 }"
                  tabindex="0"
                  :aria-label="layerNames.get(layer.id)"
                  :title="layerNames.get(layer.id)"
                  @keydown="nudge($event, layer)"
                  @focus="!creation && revealLayer(layer.id)"
                  @pointerdown="startDrag($event, layer)"
                  @dblclick.stop="revealLayer(layer.id, true)"
                  @contextmenu.prevent.stop="objectContext($event, layer.id)"
                >
                  <LayerPlaceholder
                    :layer="layer"
                    :datasets="definition.datasets"
                    :image="layer.fileId ? images[layer.fileId] : undefined"
                  />
                  <button
                    v-if="layer.id === selectedLayer"
                    :aria-label="$t('designer.resizeLayer')"
                    class="resize"
                    @pointerdown.stop="startDrag($event, layer, true)"
                  ></button>
                </div>
              </div>
            </div>
            <ObjectToolbar
              v-if="
                layerBox &&
                selectedLayer &&
                currentObject &&
                !creation &&
                !moving &&
                !pageSection
              "
              :top="(layerBox.top * zoom) / 100"
              :bottom="((layerBox.top + layerBox.height) * zoom) / 100"
              :left="(layerBox.left * zoom) / 100"
              :can-up="layerOrder.at(-1)?.id !== selectedLayer"
              :can-down="layerOrder[0]?.id !== selectedLayer"
              @edit="revealLayer(selectedLayer, true)"
              @arrange="(move) => selectedLayer && arrange(selectedLayer, move)"
              @more="(event) => currentObject && showMenu(event, currentObject)"
            />
          </div>
          <SheetTabs
            :sheets="definition.sheets"
            :selected="sheet.sysReportSheetId"
            @select="(id) => afterEditing(() => switchSheet(id))"
            @add="afterEditing(addSheet)"
            @copy="afterEditing(copySheet)"
            @remove="afterEditing(removeSheet)"
            @move="(delta) => afterEditing(() => moveSheet(delta))"
            @reorder="(from, to) => afterEditing(() => reorder(from, to))"
            @rename="(id, name) => afterEditing(() => renameSheet(id, name))"
          >
            <span class="paper-status">
              {{ address(selection.startRow, selection.startColumn) }} ·
              {{ sheet.print.paper }}
              {{
                sheet.print.width > sheet.print.height
                  ? $t('designer.landscape')
                  : $t('designer.portrait')
              }}
            </span>
            <Button
              type="text"
              size="small"
              class="print-status"
              :class="{ warning: diagnostics.warning }"
              :title="$t('designer.diagnosticStatus', [diagnostics.status])"
              :aria-label="$t('designer.openPrintDiagnostics')"
              @click="showDiagnostics"
            >
              <IconifyIcon
                v-if="diagnostics.warning"
                icon="lucide:triangle-alert"
              />
              {{ diagnostics.status }}
            </Button>
            <div class="zoom-buttons">
              <Button
                size="small"
                type="text"
                :title="$t('designer.zoomOut')"
                :aria-label="$t('designer.zoomOut')"
                :disabled="zoom === 50"
                @click="changeZoom(-1)"
              >
                −
              </Button>
              <Button
                size="small"
                type="text"
                :title="$t('designer.resetToActualSize')"
                :aria-label="$t('designer.resetToActualSize')"
                @click="zoom = 100"
              >
                {{ zoom }}%
              </Button>
              <Button
                size="small"
                type="text"
                :title="$t('designer.zoomIn')"
                :aria-label="$t('designer.zoomIn')"
                :disabled="zoom === 200"
                @click="changeZoom(1)"
              >
                ＋
              </Button>
            </div>
          </SheetTabs>
        </main>
        <div
          v-if="inspectorOpen"
          role="separator"
          aria-orientation="vertical"
          tabindex="0"
          class="splitter"
          :aria-label="$t('designer.resizePropertiesPanel')"
          :aria-valuenow="right"
          aria-valuemin="260"
          aria-valuemax="420"
          @pointerdown.prevent="startResize($event, 'inspector')"
          @keydown.left.prevent="setWidth('inspector', right + 10)"
          @keydown.right.prevent="setWidth('inspector', right - 10)"
        ></div>
        <aside
          v-show="inspectorOpen"
          class="inspector"
          :style="{ width: `${right}px` }"
        >
          <div class="panel-title">
            <Button
              v-if="pageSection"
              size="small"
              type="text"
              :aria-label="$t('designer.returnToObject')"
              @click="afterEditing(() => (pageSection = undefined))"
            >
              <IconifyIcon icon="lucide:arrow-left" />
            </Button>
            <strong>{{ inspectorTitle }}</strong>
            <Button
              type="text"
              size="small"
              :aria-label="
                creation
                  ? $t('designer.cancelCreation')
                  : $t('designer.collapsePropertiesPanel')
              "
              @click="creation ? cancelCreation() : (inspectorOpen = false)"
            >
              <IconifyIcon
                :icon="creation ? 'lucide:x' : 'lucide:panel-right-close'"
              />
            </Button>
          </div>
          <div
            v-if="
              creation &&
              !(
                creation.kind === 'links' &&
                creation.value.linkType === 'DATASET_RELATION'
              )
            "
            class="insert-info"
          >
            {{
              creation.kind === 'links'
                ? $t('designer.source')
                : $t('designer.insertPosition')
            }}
            ·
            {{
              draftLayer
                ? address(draftLayer.anchorRow, draftLayer.anchorColumn)
                : draftRegion
                  ? rangeAddress(draftRegion)
                  : (currentObject?.label ?? rangeAddress(selection))
            }}
          </div>
          <Properties
            ref="properties"
            :revision="undoVersion"
            :definition="definition"
            :sheet="sheet"
            :selection="selection"
            :target="objectTarget"
            :page="pageSection"
            :creation="creation"
            :completions="completions"
            @edit-detail="editDetail"
            @retain-selection="(range) => grid?.reveal(range)"
            @change="applyProperties"
            @command="command"
            @bind="openPanel('data')"
            @format="openFormat"
            @remove="currentObject && removeObject(currentObject)"
            @arrange="(move) => selectedLayer && arrange(selectedLayer, move)"
            @interaction="editLink"
          >
            <template #diagnostics>
              <PrintDiagnostics
                :sheet="sheet"
                :definition="definition"
                :info="diagnostics"
                @locate="locatePrint"
                @fix="confirmFix"
              />
            </template>
          </Properties>
          <div v-if="creation" class="insert-actions">
            <Button :disabled="submitting" @click="cancelCreation">
              {{ $t('designer.cancel') }}
            </Button>
            <Button
              type="primary"
              :loading="submitting"
              :disabled="properties?.uploading"
              @click="confirmCreation"
            >
              {{
                creation.kind === 'links'
                  ? $t('designer.confirmAdd')
                  : creation.kind === 'regions'
                    ? $t('designer.insertRegion')
                    : creation.value.type === 'CHART'
                      ? $t('designer.insertChart')
                      : $t('designer.confirmInsert')
              }}
            </Button>
          </div>
        </aside>
      </div>
    </template>
    <Modal
      :open="deciding"
      :title="$t('designer.pendingObject')"
      :closable="false"
      @cancel="decide('cancel')"
    >
      {{ $t('designer.pendingObjectHint', [creationTitle]) }}
      <template #footer>
        <Button @click="decide('cancel')">
          {{ $t('designer.keepEditing') }}
        </Button>
        <Button danger @click="decide('discard')">
          {{ $t('designer.discardChanges') }}
        </Button>
        <Button type="primary" @click="decide('finish')">
          {{ $t('designer.finishInsert') }}
        </Button>
      </template>
    </Modal>
    <ContextMenu
      v-if="objectMenu"
      :x="objectMenu.x"
      :y="objectMenu.y"
      :items="objectMenuItems"
      @choose="objectAction"
      @close="objectMenu = undefined"
    />
    <ContextMenu
      v-if="context"
      :x="context.x"
      :y="context.y"
      :items="contextItems"
      @choose="contextAction"
      @close="context = undefined"
    />
    <Modal
      :open="closing"
      :title="$t('designer.unsavedReport')"
      :closable="false"
      @cancel="finishClose(false)"
    >
      {{ $t('designer.saveYourDesignBeforeGoingBack') }}
      <template #footer>
        <Button @click="finishClose(false)">
          {{ $t('designer.keepEditingLabel') }}
        </Button>
        <Button danger @click="finishClose(true)">
          {{ $t('designer.discardEdits') }}
        </Button>
        <Button type="primary" @click="saveBeforeClose">
          {{ $t('designer.saveAndReturn') }}
        </Button>
      </template>
    </Modal>
    <SettingsModal><SettingsForm /></SettingsModal>
    <Modal
      v-model:open="expressionOpen"
      :title="$t('designer.reportExpression')"
      :width="620"
      destroy-on-close
      @ok="saveExpression"
    >
      <Expression
        v-model="expressionDraft"
        :completions="completions"
        :references="
          sheet.cells.map((c) => ({
            label: address(c.row, c.column),
            value: `cells['${c.id}']`,
          }))
        "
      />
      <p class="dialog-hint">
        {{ $t('designer.theServerEvaluatesExpressionsFieldsAndFunctions') }}
      </p>
    </Modal>
    <FormatEditor
      :open="!!formatTarget"
      :format="formatTarget?.format ?? ''"
      :sample-value="formatTarget?.sampleValue ?? ''"
      :sample-type="formatTarget?.sampleType ?? 'TEXT'"
      @close="formatTarget = undefined"
      @apply="applyFormat"
    />
    <NumberModal><NumberForm /></NumberModal>
  </section>
</template>
<style scoped>
.side-tabs,
.side-tabs button,
.object-summary,
.panel-rail button,
.insert-actions {
  display: flex;
  align-items: center;
  gap: 6px;
}
.side-tabs {
  align-self: stretch;
}
.side-tabs button {
  padding: 0 8px;
  border-bottom: 2px solid transparent;
}
.side-tabs :deep(svg),
.object-summary :deep(svg),
.content-type :deep(svg) {
  width: 14px;
  height: 14px;
}
.side-tabs button[aria-pressed='true'] {
  border-color: currentColor;
  color: hsl(var(--primary));
  font-weight: 600;
}
.panel-rail button {
  flex-direction: column;
  margin: 4px 0;
  height: auto;
}
.object-summary,
.object-size,
.insert-info {
  font-size: 12px;
  padding: 0 12px;
  border-right: 1px solid hsl(var(--border));
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.object-size {
  font-variant-numeric: tabular-nums;
}
.insert-info {
  padding: 8px 12px 0;
  color: hsl(var(--muted-foreground));
}
.insert-actions {
  flex-shrink: 0;
  border-top: 1px solid hsl(var(--border));
  padding: 10px;
  justify-content: flex-end;
}
.ghost {
  position: absolute;
  border: 2px dashed #2563eb;
  background: #2563eb10;
  color: #1d4ed8;
  display: grid;
  place-items: center;
  font-size: 12px;
  z-index: 999;
  overflow: hidden;
}
.region.selected {
  outline: 2px solid #2563eb;
}
.side-tabs button:focus-visible,
.panel-rail button:focus-visible {
  outline: 2px solid hsl(var(--primary));
}

.report-editor {
  height: 100%;
  min-height: 0;
  min-width: 0;
  display: flex;
  flex-direction: column;
  background: hsl(var(--background, 0 0% 100%));
  border: 1px solid hsl(var(--border, 220 13% 91%));
  border-radius: 5px;
  overflow: hidden;
}
.report-icon {
  color: hsl(var(--primary, 212 100% 45%));
}
.report-name {
  font-size: 13px;
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  min-width: 0;
}
.state {
  flex-shrink: 0;
  font-size: 11px;
  color: hsl(var(--muted-foreground, 240 3.8% 46.1%));
  white-space: nowrap;
}
.actions {
  display: flex;
  gap: 6px;
  margin-left: auto;
  align-items: center;
  flex-shrink: 0;
}
.formula-bar {
  display: flex;
  align-items: center;
  height: 32px;
  min-height: 32px;
  border-bottom: 1px solid hsl(var(--border, 220 13% 91%));
  background: hsl(var(--background, 0 0% 100%));
}
:global(body:has(.report-editor.focused) .fixed.right-0.z-100.top-1\/2) {
  display: none;
}
.outside-print {
  color: #b45309;
  white-space: nowrap;
}
.selection-address:focus {
  outline: 1px solid hsl(var(--primary));
  outline-offset: -1px;
}
.selection-address {
  overflow: hidden;
  white-space: nowrap;
  line-height: 26px;
  cursor: text;
  width: 110px;
  flex-shrink: 0;
  padding: 0 10px;
  font-size: 12px;
  text-align: center;
  border-right: 1px solid hsl(var(--border, 220 13% 91%));
  font-variant-numeric: tabular-nums;
}
.content-type {
  white-space: nowrap;
  flex-shrink: 0;
  font-size: 11px;
  padding: 0 8px;
  color: hsl(var(--muted-foreground, 240 3.8% 46.1%));
}
.fx {
  flex-shrink: 0;
  font-family: Georgia, serif;
  font-style: italic;
  font-size: 16px;
}
.formula-bar :deep(input) {
  border: 0;
  box-shadow: none;
  height: 24px;
  font-size: 12px;
  min-width: 0;
}
.workspace {
  display: flex;
  flex: 1;
  min-height: 0;
  min-width: 0;
  overflow: hidden;
}
.panel-rail {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 5px;
  padding: 7px 2px;
  width: 34px;
  flex-shrink: 0;
  background: hsl(var(--muted, 240 4.8% 95.9%));
  border-right: 1px solid hsl(var(--border, 220 13% 91%));
}
.panel-rail button {
  width: 28px;
  height: auto;
  padding: 5px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.panel-rail :deep(svg) {
  width: 16px;
  height: 16px;
}
.panel-rail span {
  font-size: 10px;
  color: hsl(var(--muted-foreground, 240 3.8% 46.1%));
}
.active {
  background: hsl(var(--accent, 240 5% 96%));
  color: hsl(var(--primary, 212 100% 45%));
}
.data .panel-title {
  position: sticky;
  top: 0;
  z-index: 2;
  background: hsl(var(--background));
}
.data {
  width: 240px;
  flex-shrink: 0;
  overflow: auto;
  border-right: 1px solid hsl(var(--border, 220 13% 91%));
}
.inspector {
  display: flex;
  flex-direction: column;
  width: 320px;
  flex-shrink: 0;
  overflow: hidden;
  border-left: 1px solid hsl(var(--border, 220 13% 91%));
}
.panel-title {
  display: flex;
  height: 38px;
  flex-shrink: 0;
  padding: 0 10px;
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
  border-bottom: 1px solid hsl(var(--border, 220 13% 91%));
}
main {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
}
.canvas-area {
  position: relative;
  flex: 1;
  min-height: 200px;
  overflow: hidden;
}
.scaled {
  position: absolute;
  top: 0;
  left: 0;
  transform-origin: top left;
}
.splitter {
  width: 4px;
  flex: none;
  cursor: col-resize;
  touch-action: none;
  background: hsl(var(--muted));
}
.splitter:hover,
.splitter:focus-visible {
  background: hsl(var(--primary));
}
.state {
  font-size: 12px;
  display: inline-flex;
  align-items: center;
  gap: 5px;
}
.state::before {
  content: '';
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #16a34a;
}
.state.dirty::before {
  background: #d97706;
}
.state.failed::before {
  background: #dc2626;
}
.print-status {
  font-size: 12px;
}
.print-status.warning {
  color: #a35407;
}
html.dark .print-status.warning {
  color: #fbbf24;
}
.zoom-buttons {
  display: flex;
  align-items: center;
  gap: 1px;
  flex-shrink: 0;
}
.paper-status {
  color: hsl(var(--muted-foreground));
  white-space: nowrap;
  font-size: 12px;
}
.grid-host {
  width: 100%;
  height: 100%;
  position: absolute;
  inset: 0;
}
.overlay {
  /* 与网格捕获层同级并随 DOM 后绘制，保留更上层的行列调节器及输入框。 */
  z-index: 10;
  position: absolute;
  inset: 0;
  pointer-events: none;
  overflow: hidden;
}
.drop-target {
  position: absolute;
  z-index: 999;
  border: 2px solid hsl(var(--primary));
  background: hsl(var(--primary) / 12%);
}
.region {
  position: absolute;
  border: 1px dashed #2563eb;
  background: #2563eb05;
  pointer-events: none;
}
.region[data-kind='GROUP'] {
  border: 1px dashed #a16207;
}
.region[data-kind='CROSSTAB'] {
  border: 2px dotted #7c3aed;
}
.region button {
  pointer-events: auto;
  cursor: pointer;
  padding: 0 3px;
  border: 0;
  position: absolute;
  right: 0;
  top: 0;
  font-size: 10px;
  color: #2563eb;
  background: #eff6ff;
}
.layer {
  container-type: size;
  position: absolute;
  pointer-events: auto;
  cursor: move;
  border: 1px solid #94a3b8;
  background: #ffffffdd;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: #475569;
  touch-action: none;
}
.layer.selected {
  outline: 2px solid #2563eb;
}
.layer :deep(img) {
  width: 100%;
  height: 100%;
  pointer-events: none;
}
.resize {
  position: absolute;
  right: -4px;
  bottom: -4px;
  width: 9px;
  height: 9px;
  background: #2563eb;
  cursor: nwse-resize;
  pointer-events: auto;
  touch-action: none;
}

.dialog-hint {
  color: hsl(var(--muted-foreground, 240 3.8% 46.1%));
  font-size: 12px;
  margin-top: 10px;
}
.loading {
  padding: 40px;
  text-align: center;
}
@media (max-width: 700px) {
  .state {
    display: none;
  }
  .editor-header {
    gap: 5px;
    padding-right: 6px;
  }
  .actions {
    gap: 3px;
  }
  .data {
    width: 210px;
  }
  .inspector {
    width: 240px;
  }
}
</style>
