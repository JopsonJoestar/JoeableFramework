import type { CellStyle } from '../../../../api/designer/sys-report/model';
export const DEFAULT_FONT = 'Noto Sans SC';
export const fontAlias = (family: string) => `GwReport ${family}`;
export const fontKey = (
  style: Pick<CellStyle, 'bold' | 'fontFamily' | 'italic'>,
) =>
  `${style.fontFamily}:${style.bold ? 700 : 400}:${style.italic ? 'italic' : 'normal'}`;
export function fontStack(family = DEFAULT_FONT) {
  const primary = JSON.stringify(fontAlias(family));
  return family === DEFAULT_FONT
    ? primary
    : `${primary},${JSON.stringify(fontAlias(DEFAULT_FONT))}`;
}
export function modelFont(name: unknown) {
  if (typeof name !== 'string') return DEFAULT_FONT;
  const alias = /^"GwReport ([^"]+)"/.exec(name);
  return alias?.[1] ?? name;
}
