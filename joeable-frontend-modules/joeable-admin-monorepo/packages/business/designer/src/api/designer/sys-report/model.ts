import type { PageQuery, PageResult } from '@vben/types';
export type DataType =
  | 'BOOLEAN'
  | 'DATE'
  | 'DATETIME'
  | 'DECIMAL'
  | 'INTEGER'
  | 'STRING';
export type ParameterType = 'DECIMAL_ARRAY' | 'STRING_ARRAY' | DataType;
export type BorderSide = 'bottom' | 'left' | 'right' | 'top';
export interface BorderLine {
  style: 'dashed' | 'dotted' | 'double' | 'medium' | 'thick' | 'thin';
  color: string;
}
export interface CellStyle {
  fontFamily: string;
  fontSize: number;
  bold: boolean;
  italic: boolean;
  underline: boolean;
  color: string;
  background: string;
  align: 'center' | 'left' | 'right';
  verticalAlign: 'bottom' | 'middle' | 'top';
  border: boolean;
  borders?: null | Partial<Record<BorderSide, BorderLine>>;
  wrap?: boolean;
  strike?: boolean;
  format?: null | string;
}
export function defaultStyle(): CellStyle {
  return {
    fontFamily: 'Noto Sans SC',
    fontSize: 10.5,
    bold: false,
    italic: false,
    underline: false,
    color: '#1f2937',
    background: '#ffffff',
    align: 'left',
    verticalAlign: 'middle',
    border: true,
  };
}
export interface Binding {
  datasetId: string;
  fieldId: string;
}
export interface ReportCell {
  id: string;
  row: number;
  column: number;
  value: boolean | null | number | string;
  expression?: null | string;
  binding?: Binding | null;
  style: CellStyle;
  conditions: Array<{ expression: string; style: CellStyle }>;
  hidden?: boolean;
  hiddenExpression?: null | string;
  diagonal?: null | { direction: 'DOWN' | 'UP'; first: string; second: string };
  dynamicMerge?: null | { mode: 'EQUAL' | 'REGION'; regionId: string };
}
export interface Merge {
  startRow: number;
  endRow: number;
  startColumn: number;
  endColumn: number;
}
export interface Region extends Merge {
  id: string;
  type: 'CROSSTAB' | 'DETAIL' | 'GROUP';
  datasetId: string;
  parentId?: null | string;
  relationId?: null | string;
  direction: 'COLUMNS' | 'ROWS';
  headerRows: number;
  footerRows: number;
  paddingMode?: 'MINIMUM' | 'MULTIPLE' | 'NONE';
  paddingCount?: number;
  pageBreakPerGroup?: boolean;
  groupFieldIds: string[];
  rowFieldId?: null | string;
  columnFieldId?: null | string;
  valueFieldId?: null | string;
  aggregate: 'AVG' | 'COUNT' | 'MAX' | 'MIN' | 'SUM';
}
export interface ReportLayer {
  id: string;
  type: 'BARCODE' | 'CHART' | 'IMAGE' | 'TEXT';
  anchorRow: number;
  anchorColumn: number;
  offsetX: number;
  offsetY: number;
  width: number;
  height: number;
  text?: null | string;
  expression?: null | string;
  fileId?: null | string;
  datasetId?: null | string;
  categoryFieldId?: null | string;
  valueFieldId?: null | string;
  chartType: 'bar' | 'line' | 'pie';
  barcodeFormat: 'CODE_128' | 'EAN_13' | 'QR_CODE';
  zIndex: number;
  image?: null | string;
  imageFit?: 'CONTAIN' | 'COVER' | 'STRETCH';
  chartData: Array<{ name: string; value: number | string }>;
}
export interface PrintSettings {
  paper: string;
  width: number;
  height: number;
  marginTop: number;
  marginRight: number;
  marginBottom: number;
  marginLeft: number;
  scale: number;
  repeatHeaderRows: number;
  header: string;
  footer: string;
  backgroundFileId?: null | string;
  printBackgroundImage?: boolean;
  fitWidth?: boolean;
  rangeMode?: 'AUTO' | 'MANUAL';
  range?: Merge | null;
  centerHorizontally?: boolean;
  pageBreakBeforeRows?: number[];
  fixedFooter?: Merge | null;
}
export interface ReportPrintBinding {
  sheetId: string;
  profileId: string;
  profileHash: string;
  copies: number;
}
export interface ReportPrintPackage {
  payload: string;
  signature: string;
  pdfBase64: string;
}
export interface ReportPreparePrint {
  layout: PageLayout;
  requestId: string;
  clientId: string;
  bindings: ReportPrintBinding[];
  reprintOf?: string;
}
export interface ReportSheet {
  sysReportSheetId: string;
  sheetName: string;
  rowCount: number;
  columnCount: number;
  rowHeights: Record<number, number>;
  columnWidths: Record<number, number>;
  hiddenRows?: Record<number, boolean>;
  hiddenColumns?: Record<number, boolean>;
  rowHiddenExpressions?: Record<number, string>;
  cells: ReportCell[];
  merges: Merge[];
  regions: Region[];
  layers: ReportLayer[];
  print: PrintSettings;
}
export interface ReportField {
  sysReportDatasetFieldId: string;
  fieldCode: string;
  fieldName: string;
  dataType: DataType;
  format: Record<string, unknown>;
}
export interface ReportParam {
  sysReportDatasetParamId: string;
  paramCode: string;
  paramName: string;
  dataType: ParameterType;
  defaultValue?: unknown;
  required: boolean;
  queryVisible: boolean;
  controlType:
    | 'DatePicker'
    | 'Input'
    | 'InputNumber'
    | 'MultiSelect'
    | 'Select'
    | 'Switch';
  control: Record<string, unknown>;
}
export type RuntimeParameter = Omit<ReportParam, 'sysReportDatasetParamId'>;
export interface ReportRuntimeDefinition {
  reportCode: string;
  reportName: string;
  version: number;
  parameterDefinitions: RuntimeParameter[];
}
export interface ReportRunReceipt {
  runId: string;
  expiresIn: number;
}
export interface ReportRunResult {
  allowedActions?: ('EXPORT' | 'PREVIEW' | 'PRINT')[] | null;
  definition: ReportDefinition;
  report: ExpandedReport;
  parameters: Record<string, Record<string, unknown>>;
  parameterDefinitions: RuntimeParameter[];
  expiresIn: number;
}
export interface ReportDataset {
  sysReportDatasetId: string;
  datasetCode: string;
  datasetName: string;
  providerCode: string;
  config: Record<string, unknown>;
  fields: ReportField[];
  params: ReportParam[];
}
export interface ReportLink {
  sysReportLinkId: string;
  sysReportSheetId?: null | string;
  linkName: string;
  linkType: 'DATASET_RELATION' | 'REPORT_DRILL' | 'URL';
  sourceKey?: null | string;
  config: {
    url?: string;
    targetReportId?: string;
    targetSheetId?: null | string;
    sourceDatasetId?: string;
    targetDatasetId?: string;
    sourceFieldId?: string;
    targetFieldId?: string;
    parameterMappings?: Record<string, string>;
  };
}
export interface ReportDefinition {
  sysReportId?: null | string;
  reportCode: string;
  reportName: string;
  reportDesc?: null | string;
  thumbnailFileId?: null | string;
  disabled: boolean;
  schemaVersion: number;
  version: number;
  sheets: ReportSheet[];
  datasets: ReportDataset[];
  links: ReportLink[];
}
export interface ReportRow {
  sysReportId: string;
  reportCode: string;
  reportName: string;
  reportDesc?: string;
  thumbnailFileId?: string;
  disabled: boolean;
  schemaVersion: number;
  version: number;
  createTime: string;
  updateTime: string;
}
export interface ReportPackageInspection {
  reportName: string;
  reportCode: string;
  sheetCount: number;
  datasetCount: number;
  imageCount: number;
  missingDependencies: string[];
}
export interface ReportStandardTemplate {
  reportCode: string;
  reportName: string;
}
export interface ReportStandardTemplateInspection extends ReportPackageInspection {
  existing: null | {
    sysReportId: string;
    reportName: string;
    version: number;
    disabled: boolean;
  };
}
export interface ReportStandardTemplateImport {
  templateCode: string;
  updateExisting: boolean;
  existingReportId?: string;
  version?: number;
}
export interface ReportPageQuery extends PageQuery {
  createTimeBegin?: string;
  createTimeEnd?: string;
  reportCode?: string;
  reportName?: string;
  disabled?: boolean;
}
export interface DataProvider {
  code: string;
  label: string;
  fields: ReportField[];
  parameters: ReportParam[];
}
export interface DatasetDescription {
  /** 静态 JSON 解析前未截取样本的记录总数。 */
  rowCount?: null | number;
  fields: ReportField[];
  parameters: ReportParam[];
  conflictingPaths: string[];
}
export interface DatasetPreview {
  fields: ReportField[];
  rows: Array<Record<string, unknown>>;
  elapsedMs: number;
  hasMore: boolean;
}
export type ReportDraftPreviewResult = Pick<
  ExpandedReport,
  'pagination' | 'reportName' | 'sheets'
