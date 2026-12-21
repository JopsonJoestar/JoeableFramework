import type { CellStyle, ReportCell, ReportDefinition } from './model';

import { defaultStyle } from './model';

// 只在发送时省略与 ReportDefinition.Style 初始化值完全一致的项，保留显式空值和自定义格式。
const defaults: Readonly<CellStyle> = {
  ...defaultStyle(),
  wrap: true,
  strike: false,
};
function styleOverrides(style: CellStyle) {
  const changed: Partial<CellStyle> = {};
  let count = 0;
  for (const key of Object.keys(style) as Array<keyof CellStyle>) {
    if (style[key] !== defaults[key]) {
      Object.assign(changed, { [key]: style[key] });
      count++;
    }
  }
  return count ? changed : undefined;
}
function prepareCell({ style, conditions, ...cell }: ReportCell) {
  return {
    ...cell,
    style: styleOverrides(style),
    conditions: conditions.length > 0 ? conditions : undefined,
  };
}
export function prepareDefinition(definition: ReportDefinition) {
  return {
    ...definition,
    sheets: definition.sheets.map((sheet) => ({
      ...sheet,
      cells: sheet.cells.map(prepareCell),
    })),
  };
}
