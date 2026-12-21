import type {
  BorderLine,
  BorderSide,
  CellStyle,
  LayoutPage,
  ReportCell,
} from '../../../../api/designer/sys-report/model';

export const borderSides: BorderSide[] = ['top', 'right', 'bottom', 'left'];
export const borderWidths: Record<BorderLine['style'], number> = {
  thin: 0.35,
  medium: 0.75,
  thick: 1.5,
  dashed: 0.5,
  dotted: 0.5,
  double: 0.35,
};
export function borders(
  style: CellStyle,
): Partial<Record<BorderSide, BorderLine>> {
  return (
    style.borders ??
    (style.border
      ? Object.fromEntries(
          borderSides.map((side) => [
            side,
            { style: 'thin', color: '#9ca3af' },
          ]),
        )
      : {})
  );
}
export function decoration(style?: CellStyle) {
  return (
    [style?.underline && 'underline', style?.strike && 'line-through']
      .filter(Boolean)
      .join(' ') || 'none'
  );
}
export function pageBorders(page: LayoutPage, cells: Map<string, ReportCell>) {
  const edges = new Map<
    string,
    { x1: number; y1: number; x2: number; y2: number; line: BorderLine }
  >();
  for (const item of page.items) {
    const cell = cells.get(item.elementId);
    if (!cell) continue;
    const y = item.y;
    const b = y + item.height;
    const x = item.x;
    const r = x + item.width;
    for (const [side, line] of Object.entries(borders(cell.style))) {
      const points =
        (
          {
            top: [x, y, r, y],
            right: [r, y, r, b],
            bottom: [x, b, r, b],
            left: [x, y, x, b],
          } as Record<string, number[]>
        )[side] ?? [];
      const [x1 = 0, y1 = 0, x2 = 0, y2 = 0] = points;
      const key = points.map((v) => Math.round(v * 1_000_000)).join(':');
      const old = edges.get(key);
      if (!old || borderWidths[old.line.style] <= borderWidths[line.style])
        edges.set(key, { x1, y1, x2, y2, line });
    }
  }
  const mm = (25.4 / 72) * page.scale;
  return [...edges.entries()].flatMap(([key, edge]) => {
    const offset = edge.line.style === 'double' ? 0.65 * mm : 0;
    const vertical = edge.x1 === edge.x2;
    let dash: string | undefined;
    if (edge.line.style === 'dashed') dash = `${3 * mm} ${2 * mm}`;
    else if (edge.line.style === 'dotted') dash = `${mm} ${2 * mm}`;
    return (offset ? [-1, 1] : [0]).map((direction) => ({
      key: `${key}:${direction}`,
      x1: edge.x1 + (vertical ? offset * direction : 0),
      x2: edge.x2 + (vertical ? offset * direction : 0),
      y1: edge.y1 + (vertical ? 0 : offset * direction),
      y2: edge.y2 + (vertical ? 0 : offset * direction),
      color: edge.line.color,
      width: borderWidths[edge.line.style] * mm,
      dash,
    }));
  });
}