>;
export interface ExpandedReport {
  runId: string;
  sysReportId: string;
  version: number;
  reportName: string;
  sheets: ReportSheet[];
  pagination: Record<string, ReportPagination>;
}
export interface ReportPagination {
  range: Merge | null;
  blocks: Merge[];
  breakBeforeRows: number[];
  footerStartRow: null | number;
  dynamicMerges?: Array<Merge & { elementId: string }>;
}
export interface LayoutItem {
  fragmentStartRow?: number;
  fragmentEndRow?: number;
  elementId: string;
  x: number;
  y: number;
  width: number;
  height: number;
  lines: string[];
  image?: null | string;
}
export interface LayoutPage {
  sheetId: string;
  width: number;
  height: number;
  scale: number;
  items: LayoutItem[];
}
export interface ReportFontInfo {
  family: string;
  label: string;
  category: string;
  unicodeRange: string;
  available: boolean;
  error?: null | string;
  faces: Array<{ weight: number; italic: boolean; version: string }>;
}
export interface PageLayout {
  fontVersions?: Record<string, string>;
  runId: string;
  pages: LayoutPage[];
}
export interface InteractionTarget {
  type: 'REPORT_DRILL' | 'URL';
  url?: string;
  sysReportId?: string;
  sheetId?: string;
  parameters: Record<string, unknown>;
}
export type ReportGrid = PageResult<ReportRow>;

export interface ReportAuthReference {
  authRef: string;
  description?: string;
}
export interface ReportFormatPreview {
  format: string;
  sampleValue: string;
  sampleType: 'NUMBER' | 'TEXT';
}
