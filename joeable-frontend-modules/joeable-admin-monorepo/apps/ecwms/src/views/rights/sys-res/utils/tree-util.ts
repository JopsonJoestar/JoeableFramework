import type {
  ResourceTypeCode,
  SysResNode,
  SysResTree,
} from '#/api/rights/sys-res/model';

import { ResourceType } from '#/api/rights/sys-res/model';

export interface SysResTreeFilter {
  enabled?: boolean;
  keyword: string;
  type?: ResourceTypeCode;
}

export interface SysResTreeRow extends SysResNode {
  blocked: boolean;
  children: SysResTreeRow[];
}

export function filterSysResTree(
  nodes: SysResNode[],
  filter: SysResTreeFilter,
) {
  const keyword = filter.keyword.toLowerCase();
  function visit(items: SysResNode[], blocked: boolean): SysResTreeRow[] {
    const result: SysResTreeRow[] = [];
    for (const item of items) {
      const children = visit(item.children, blocked || !item.enabled);
      const matches =
        (filter.enabled === undefined || item.enabled === filter.enabled) &&
        (!filter.type || item.sysResType === filter.type) &&
        (!keyword ||
          [item.sysResName, item.routeName, item.permission].some((text) =>
            text?.toLowerCase().includes(keyword),
          ));
      if (matches || children.length > 0) {
        result.push({ ...item, blocked, children });
      }
    }
    return result;
  }
  return visit(nodes, false);
}

interface SysResParentOption {
  children?: SysResParentOption[];
  disabled?: boolean;
  title: string;
  value: string;
}

export function buildSysResParentOptions(
  tree: SysResTree,
  type: ResourceTypeCode,
  rootTitle: string,
  excludeId?: string,
) {
  const button = type === ResourceType.BUTTON;
  function visit(nodes: SysResNode[]): SysResParentOption[] {
    const items: SysResParentOption[] = [];
    for (const node of nodes) {
      if (
        node.sysResId === excludeId ||
        node.sysResType === ResourceType.BUTTON
      )
        continue;
      const folder = node.sysResType === ResourceType.FOLDER;
      const children = folder ? visit(node.children) : [];
      if (button ? folder && children.length === 0 : !folder) {
        continue;
      }
      items.push({
        children,
        disabled: button && folder,
        title: node.sysResName,
        value: node.sysResId,
      });
    }
    return items;
  }
  const children = visit(tree.children);
  return button
    ? children
    : [{ children, title: rootTitle, value: tree.rootId }];
}
