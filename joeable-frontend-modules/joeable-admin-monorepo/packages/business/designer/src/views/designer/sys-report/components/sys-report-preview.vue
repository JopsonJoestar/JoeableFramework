<script setup lang="ts">
import type {
  ExpandedReport,
  PageLayout,
  ReportDefinition,
  ReportDraftPreviewResult,
  ReportRunResult,
  RuntimeParameter,
} from '../../../../api/designer/sys-report/model';
import type { PrintFinding } from '../engine/print-diagnostics';

import {
  computed,
  createApp,
  Fragment,
  h,
  nextTick,
  onBeforeUnmount,
  onMounted,
  ref,
  useId,
  watch,
} from 'vue';

import { IconifyIcon } from '@vben/icons';
import { downloadFileFromBlob } from '@vben/utils';

import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import {
  Alert,
  Button,
  InputNumber,
  Popover,
  Select,
  Slider,
} from 'antdv-next';

import {
  doExportPdf,
  doGetById,
  doInteraction,
  doPreviewDraft,
  doPrint,
  doPrintAvailable,
  doRun,
  doUploadImage,
} from '../../../../api/designer/sys-report';
import { extractRequestErrorMessage } from '../../../../api/designer/sys-report/sys-report-error';
import {
  fontsCss,
  fontVersions,
  loadFonts,
  loadImages,
  loadPrintFonts,
} from '../engine/assets';
import { chartImages } from '../engine/charts';
import { address, PX_PER_MM } from '../engine/grid';
import { paginate, paginatePages } from '../engine/layout';
import { paperTitle } from '../engine/paper';
import {
  missingParameter,
  parameterDefaults,
  validateParameters,
} from '../engine/parameters';
import { diagnosePrint, mm, percent } from '../engine/print-diagnostics';
import { cellRange } from '../engine/print-width';
import { requiredValue } from '../engine/required-value';
import ReportPage from './sys-report-page.vue';
import ParameterForm from './sys-report-parameter-form.vue';
import SilentPrint from './sys-report-silent-print.vue';
const props = defineProps<{
  definition: ReportDefinition;
  initialParameters?: Record<string, unknown>;
  standalone?: boolean;
  designer?: boolean;
  draft?: boolean;
  snapshot?: ReportRunResult;
  parameterDefinitions?: RuntimeParameter[];
  runtimeLoading?: boolean;
  runtimeError?: string;
  initialSheetId?: string;
}>();
const emit = defineEmits<{
  validated: [];
  diagnose: [sheetId: string, item?: PrintFinding, uncertain?: boolean];
  close: [];
  locate: [reason: unknown];
  thumbnail: [fileId: string];
  query: [parameters: Record<string, unknown>];
  drill: [runId: string, sheetId?: string];
}>();
const current = ref(props.definition);
const controlId = useId();
const { hasPermission: hasAccessByCodes } = useSysRights();
function outputAllowed(action: 'EXPORT' | 'PRINT') {
  if (props.draft) return false;
  const actions = props.snapshot?.allowedActions;
  if (actions !== null && actions !== undefined)
    return actions.includes(action);
  return hasAccessByCodes([
    action === 'PRINT'
      ? 'Admin:Designer:SysReport:Print'
      : 'Admin:Designer:SysReport:ExportPdf',
  ]);
}
const rendering = ref(false);
const validating = ref(false);
const busy = computed(
  () => rendering.value || validating.value || !!props.runtimeLoading,
);
const error = ref('');
const report = ref<ReportDraftPreviewResult>();
const draftPages = ref<PageLayout['pages']>();
const locationError = ref<unknown>();
const layout = ref<PageLayout>();
const images = ref<Record<string, string>>({});
const parameters = ref<Record<string, Record<string, unknown>>>({});
const zoom = ref(100);
const pageIndex = ref(0);
const pageInput = ref<null | number>(1);
const moreOpen = ref(false);
const silentAvailable = ref(false);
const printOptionsOpen = ref(false);
onMounted(async () => {
  if (outputAllowed('PRINT')) {
    silentAvailable.value = await doPrintAvailable().catch(() => false);
  }
});
const paramsOpen = ref(true);
const scroller = ref<HTMLElement>();
const exporting = ref(false);
let disposed = false;
let generation = 0;
const runtimeValues = ref<Record<string, unknown>>({});
const parameterForm = ref<InstanceType<typeof ParameterForm>>();
const runtimeDefinitions = computed(() => {
  const fields =
    props.snapshot?.parameterDefinitions ?? props.parameterDefinitions ?? [];
  return props.snapshot?.allowedActions
    ? fields.map((field) => ({ ...field, queryVisible: false }))
    : fields;
});
const frames = new Map<HTMLIFrameElement, () => void>();
const entries = computed(() => {
  const list = draftPages.value ?? layout.value?.pages ?? [];
  const numbers = new Map<string, number>();
  const totals = new Map<string, number>();
  for (const page of list)
    totals.set(page.sheetId, (totals.get(page.sheetId) ?? 0) + 1);
  return list.map((page) => {
    const number = (numbers.get(page.sheetId) ?? 0) + 1;
    numbers.set(page.sheetId, number);
    return { page, number, total: totals.get(page.sheetId) ?? 1 };
  });
});
const clipped = ref(new Set<string>());
const pageWarning = computed(() => {
  const page = active.value?.page;
  const sheet = activeSheet.value;
  if (!page || !sheet) return '';
  if (page.items.length === 0 && !sheet.print.backgroundFileId)
    return $t('designer.thisPageIsEmptyCheckThePrint');
  if (clipped.value.size === 0) return '';
  const positions = new Set(
    page.items
      .map((item) => item.elementId)
      .filter((id) => clipped.value.has(id)),
  );
  const labels = sheet.cells
    .filter((c) => positions.has(c.id))
    .map((c) => address(c.row, c.column));
  return labels.length > 0
    ? $t('designer.clipSuggestion', [
        labels.slice(0, 4).join('、') +
          (labels.length > 4 ? $t('designer.andOthers') : ''),
      ])
    : '';
});
const active = computed(() => entries.value[pageIndex.value]);
const activeSheet = computed(() =>
  report.value?.sheets.find(
    (sheet) => sheet.sysReportSheetId === active.value?.page.sheetId,
  ),
);
const previewDiagnostic = computed(() => {
  // 业务独立预览和列表预览没有编辑上下文。
  if (
    !props.initialSheetId ||
    props.standalone ||
    !activeSheet.value ||
    !active.value
  )
    return undefined;
  const sheet = activeSheet.value;
  const id = sheet.sysReportSheetId;
  const source = props.definition.sheets.find((s) => s.sysReportSheetId === id);
  const range = report.value?.pagination?.[id]?.range;
  if (!source || !range) return undefined;
  const design = diagnosePrint(source);
  let width = 0;
  for (let i = range.startColumn; i <= range.endColumn; i++)
    width += sheet.columnWidths[i] ?? 22;
  const scale = active.value.page.scale;
  const different =
    Math.abs(width - design.total) > 0.01 ||
    Math.abs(scale - design.scale) > 0.00001;
  const clippedId = active.value.page.items.find((x) =>
    clipped.value.has(x.elementId),
  )?.elementId;
  if (!different && !design.warning && !clippedId) return undefined;
  const original =
    clippedId &&
    source.cells.find(
      (c) => clippedId === c.id || clippedId.startsWith(`${c.id}:`),
    );
  const item = original
    ? {
        title: $t('designer.contentMayBeClipped'),
        reason: $t('designer.adjustColumnWidthsOrRowHeights'),
        range: cellRange(original.row, original.column),
      }
    : undefined;
  const cause = different
    ? $t('designer.theExpandedLayoutDiffersFromTheEstimate')
    : design.findings
        .slice(0, 2)
        .map((f) => `${f.title} ${f.reason}`)
        .join(' · ');
  return {
    id,
    item,
    different,
    text: $t('designer.actualScale', [
      mm(design.total),
      percent(design.scale),
      mm(width),
      percent(scale),
      cause ? ` · ${cause}` : '',
    ]),
  };
});
const sheetOptions = computed(
  () =>
    report.value?.sheets.map((sheet) => ({
      value: sheet.sysReportSheetId,
      label: sheet.sheetName,
    })) ?? [],
);
watch([pageIndex, () => entries.value.length], () => {
  pageInput.value = pageIndex.value + 1;
});
function goPage(index: number) {
  pageIndex.value = Math.max(
    0,
    Math.min(entries.value.length - 1, Math.trunc(index)),
  );
  pageInput.value = pageIndex.value + 1;
  scroller.value?.scrollTo(0, 0);
}
function jump() {
  goPage(
    Number.isFinite(pageInput.value) && pageInput.value !== null
      ? pageInput.value - 1
      : pageIndex.value,
  );
}
function goSheet(id: string) {
  const index = entries.value.findIndex((entry) => entry.page.sheetId === id);
  if (index !== -1) goPage(index);
}
const fit = ref<'page' | 'width'>();
function fitPaper(mode: 'page' | 'width') {
  fit.value = mode;
  const box = scroller.value;
  const paper = active.value?.page;
  if (!box || !paper) return;
  const width = (box.clientWidth - 36) / (paper.width * PX_PER_MM);
  const height = (box.clientHeight - 36) / (paper.height * PX_PER_MM);
  zoom.value = Math.max(
    1,
    Math.floor(100 * (mode === 'width' ? width : Math.min(width, height))),
  );
}
watch(
  [scroller, active],
  ([el], _, cleanup) => {
    if (!el) return;
    const observer = new ResizeObserver(() => {
      if (fit.value) fitPaper(fit.value);
    });
    observer.observe(el);
    cleanup(() => observer.disconnect());
  },
  { flush: 'post' },
);
function setZoom(value: unknown) {
  fit.value = undefined;
  if (value !== null && value !== undefined && Number.isFinite(Number(value)))
    zoom.value = Math.max(25, Math.min(150, Number(value)));
}
function removeFrame(frame: HTMLIFrameElement) {
  frames.get(frame)?.();
  frames.delete(frame);
  frame.remove();
}
// 预览与完整输出共用同一个页面组件，输出范围不依赖当前屏幕 DOM。
function renderOutput(doc: Document, indexes: number[]) {
  const result = report.value;
  if (!result) throw new Error($t('designer.runTheReportFirst'));
  const host = doc.createElement('div');
  const app = createApp({
    render: () =>
      h(
        Fragment,
        indexes.map((index) => {
          const entry = entries.value[index];
          if (!entry) throw new Error($t('designer.outputPageMissing'));
          return h(ReportPage, {
            ...entry,
            report: result,
            images: images.value,
            style: { page: `report${index}` },
          });
        }),
      ),
  });
  app.mount(host);
  return { host, dispose: () => app.unmount() };
}
watch(
  () => props.definition,
  (value) => {
    current.value = value;
  },
);
const temporaryParameters = ref(new Set<string>());
const parameterArea = ref<HTMLElement>();
function defaults() {
  temporaryParameters.value.clear();
  paramsOpen.value = true;
  parameters.value = Object.fromEntries(
    current.value.datasets.map((ds) => [
      ds.sysReportDatasetId,
      Object.fromEntries(
        ds.params.map((p) => [
          p.paramCode,
          Object.hasOwn(
            props.initialParameters ?? {},
            `${ds.datasetCode}.${p.paramCode}`,
          )
            ? requiredValue(props.initialParameters)[
                `${ds.datasetCode}.${p.paramCode}`
              ]
            : (p.defaultValue ?? null),
        ]),
      ),
    ]),
  );
}
const params = computed(() =>
  current.value.datasets.flatMap((ds) =>
    ds.params
      .filter(
        (p) =>
          p.queryVisible ||
          temporaryParameters.value.has(p.sysReportDatasetParamId),
      )
      .map((p) => ({ dataset: ds, ...p, queryVisible: true })),
  ),
);
function clearOutput() {
  layout.value = undefined;
  draftPages.value = undefined;
  locationError.value = undefined;
  report.value = undefined;
  images.value = {};
}
async function renderReport(
  result: ExpandedReport | ReportDraftPreviewResult,
  request: number,
) {
  await loadFonts(result.sheets);
  const loaded = await loadImages(
    'sysReportId' in result
      ? result.sysReportId
      : (current.value.sysReportId ?? ''),
    result.sheets.flatMap((s) => [
      s.print.backgroundFileId ?? '',
      ...s.layers.map((l) => l.fileId ?? ''),
    ]),
    'runId' in result ? result.runId : undefined,
  );
  if (disposed || request !== generation) return;
  const charts = chartImages(result);
  const overflow = new Set<string>();
  const resultLayout =
    'runId' in result && !props.draft
      ? paginate(result, charts, undefined, overflow)
      : undefined;
  if (resultLayout) resultLayout.fontVersions = fontVersions(result.sheets);
  else
    draftPages.value = paginatePages(result, charts, undefined, true, overflow);
  clipped.value = overflow;
  if (disposed || request !== generation) return;
  images.value = loaded;
  report.value = result;
  layout.value = resultLayout;
  goPage(0);
  if (props.initialSheetId) goSheet(props.initialSheetId);
}
async function loadSnapshot(value: ReportRunResult) {
  const request = ++generation;
  rendering.value = true;
  error.value = '';
  clearOutput();
  current.value = value.definition;
  parameters.value = value.parameters;
  runtimeValues.value = parameterDefaults(
    value.parameterDefinitions,
    Object.assign({}, ...Object.values(value.parameters)),
  );
  try {
    await renderReport(value.report, request);
  } catch (error_) {
    if (!disposed && request === generation) {
      clearOutput();
      error.value = extractRequestErrorMessage(
        error_,
        $t('designer.reportPaginationFailed'),
      );
    }
  } finally {
    if (!disposed && request === generation) rendering.value = false;
  }
}
async function runById() {
  const request = ++generation;
  moreOpen.value = false;
  rendering.value = true;
  error.value = '';
  clearOutput();
  try {
    const reportId = current.value.sysReportId;
    if (!props.draft && !reportId)
      throw new Error($t('designer.saveTheTemplateFirst'));
    if (props.designer && !props.standalone) {
      let first: string | undefined;
      for (const ds of current.value.datasets) {
        for (const p of ds.params) {
          if (
            !p.required ||
            !missingParameter(
              parameters.value[ds.sysReportDatasetId]?.[p.paramCode],
            )
          )
            continue;
          first ??= p.sysReportDatasetParamId;
          if (!p.queryVisible)
            temporaryParameters.value.add(p.sysReportDatasetParamId);
        }
      }
      if (first) {
        paramsOpen.value = true;
        await nextTick();
        if (disposed || request !== generation) return;
        parameterForm.value?.focusParameter?.(
          params.value.findIndex((p) => p.sysReportDatasetParamId === first),
        );
        return;
      }
    }
    for (const dataset of current.value.datasets)
      validateParameters(
        dataset.params,
        parameters.value[dataset.sysReportDatasetId] ?? {},
      );
    const result = props.draft
      ? await doPreviewDraft(current.value, parameters.value)
      : await doRun(
          requiredValue(reportId),
          current.value.version,
          parameters.value,
        );
    if (disposed || request !== generation) return;
    await renderReport(result, request);
    if (!disposed && request === generation) emit('validated');
    return 'runId' in result ? result : undefined;
  } catch (error_) {
    if (!disposed && request === generation) {
      clearOutput();
      paramsOpen.value = true;
      if (
        props.draft &&
        error_ &&
        typeof error_ === 'object' &&
        'data' in error_ &&
        error_.data
      )
        locationError.value = error_;
      error.value = extractRequestErrorMessage(
        error_,
        $t('designer.reportRunFailed'),
      );
    }
  } finally {
    if (!disposed && request === generation) rendering.value = false;
  }
}
async function run() {
  if (busy.value) return;
  validating.value = true;
  try {
    const validation = await parameterForm.value?.validate();
    if (validation && !validation.valid) {
      clearOutput();
      paramsOpen.value = true;
      await nextTick();
      parameterArea.value
        ?.querySelector<HTMLElement>(
          '[aria-invalid=true],.ant-form-item-has-error input',
        )
        ?.focus();
      error.value = $t('designer.checkQueryParameters');
      return;
    }
    if (disposed) return;
    if (props.standalone) {
      try {
        validateParameters(runtimeDefinitions.value, runtimeValues.value);
        emit('query', runtimeValues.value);
      } catch (error_) {
        clearOutput();
        error.value = extractRequestErrorMessage(
          error_,
          $t('designer.invalidQueryParameters'),
        );
      }
    } else await runById();
  } finally {
    validating.value = false;
  }
}
watch(
  () => props.snapshot,
  (value) => {
    if (value) void loadSnapshot(value);
  },
);
watch(
  () => props.parameterDefinitions,
  (value) => {
    if (value && !props.snapshot)
      runtimeValues.value = parameterDefaults(value);
  },
  { immediate: true },
);
watch(
  () => props.runtimeLoading,
  (value) => {
    if (value) {
      ++generation;
      clearOutput();
      error.value = '';
      rendering.value = false;
    }
  },
);
watch(
  () => props.runtimeError,
  (value) => {
    if (value) {
      ++generation;
      clearOutput();
      rendering.value = false;
      error.value = value;
    }
  },
);
async function pdf() {
  if (!layout.value) return;
  exporting.value = true;
  try {
    downloadFileFromBlob({
      fileName: `${current.value.reportName}.pdf`,
      source: await doExportPdf(layout.value),
    });
  } catch (caughtError) {
    error.value = extractRequestErrorMessage(
      caughtError,
      $t('designer.pdfExportFailed'),
    );
  } finally {
    exporting.value = false;
  }
}
async function print() {
  if (!layout.value || !report.value) return;
  exporting.value = true;
  let printFrame: HTMLIFrameElement | undefined;
  try {
    await doPrint(layout.value);
    if (disposed) return;
    const frame = document.createElement('iframe');
    frame.title = $t('designer.printReport');
    frame.style.cssText =
      'position:fixed;width:1px;height:1px;left:-10000px;top:0;border:0';
    document.body.append(frame);
    frames.set(frame, () => {});
    printFrame = frame;
    const doc = frame.contentDocument;
    const frameWindow = frame.contentWindow;
    if (!doc || !frameWindow)
      throw new Error($t('designer.theBrowserCouldNotCreateThePrint'));
    doc.open();
    doc.write(
      '<!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><title></title></head><body></body></html>',
    );
    doc.close();
    doc.title = current.value.reportName;
    const css = doc.createElement('style');
    css.textContent = `body{margin:0}svg{display:block;break-after:page;box-shadow:none!important}svg:last-of-type{break-after:auto}${layout.value.pages
      .map(
        (page, index) =>
          `@page report${index}{margin:0;size:${page.width}mm ${page.height}mm}`,
      )
      .join('')}`;
    doc.head.append(css);
    const output = renderOutput(
      doc,
      entries.value.map((_, index) => index),
    );
    frames.set(frame, output.dispose);
    doc.body.append(output.host);
    await loadPrintFonts(doc, report.value?.sheets ?? []);
    await Promise.all(
      [...doc.querySelectorAll('svg image')].map(async (element) => {
        const image = new Image();
        image.src = element.getAttribute('href') ?? '';
        await image.decode();
      }),
    );
    if (disposed || !frames.has(frame)) {
      removeFrame(frame);
      return;
    }
    frameWindow.addEventListener(
      'afterprint',
      () => {
        removeFrame(frame);
      },
      { once: true },
    );
    frameWindow.focus();
    frameWindow.print();
  } catch (caughtError) {
    if (printFrame) {
      removeFrame(printFrame);
    }
    error.value = extractRequestErrorMessage(
      caughtError,
      $t('designer.couldNotPrepareForPrinting'),
    );
  } finally {
    exporting.value = false;
  }
}
async function thumbnail() {
  const firstPage = layout.value?.pages[0];
  if (!report.value || !current.value.sysReportId || !firstPage) return;
  moreOpen.value = false;
  exporting.value = true;
  try {
    const output = renderOutput(document, [0]);
    let copy: SVGElement;
    try {
      const svg = output.host.querySelector('svg');
      if (!svg)
        throw new Error($t('designer.theBrowserCouldNotCreateTheThumbnail'));
      copy = svg.cloneNode(true) as SVGElement;
    } finally {
      output.dispose();
    }
    const style = document.createElementNS(
      'http://www.w3.org/2000/svg',
      'style',
    );
    style.textContent = `${fontsCss(report.value?.sheets ?? [])}`;
    copy.prepend(style);
    copy.setAttribute('width', '420');
    copy.setAttribute(
      'height',
      String((420 * firstPage.height) / firstPage.width),
    );
    const url = URL.createObjectURL(
      new Blob([new XMLSerializer().serializeToString(copy)], {
        type: 'image/svg+xml',
      }),
    );
    try {
      const image = new Image();
      image.src = url;
      await image.decode();
      const canvas = document.createElement('canvas');
      canvas.width = 420;
      canvas.height = image.height;
      const context = canvas.getContext('2d');
      if (!context)
        throw new Error($t('designer.theBrowserCouldNotDrawTheThumbnail'));
      context.drawImage(image, 0, 0);
      const blob = await new Promise<Blob>((resolve, reject) =>
        canvas.toBlob(
          (blob) =>
            blob
              ? resolve(blob)
              : reject(new Error($t('designer.couldNotCreateThumbnail'))),
          'image/png',
        ),
      );
      const file = await doUploadImage(
        current.value.sysReportId,
        new File([blob], 'report-thumbnail.png', { type: 'image/png' }),
      );
      emit('thumbnail', file.sysFileId);
    } finally {
      URL.revokeObjectURL(url);
    }
  } catch (caughtError) {
    error.value = extractRequestErrorMessage(
      caughtError,
      $t('designer.couldNotCreateThumbnail'),
    );
  } finally {
    exporting.value = false;
  }
}
async function activate(elementId: string) {
  const sourceKey = elementId.split(':')[0];
  const link = current.value.links.find(
    (l) => l.sourceKey === sourceKey && l.linkType !== 'DATASET_RELATION',
  );
  if (
    props.draft ||
    props.snapshot?.allowedActions ||
    !link ||
    !report.value ||
    !layout.value
  )
    return;
  const request = ++generation;
  try {
    const target = await doInteraction(
      layout.value.runId,
      link.sysReportLinkId,
      elementId,
    );
    if (disposed || request !== generation) return;
    if (target.type === 'URL') {
      if (!target.url) throw new Error($t('designer.missingTargetUrl'));
      const a = document.createElement('a');
      a.href = target.url;
      a.target = '_blank';
      a.rel = 'noopener noreferrer';
      a.click();
    } else {
      if (!target.sysReportId)
        throw new Error($t('designer.missingTargetReportId'));
      const definition = await doGetById(target.sysReportId);
      if (disposed || request !== generation) return;
      current.value = definition;
      defaults();
      for (const ds of current.value.datasets)
        for (const param of ds.params) {
          const key = `${ds.datasetCode}.${param.paramCode}`;
          const datasetParams = parameters.value[ds.sysReportDatasetId];
          if (datasetParams && key in target.parameters)
            datasetParams[param.paramCode] = target.parameters[key];
        }
      const result = await runById();
      if (disposed || !result || result.runId !== layout.value?.runId) return;
      await nextTick();
      if (target.sheetId) goSheet(target.sheetId);
      if (props.standalone && result)
        emit('drill', result.runId, target.sheetId ?? undefined);
    }
  } catch (caughtError) {
    if (!disposed && request === generation)
      error.value = extractRequestErrorMessage(
        caughtError,
        $t('designer.reportInteractionFailed'),
      );
  }
}
onMounted(() => {
  defaults();
  if (props.snapshot) void loadSnapshot(props.snapshot);
  else if (!props.standalone) void runById();
});
onBeforeUnmount(() => {
  disposed = true;
  ++generation;
  [...frames.keys()].forEach((frame) => removeFrame(frame));
});
</script>
<template>
  <section class="preview">
    <header
      class="preview-toolbar"
      role="toolbar"
      :aria-label="$t('designer.reportPreviewToolbar')"
    >
      <Button
        type="text"
        size="small"
        :title="
          standalone ? $t('designer.back') : $t('designer.returnDesigner')
        "
        :aria-label="$t('designer.back')"
        @click="emit('close')"
      >
        <IconifyIcon icon="lucide:arrow-left" />
      </Button>
      <strong class="report-title" :title="current.reportName">
        {{ current.reportName }}
      </strong>
      <span v-if="draft" class="draft-label" role="status">
        {{
          current.disabled
            ? $t('designer.disabledTemplateTrialLayout')
            : $t('designer.draftPreviewUnsaved')
        }}
      </span>
      <Button
        size="small"
        type="text"
        :loading="busy"
        :disabled="exporting"
        @click="run"
      >
        <IconifyIcon icon="lucide:refresh-cw" />{{ $t('designer.runAgain') }}
      </Button>
      <Button
        v-if="
          standalone
            ? runtimeDefinitions.some((p) => p.queryVisible)
            : params.length
        "
        size="small"
        type="text"
        :aria-expanded="paramsOpen"
        @click="paramsOpen = !paramsOpen"
      >
        <IconifyIcon icon="lucide:list-filter" />{{ $t('designer.filter') }}
      </Button>
      <div v-if="!draft" class="output-actions">
        <Button
          v-if="outputAllowed('PRINT')"
          size="small"
          type="text"
          :disabled="!entries.length || busy"
          :loading="exporting"
          @click="print"
        >
          <IconifyIcon icon="lucide:printer" />{{ $t('designer.print') }}
        </Button>
        <Popover
          v-model:open="printOptionsOpen"
          v-if="silentAvailable && outputAllowed('PRINT')"
          trigger="click"
          placement="bottomRight"
        >
          <template #content>
            <div class="print-menu">
              <SilentPrint
                :definition="current"
                :layout="layout"
                :busy="busy || exporting"
                @busy="(value) => (exporting = value)"
                @action="printOptionsOpen = false"
              />
            </div>
          </template>
          <Button
            size="small"
            type="text"
            :disabled="!entries.length || busy"
            :aria-label="$t('designer.printMenu')"
          >
            <IconifyIcon icon="lucide:chevron-down" />{{
              $t('designer.printMenu')
            }}
          </Button>
        </Popover>
        <Button
          v-if="outputAllowed('EXPORT')"
          size="small"
          type="text"
          :aria-label="$t('designer.pdf')"
          :disabled="!entries.length || busy"
          :loading="exporting"
          @click="pdf"
        >
          <IconifyIcon icon="lucide:file-down" />PDF
        </Button>
      </div>
      <Popover v-model:open="moreOpen" trigger="click" placement="bottomRight">
        <template #content>
          <div class="preview-more">
            <Button
              v-if="
                !draft &&
                !standalone &&
                hasAccessByCodes(['Admin:Designer:SysReport:Design'])
              "
              type="text"
              size="small"
              :disabled="!entries.length || busy"
              :loading="exporting"
              @click="thumbnail"
            >
              <IconifyIcon icon="lucide:image" />{{
                $t('designer.setThumbnail')
              }}
            </Button>
            <div v-if="report" class="report-info">
              {{
                draft
                  ? $t('designer.trialLayout')
                  : $t('designer.templateVersion', [current.version])
              }}
              · {{ entries.length }} {{ $t('designer.pages') }}<br />{{
                activeSheet ? paperTitle(activeSheet.print) : ''
              }}<br />{{ $t('designer.printScale') }}
              {{ Math.round((active?.page.scale ?? 1) * 10000) / 100 }}%
            </div>
          </div>
        </template>
        <Button
          type="text"
          size="small"
          :aria-label="$t('designer.morePreviewActions')"
          :title="$t('designer.moreActions')"
        >
          <IconifyIcon icon="lucide:ellipsis" />
        </Button>
      </Popover>
    </header>
    <nav
      class="preview-navigation"
      :aria-label="$t('designer.previewNavigation')"
    >
      <label
        v-if="sheetOptions.length > 1"
        :for="`${controlId}-sheet`"
        class="control-label"
      >
        {{ $t('designer.previewSheet') }}
      </label>
      <Select
        v-if="sheetOptions.length > 1"
        size="small"
        class="sheet-select"
        :id="`${controlId}-sheet`"
        :aria-label="$t('designer.previewSheet')"
        :options="sheetOptions"
        :value="active?.page.sheetId"
        :disabled="!entries.length || busy"
        :popup-match-select-width="220"
        @change="(value) => goSheet(String(value))"
      />
      <div class="pager" :aria-label="$t('designer.pageNavigation')">
        <Button
          v-for="item in [
            {
              label: $t('designer.firstPage'),
              icon: 'chevrons-left',
              index: 0,
            },
            {
              label: $t('designer.previousPage'),
              icon: 'chevron-left',
              index: pageIndex - 1,
            },
          ]"
          :key="item.label"
          type="text"
          size="small"
          :title="item.label"
          :aria-label="item.label"
          :disabled="!entries.length || busy || pageIndex === 0"
          @click="goPage(item.index)"
        >
          <IconifyIcon :icon="`lucide:${item.icon}`" />
        </Button>
        <label :for="`${controlId}-page`" class="control-label">{{
          $t('designer.pageNumber')
        }}</label>
        <InputNumber
          v-model:value="pageInput"
          class="page-input"
          :id="`${controlId}-page`"
          size="small"
          :aria-label="$t('designer.pageNumber')"
          :controls="false"
          :precision="0"
          :min="1"
          :max="Math.max(1, entries.length)"
          :disabled="!entries.length || busy"
          @keydown.enter="jump"
          @blur="jump"
        />
        <span class="page-total">/ {{ entries.length }}</span>
        <Button
          v-for="item in [
            {
              label: $t('designer.nextPage'),
              icon: 'chevron-right',
              index: pageIndex + 1,
            },
            {
              label: $t('designer.lastPage'),
              icon: 'chevrons-right',
              index: entries.length - 1,
            },
          ]"
          :key="item.label"
          type="text"
          size="small"
          :title="item.label"
          :aria-label="item.label"
          :disabled="!entries.length || busy || pageIndex >= entries.length - 1"
          @click="goPage(item.index)"
        >
          <IconifyIcon :icon="`lucide:${item.icon}`" />
        </Button>
      </div>
      <template v-if="active">
        <span class="paper-summary">
          {{ active.page.width }} × {{ active.page.height }}
          {{ $t('designer.printMm') }} {{ Math.round(active.page.scale * 100)
          }}{{ $t('designer.percentSeparator') }} {{ entries.length }}
          {{ $t('designer.pages') }}
        </span>
        <div class="quick-zoom">
          <Button
            size="small"
            type="text"
            :aria-pressed="fit === 'width'"
            @click="fitPaper('width')"
          >
            {{ $t('designer.fitWidth') }}
          </Button>
          <Button
            size="small"
            type="text"
            :aria-pressed="fit === 'page'"
            @click="fitPaper('page')"
          >
            {{ $t('designer.fitPage') }}
          </Button>
          <Button
            size="small"
            type="text"
            :aria-pressed="!fit && zoom === 100"
            @click="setZoom(100)"
          >
            {{ $t('designer.size') }}
          </Button>
        </div>
      </template>
      <Popover trigger="click" placement="bottomRight">
        <template #content>
          <div class="zoom-panel">
            <div class="fit">
              <Button size="small" @click="fitPaper('width')">
                {{ $t('designer.fitWidth') }}
              </Button>
              <Button size="small" @click="fitPaper('page')">
                {{ $t('designer.fitPage') }}
              </Button>
            </div>
            <span>{{ $t('designer.zoom') }}</span>
            <Slider
              :value="zoom"
              :min="25"
              :max="150"
              :step="1"
              :aria-label="$t('designer.previewZoomSlider')"
              @change="setZoom"
            />
            <div class="zoom-input">
              <label :for="`${controlId}-zoom`" class="control-label">
                {{ $t('designer.previewZoomPercentage') }}
              </label>
              <InputNumber
                :id="`${controlId}-zoom`"
                :value="zoom"
                size="small"
                :aria-label="$t('designer.previewZoomPercentage')"
                :min="25"
                :max="150"
                @change="setZoom"
              /><span>%</span>
              <Button size="small" @click="setZoom(100)">
                {{ $t('designer.size') }}
              </Button>
            </div>
            <p>{{ $t('designer.zoomOnlyAffectsTheScreenPrintSize') }}</p>
          </div>
        </template>
        <Button
          type="text"
          size="small"
          :aria-label="$t('designer.previewZoom')"
          :title="$t('designer.zoom')"
        >
          <IconifyIcon icon="lucide:zoom-in" />{{ zoom }}%<IconifyIcon
            icon="lucide:chevron-down"
          />
        </Button>
      </Popover>
    </nav>
    <div v-if="previewDiagnostic" class="diagnostic-summary">
      <span>{{ previewDiagnostic.text }}</span>
      <Button
        size="small"
        type="link"
        @click="
          emit(
            'diagnose',
            previewDiagnostic.id,
            previewDiagnostic.item,
            previewDiagnostic.different,
          )
        "
      >
        {{
          previewDiagnostic.different && !previewDiagnostic.item
            ? $t('designer.checkDesign')
            : $t('designer.locateInDesigner')
        }}
      </Button>
    </div>
    <div v-if="pageWarning" class="page-warning" role="status">
      {{ pageWarning }}
    </div>
    <div
      v-if="
        paramsOpen &&
        (standalone
          ? runtimeDefinitions.some((p) => p.queryVisible)
          : params.length)
      "
      ref="parameterArea"
      class="parameters"
    >
      <p v-if="temporaryParameters.size" class="temporary-hint">
        {{ $t('designer.enterParametersForThisTrialTheseValues') }}
      </p>
      <ParameterForm
        ref="parameterForm"
        :definitions="
          standalone
            ? runtimeDefinitions
            : params.map((p) => ({
                ...p,
                paramCode: `${p.dataset.sysReportDatasetId}.${p.paramCode}`,
                paramName: `${p.dataset.datasetName} · ${p.paramName}`,
              }))
        "
        :values="
          standalone
            ? runtimeValues
            : Object.fromEntries(
                Object.entries(parameters).flatMap(([id, values]) =>
                  Object.entries(values).map(([code, value]) => [
                    `${id}.${code}`,
                    value,
                  ]),
                ),
              )
        "
        @change="
          (code, value) => {
            if (standalone) runtimeValues[code] = value;
            else {
              const [id, name] = code.split('.');
              if (id && name && parameters[id]) parameters[id]![name] = value;
            }
          }
        "
      />
      <Button
        :loading="busy"
        :disabled="exporting"
        type="primary"
        :aria-label="
          standalone && !runtimeDefinitions.some((p) => p.queryVisible)
            ? $t('designer.runReport')
            : $t('designer.search')
        "
        @click="run"
      >
        {{
          standalone && !runtimeDefinitions.some((p) => p.queryVisible)
            ? $t('designer.runReport')
            : $t('designer.search')
        }}
      </Button>
    </div>
    <Alert v-if="error" type="error" show-icon :message="error">
      <template #action>
        <Button
          v-if="locationError"
          size="small"
          @click="emit('locate', locationError)"
        >
          {{ $t('designer.locateError') }}
        </Button>
        <Button size="small" :loading="busy" :disabled="exporting" @click="run">
          {{ $t('designer.retry') }}
        </Button>
      </template>
    </Alert>
    <p v-if="busy" role="status" class="status">
      {{ $t('designer.loadingDataCalculatingAndPaginating') }}
    </p>
    <div v-if="active && report" ref="scroller" class="preview-scroll">
      <div class="pages" :style="{ zoom: zoom / 100 }">
        <ReportPage
          :key="pageIndex"
          :report="report"
          :active-keys="
            draft
              ? []
              : current.links
                  .filter(
                    (link) =>
                      link.sysReportSheetId === active?.page.sheetId &&
                      link.linkType !== 'DATASET_RELATION',
                  )
                  .map((link) => link.sourceKey ?? '')
          "
          :page="active.page"
          :images="images"
          :number="active.number"
          :total="active.total"
          :data-sheet="active.page.sheetId"
          @activate="activate"
        />
      </div>
    </div>
    <p v-else-if="!busy && !error" class="status">
      {{ $t('designer.runAReportToPreviewIt') }}
    </p>
  </section>
