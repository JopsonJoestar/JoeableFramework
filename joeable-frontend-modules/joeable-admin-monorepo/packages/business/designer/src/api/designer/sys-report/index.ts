import type {
  DataProvider,
  ExpandedReport,
  InteractionTarget,
  PageLayout,
  ReportDefinition,
  ReportDraftPreviewResult,
  ReportGrid,
  ReportPageQuery,
  ReportRunReceipt,
  ReportRunResult,
  ReportRuntimeDefinition,
} from './model';

import { requestClient } from '@joeable/core/api/request';

import { prepareDefinition } from './sys-report-definition';
export * from './model';
const SysReportUrls = { ROOT: '/designer/sys-report' } as const;
const url = (operation: string) => `${SysReportUrls.ROOT}/${operation}`;
export const doPage = (query: ReportPageQuery) =>
  requestClient.get<ReportGrid>(url('page'), { params: query });
export const doGetById = (sysReportId: string) =>
  requestClient.get<ReportDefinition>(url('get-by-id'), {
    params: { sysReportId },
  });
export const doSave = (definition: ReportDefinition) =>
  requestClient.post<ReportDefinition>(
    url('save'),
    prepareDefinition(definition),
  );
export const doSaveAs = (definition: ReportDefinition) =>
  requestClient.post<ReportDefinition>(
    url('save-as'),
    prepareDefinition(definition),
  );
export const doCopy = (
  sysReportId: string,
  version: number,
  reportCode: string,
  reportName: string,
) =>
  requestClient.post<ReportDefinition>(url('copy'), {
    sysReportId,
    version,
    reportCode,
    reportName,
  });
export const doExportPackage = (sysReportId: string) =>
  requestClient.download(url('template-package/export'), {
    method: 'POST',
    params: { sysReportId },
  });
export const doInspectPackage = (file: File) =>
  requestClient.upload<import('./model').ReportPackageInspection>(
    url('template-package/inspect'),
    { file },
  );
export const doImportPackage = (
  file: File,
  reportCode: string,
  reportName: string,
) =>
  requestClient.upload<ReportDefinition>(
    url('template-package/import'),
    { file },
    { params: { reportCode, reportName } },
  );
export const doStandardTemplates = () =>
  requestClient.get<import('./model').ReportStandardTemplate[]>(
    url('standard-templates'),
  );
export const doInspectStandardTemplate = (templateCode: string) =>
  requestClient.post<import('./model').ReportStandardTemplateInspection>(
    url('standard-templates/inspect'),
    { templateCode },
  );
export const doImportStandardTemplate = (
  command: import('./model').ReportStandardTemplateImport,
) =>
  requestClient.post<ReportDefinition>(
    url('standard-templates/import'),
    command,
  );
export const doDelete = (sysReportId: string, version: number) =>
  requestClient.post<null>(url('delete-by-id'), { sysReportId, version });
export const doSetState = (
  sysReportId: string,
  version: number,
  disabled: boolean,
) =>
  requestClient.post<null>(url('enabled'), {
    sysReportId,
    version,
    enabled: !disabled,
  });
export const doProviders = () =>
  requestClient.get<DataProvider[]>(url('providers'));
export const doFormatPreview = (
  sample: import('./model').ReportFormatPreview,
) => requestClient.post<string>(url('format-preview'), sample);
export const doExternalAuthReferences = () =>
  requestClient.get<import('./model').ReportAuthReference[]>(
    url('external-auth-references'),
  );
export const doDatasetApiParse = (
  dataset: import('./model').ReportDataset,
  parameters: Record<string, unknown>,
) =>
  requestClient.post<import('./model').DatasetDescription>(
    url('dataset-api-parse'),
    {
      dataset,
      parameters,
    },
  );
export const doDatasetDescribe = (
  dataset: import('./model').ReportDataset,
  validate = false,
) =>
  requestClient.post<import('./model').DatasetDescription>(
    url('dataset-describe'),
    { dataset, validate },
  );
export const doDatasetPreview = (
  dataset: import('./model').ReportDataset,
  parameters: Record<string, unknown>,
) =>
  requestClient.post<import('./model').DatasetPreview>(url('dataset-preview'), {
    dataset,
    parameters,
  });
export const doPreviewDraft = (
  definition: ReportDefinition,
  parameters: Record<string, Record<string, unknown>>,
) =>
  requestClient.post<ReportDraftPreviewResult>(url('preview-draft'), {
    definition: prepareDefinition(definition),
    parameters,
  });
export const doRun = (
  sysReportId: string,
  version: number,
  parameters: Record<string, Record<string, unknown>>,
) =>
  requestClient.post<ExpandedReport>(url('run'), {
    sysReportId,
    version,
    parameters,
  });
export const doExportPdf = (layout: PageLayout) =>
  requestClient.download(url('export-pdf'), {
    method: 'POST',
    data: layout,
  });
export const doRunByCode = (
  reportCode: string,
  parameters: Record<string, unknown>,
) =>
  requestClient.post<ReportRunReceipt>(url('run-by-code'), {
    reportCode,
    parameters,
  });
export const doRunResult = (runId: string) =>
  requestClient.get<ReportRunResult>(url('run-result'), { params: { runId } });
export const doRuntimeDefinition = (reportCode: string) =>
  requestClient.get<ReportRuntimeDefinition>(url('runtime-definition'), {
    params: { reportCode },
  });
export const doPrint = (layout: PageLayout) =>
  requestClient.post<null>(url('print'), layout);
export const doPrintAvailable = () =>
  window.location.protocol === 'https:'
    ? requestClient.post<boolean>(url('print-available'))
    : Promise.resolve(false);
export const doPreparePrint = (command: import('./model').ReportPreparePrint) =>
  requestClient.post<import('./model').ReportPrintPackage>(
    url('prepare-print'),
    command,
    { timeout: 60_000 },
  );
export const doValidateExpression = (expression: string) =>
  requestClient.post<null>(url('validate-expression'), { expression });
export const doInteraction = (
  runId: string,
  linkId: string,
  elementId: string,
) =>
  requestClient.post<InteractionTarget>(url('interaction'), {
    runId,
    linkId,
    elementId,
  });
export const doImage = (sysReportId: string, fileId: string, runId?: string) =>
  requestClient.download(url('image'), {
    params: { sysReportId, fileId, runId },
  });
export const doFonts = () =>
  requestClient.get<import('./model').ReportFontInfo[]>(url('fonts'));
export const doFont = (
  bold: boolean,
  family = 'Noto Sans SC',
  italic = false,
  version?: string,
) =>
  requestClient.download(url('font'), {
    params: { bold, family, italic, version },
  });
export async function doUploadImage(sysReportId: string, file: File) {
  return requestClient.upload<{ sysFileId: string }>(
    url('image/upload'),
    { file },
    { params: { sysReportId } },
  );
}
