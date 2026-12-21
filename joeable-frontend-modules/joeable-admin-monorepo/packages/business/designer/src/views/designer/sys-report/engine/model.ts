import type {
  ReportDefinition,
  ReportSheet,
} from '../../../../api/designer/sys-report/model';

import { $t } from '@joeable/core/locales';
export const newId = () =>
  Array.from(crypto.getRandomValues(new Uint8Array(16)), (value) =>
    value.toString(16).padStart(2, '0'),
  ).join('');
export const clone = <T>(value: T): T => JSON.parse(JSON.stringify(value));
export { defaultStyle } from '../../../../api/designer/sys-report/model';
export function newSheet(name = 'Sheet1'): ReportSheet {
  return {
    sysReportSheetId: newId(),
    sheetName: name,
    rowCount: 40,
    columnCount: 12,
    rowHeights: {},
    columnWidths: Object.fromEntries(
      Array.from({ length: 12 }, (_, index) => [index, 15]),
    ),
    cells: [],
    merges: [],
    regions: [],
    layers: [],
    print: {
      paper: 'A4',
      width: 210,
      height: 297,
      marginTop: 10,
      marginRight: 10,
      marginBottom: 10,
      marginLeft: 10,
      scale: 1,
      repeatHeaderRows: 0,
      header: '',
      footer: '{page}/{pages}',
      fitWidth: true,
      rangeMode: 'AUTO',
      centerHorizontally: false,
      pageBreakBeforeRows: [],
      fixedFooter: null,
      printBackgroundImage: true,
    },
  };
}
export function newReport(): ReportDefinition {
  return {
    reportCode: '',
    reportName: $t('designer.new'),
    reportDesc: '',
    disabled: false,
    schemaVersion: 1,
    version: 0,
    sheets: [newSheet()],
    datasets: [],
    links: [],
  };
}
export { ReportHistory } from './history';
