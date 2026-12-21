import type {
  CellStyle,
  ReportFontInfo,
  ReportSheet,
} from '../../../../api/designer/sys-report/model';

import { $t } from '@joeable/core/locales';

import { doFont, doFonts, doImage } from '../../../../api/designer/sys-report';
import { DEFAULT_FONT, fontAlias, fontKey } from './fonts';
let catalogPromise: Promise<ReportFontInfo[]> | undefined;
let catalog: ReportFontInfo[] = [];
const loaded = new Map<
  string,
  {
    family: string;
    weight: number;
    italic: boolean;
    source: string;
    font: FontFace;
    unicodeRange: string;
  }
>();
const pending = new Map<string, Promise<void>>();
export function dataUrl(blob: Blob): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.addEventListener(
      'load',
      () =>
        typeof reader.result === 'string'
          ? resolve(reader.result)
          : reject(new Error($t('designer.couldNotLoadImage'))),
      {
        once: true,
      },
    );
    reader.addEventListener(
      'error',
      () => reject(new Error($t('designer.couldNotLoadAsset'))),
      {
        once: true,
      },
    );
    reader.readAsDataURL(blob);
  });
}
export function loadFontCatalog() {
  catalogPromise ??= doFonts()
    .then((value) => {
      catalog = value;
      return value;
    })
    .catch((error) => {
      catalogPromise = undefined;
      throw error;
    });
  return catalogPromise;
}
function resolveFace(style: Pick<CellStyle, 'bold' | 'fontFamily' | 'italic'>) {
  const info = catalog.find((value) => value.family === style.fontFamily);
  if (!info?.available)
    throw new Error(
      $t('designer.unavailableFont', [
        info?.label ?? style.fontFamily,
        info?.error ? `（${info.error}）` : '',
      ]),
    );
  const italic = style.italic;
  const weight = style.bold ? 700 : 400;
  const face =
    info.faces.find((f) => f.weight === weight && f.italic === italic) ??
    (style.bold
      ? info.faces.find((f) => f.weight === 700 && !f.italic)
      : undefined) ??
    (italic
      ? info.faces.find((f) => f.weight === 400 && f.italic)
      : undefined) ??
    info.faces.find((f) => f.weight === 400 && !f.italic);
  if (!face) throw new Error($t('designer.missingRegularFont', [info.label]));
  return { ...face, unicodeRange: info.unicodeRange ?? 'U+0-10FFFF' };
}
async function loadFace(
  style: Pick<CellStyle, 'bold' | 'fontFamily' | 'italic'>,
) {
  const face = resolveFace(style);
  const id = `${style.fontFamily}:${face.weight}:${face.italic}:${face.version}`;
  if (loaded.has(id)) return;
  let promise = pending.get(id);
  if (!promise) {
    promise = (async () => {
      const blob = await doFont(
        face.weight === 700,
        style.fontFamily,
        face.italic,
        face.version,
      );
      const font = await new FontFace(
        fontAlias(style.fontFamily),
        await blob.arrayBuffer(),
        {
          weight: String(face.weight),
          style: face.italic ? 'italic' : 'normal',
          featureSettings: '"liga" 0, "clig" 0, "kern" 0',
          unicodeRange: face.unicodeRange,
        },
      ).load();
      document.fonts.add(font);
      loaded.set(id, {
        family: style.fontFamily,
        weight: face.weight,
        italic: face.italic,
        source: await dataUrl(blob),
        font,
        unicodeRange: face.unicodeRange,
      });
    })();
    pending.set(id, promise);
  }
  try {
    await promise;
  } catch (error) {
    catalogPromise = undefined;
    throw error;
  } finally {
    pending.delete(id);
  }
}
function styles(sheets: ReportSheet[]) {
  const requested = new Map<
    string,
    Pick<CellStyle, 'bold' | 'fontFamily' | 'italic'>
  >();
  const add = (style: Pick<CellStyle, 'bold' | 'fontFamily' | 'italic'>) =>
    requested.set(fontKey(style), style);
  add({ fontFamily: DEFAULT_FONT, bold: false, italic: false });
  for (const sheet of sheets)
    for (const cell of sheet.cells) {
      add(cell.style);
      add({ ...cell.style, fontFamily: DEFAULT_FONT });
    }
  return requested;
}
export async function loadFonts(sheets: ReportSheet[] = []) {
  await loadFontCatalog();
  await Promise.all(
    [...styles(sheets).values()].map((style) => loadFace(style)),
  );
  await document.fonts.ready;
}
export function fontVersions(sheets: ReportSheet[]) {
  return Object.fromEntries(
    [...styles(sheets)].map(([key, style]) => [
      key,
      resolveFace(style).version,
    ]),
  );
}
export function fontsCss(sheets: ReportSheet[]) {
  const used = new Set(
    [...styles(sheets).values()].map((style) => {
      const face = resolveFace(style);
      return `${style.fontFamily}:${face.weight}:${face.italic}`;
    }),
  );
  return [...loaded.values()]
    .filter((face) => used.has(`${face.family}:${face.weight}:${face.italic}`))
    .map(
      (face) =>
        `@font-face{font-family:${JSON.stringify(
          fontAlias(face.family),
        )};font-weight:${face.weight};font-style:${
          face.italic ? 'italic' : 'normal'
        };unicode-range:${
          face.unicodeRange
        };font-feature-settings:"liga" 0,"clig" 0,"kern" 0;src:url(${
          face.source
        })}`,
    )
    .join('');
}
export async function loadPrintFonts(doc: Document, sheets: ReportSheet[]) {
  const families = new Set(
    sheets.flatMap((s) => s.cells.map((c) => c.style.fontFamily)),
  );
  families.add(DEFAULT_FONT);
  for (const face of loaded.values())
    if (families.has(face.family)) doc.fonts.add(face.font);
  await Promise.all(
    [...styles(sheets).values()].map((style) =>
      doc.fonts.load(
        `${
          (style.italic ? 'italic ' : '') + (style.bold ? '700' : '400')
        } 10px ${JSON.stringify(fontAlias(style.fontFamily))}`,
      ),
    ),
  );
  await doc.fonts.ready;
}
export async function loadImages(
  reportId: string,
  ids: string[],
  runId?: string,
) {
  const entries = await Promise.all(
    [...new Set(ids.filter(Boolean))].map(
      async (id) =>
        [id, await dataUrl(await doImage(reportId, id, runId))] as const,
    ),
  );
  return Object.fromEntries(entries);
}