</template>
<style scoped>
.temporary-hint {
  color: var(--ant-color-text-secondary);
  font-size: 13px;
  margin: 0;
}
.diagnostic-summary {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 4px 12px;
  border-bottom: 1px solid hsl(var(--border));
  background: hsl(var(--accent));
  font-size: 12px;
  flex-wrap: wrap;
}
.preview {
  height: 100%;
  display: flex;
  flex-direction: column;
  min-height: 0;
  min-width: 0;
  overflow: hidden;
}
.control-label {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
}
.paper-summary {
  font-size: 12px;
  white-space: nowrap;
  color: hsl(var(--muted-foreground));
}
.quick-zoom {
  display: flex;
  gap: 2px;
}
.quick-zoom :deep([aria-pressed='true']) {
  color: hsl(var(--primary));
  background: hsl(var(--background));
}
.page-warning {
  padding: 5px 12px;
  text-align: center;
  background: #fff7d6;
  color: #724b00;
  font-size: 13px;
}
@media (max-width: 1100px) {
  .quick-zoom {
    display: none;
  }
}
@media (max-width: 830px) {
  .paper-summary {
    display: none;
  }
}
.preview-navigation {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 14px;
  min-height: 40px;
  padding: 4px 12px;
  border-bottom: 1px solid hsl(var(--border));
  background: hsl(var(--muted));
}
.preview-navigation :deep(svg) {
  width: 15px;
  height: 15px;
}
.preview-navigation :deep(.sheet-select) {
  width: 170px;
}
.print-menu :deep(.silent-print) {
  flex-direction: column;
  align-items: stretch;
  min-width: 200px;
}
.print-menu :deep(button) {
  justify-content: flex-start;
}
.preview-toolbar {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 8px;
  min-height: 42px;
  border-bottom: 1px solid hsl(var(--border, 220 13% 91%));
  background: hsl(var(--background, 0 0% 100%));
}
.preview-toolbar :deep(button) {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
}
.preview-toolbar :deep(svg),
.preview-more :deep(svg) {
  width: 15px;
  height: 15px;
}
.report-title {
  flex: 1;
  min-width: 40px;
  max-width: none;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
}
.preview-toolbar :deep(.sheet-select) {
  width: 128px;
  flex-shrink: 0;
}
.pager,
.output-actions {
  display: flex;
  align-items: center;
  gap: 2px;
  flex-shrink: 0;
}
.output-actions {
  margin-left: auto;
}
.pager {
  padding: 0 6px;
  border-left: 1px solid #e5e7eb;
  border-right: 1px solid #e5e7eb;
}
.pager :deep(button) {
  width: 24px;
  padding: 0;
}
.pager :deep(.page-input) {
  width: 52px;
}
.pager :deep(input) {
  text-align: center;
}
.page-total {
  min-width: 27px;
  white-space: nowrap;
  font-size: 12px;
}
.zoom-panel {
  width: 224px;
  font-size: 12px;
}
.zoom-input {
  display: flex;
  align-items: center;
  gap: 6px;
}
.zoom-input :deep(.ant-input-number) {
  width: 76px;
}
.zoom-panel p {
  color: #64748b;
  margin: 8px 0 0;
}
.preview-more {
  display: flex;
  flex-direction: column;
  min-width: 190px;
  gap: 4px;
}
.preview-more :deep(button) {
  display: flex;
  align-items: center;
  gap: 6px;
  justify-content: flex-start;
}
.report-info {
  border-top: 1px solid #e5e7eb;
  padding-top: 8px;
  font-size: 12px;
  color: hsl(var(--muted-foreground, 240 3.8% 46.1%));
}
.parameters {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  padding: 8px 12px;
  max-height: 35%;
  overflow: auto;
}
.parameters label {
  display: flex;
  flex-direction: column;
  gap: 5px;
  min-width: 180px;
  font-size: 12px;
}
.preview-scroll {
  flex: 1;
  min-height: 0;
  overflow: auto;
  background: hsl(var(--muted));
  padding: 16px;
}
.draft-label {
  color: hsl(var(--primary));
  font-weight: 500;
  white-space: nowrap;
}
.fit {
  display: flex;
  gap: 6px;
}
.pages {
  margin-inline: auto;
  width: max-content;
}
.pages :deep(.report-paper) {
  box-shadow: none;
  outline: 1px solid #e2e8f0;
}
@media (max-width: 1000px) {
  .report-title {
    max-width: 130px;
  }
  .preview-toolbar :deep(.sheet-select) {
    width: 112px;
  }
}
@media (max-width: 760px) {
  .report-title {
    display: none;
  }
  .preview-toolbar {
    gap: 2px;
  }
}
.status {
  padding: 40px;
  text-align: center;
}
</style>
