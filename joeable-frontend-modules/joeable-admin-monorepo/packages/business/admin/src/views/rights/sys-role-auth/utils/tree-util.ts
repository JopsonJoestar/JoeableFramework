import type {
  SysResNode,
  SysResRow,
} from '../../../../api/rights/sys-res/model';

import { ResourceType } from '../../../../api/rights/sys-res/model';

export type GrantFilter = 'all' | 'changed' | 'selected' | 'unselected';

export interface GrantTreeRow extends SysResRow {
  children: GrantTreeRow[];
  includeMenu: boolean;
  buttons: SysResNode[];
  allButtons: SysResNode[];
}

// 只把目录和菜单交给树表，按钮保留在所属菜单内，授权集合独立于展开状态。
export function buildGrantIndex(nodes: SysResNode[]) {
  const resources = new Set<string>();
  let menuCount = 0;
  let firstBranch: string[] = [];
  function visit(items: SysResNode[], ancestors: string[]): GrantTreeRow[] {
    const rows: GrantTreeRow[] = [];
    for (const node of items) {
      const { sysResId, sysResType, children } = node;
      if (sysResType === ResourceType.FOLDER) {
        const nested = visit(children, [...ancestors, sysResId]);
        if (nested.length > 0)
          rows.push({
            ...node,
            children: nested,
            buttons: [],
            allButtons: [],
            includeMenu: false,
          });
      } else if (sysResType === ResourceType.MENU) {
        if (firstBranch.length === 0) firstBranch = ancestors;
        menuCount++;
        resources.add(sysResId);
        for (const button of children) resources.add(button.sysResId);
        rows.push({
          ...node,
          children: [],
          buttons: children,
          allButtons: children,
          includeMenu: true,
        });
      }
    }
    return rows;
  }
  const rows = visit(nodes, []);
  return { rows, menuCount, resources, firstBranch };
}

export type GrantIndex = ReturnType<typeof buildGrantIndex>;

interface GrantQuery {
  filter: GrantFilter;
  keyword: string;
  selection: ReadonlySet<string>;
  original: ReadonlySet<string>;
  selectable: ReadonlySet<string>;
}

export function filterGrantTree(rows: GrantTreeRow[], query: GrantQuery) {
  const { filter, selection, original, selectable } = query;
  const keyword = query.keyword.trim().toLowerCase();
  if (filter === 'all' && !keyword) return rows;

  function matchesStatus(id: string) {
    switch (filter) {
      case 'changed': {
        return selection.has(id) !== original.has(id);
      }
      case 'selected': {
        return selection.has(id);
      }
      case 'unselected': {
        return !selection.has(id) && selectable.has(id);
      }
      default: {
        return true;
      }
    }
  }
  function visit(items: GrantTreeRow[]): GrantTreeRow[] {
    const result: GrantTreeRow[] = [];
    for (const row of items) {
      if (row.sysResType === ResourceType.FOLDER) {
        const children = visit(row.children);
        if (children.length > 0) result.push({ ...row, children });
        continue;
      }
      const matchMenu =
        !keyword ||
        row.sysResName.toLowerCase().includes(keyword) ||
        row.routeName?.toLowerCase().includes(keyword);
      const includeMenu =
        Boolean(matchMenu || row.permission?.toLowerCase().includes(keyword)) &&
        matchesStatus(row.sysResId);
      const buttons = row.buttons.filter(
        (button) =>
          (matchMenu ||
            button.sysResName.toLowerCase().includes(keyword) ||
            button.permission?.toLowerCase().includes(keyword)) &&
          matchesStatus(button.sysResId),
      );
      // 只命中按钮时保留菜单和祖先供定位，不把菜单加入批量操作。
      if (includeMenu || buttons.length > 0)
        result.push({ ...row, includeMenu, buttons });
    }
    return result;
  }
  return visit(rows);
}

export function grantTargets(
  nodes: SysResRow[],
  selection: ReadonlySet<string>,
  selectable: ReadonlySet<string>,
) {
  const add: string[] = [];
  const remove: string[] = [];
  for (const { sysResId: id } of nodes) {
    if (selection.has(id)) remove.push(id);
    else if (selectable.has(id)) add.push(id);
  }
  return { add, remove };
}

export function batchTargets(
  rows: GrantTreeRow[],
  selection: ReadonlySet<string>,
  selectable: ReadonlySet<string>,
) {
  const menus: GrantTreeRow[] = [];
  const buttons: SysResNode[] = [];
  function collect(items: GrantTreeRow[]) {
    for (const row of items) {
      if (row.includeMenu) menus.push(row);
      buttons.push(...row.buttons);
      if (row.children.length > 0) collect(row.children);
    }
  }
  collect(rows);
  return {
    menus: grantTargets(menus, selection, selectable),
    buttons: grantTargets(buttons, selection, selectable),
  };
}
