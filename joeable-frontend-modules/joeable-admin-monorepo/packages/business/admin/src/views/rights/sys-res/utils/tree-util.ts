import type {
  ResourceTypeCode,
  SysResManageNode,
  SysResNode,
  SysResTree,
} from '../../../../api/rights/sys-res/model';

import { resolveAppIcon } from '@joeable/core/adapter/icons';

import { ResourceType } from '../../../../api/rights/sys-res/model';

export interface SysResTreeFilter {
  enabled?: boolean;
  keyword: string;
  type?: ResourceTypeCode;
}

export interface SysResTreeRow extends SysResManageNode {
  icon?: string;
  hasChildren: boolean;
  blocked: boolean;
  children: SysResTreeRow[];
}

export function filterSysResTree(
  nodes: SysResManageNode[],
  filter: SysResTreeFilter,
) {
  const keyword = filter.keyword.toLowerCase();
  function visit(items: SysResManageNode[], blocked: boolean): SysResTreeRow[] {
    const result: SysResTreeRow[] = [];
    for (const item of items) {
      const children = visit(item.children, blocked || !item.enabled);
      const matches =
        (filter.enabled === undefined || item.enabled === filter.enabled) &&
        (!filter.type || item.sysResType === filter.type) &&
        (!keyword ||
          [
            item.sysResName,
            item.routeName,
            item.routePath,
            item.component,
            item.permission,
          ].some((text) => text?.toLowerCase().includes(keyword)));
      if (matches || children.length > 0) {
        result.push({
          ...item,
          icon: resolveAppIcon(item.routeMeta?.icon),
          blocked,
          hasChildren: item.children.length > 0,
          children,
        });
      }
    }
    return result;
  }
  return visit(nodes, false);
}

// 仅处理本次提交的 JSON，其他资源字段和业务冲突仍由服务端校验。
export function prepareSysResIcons(
  nodes: unknown[],
  parent = '',
): string | undefined {
  for (const item of nodes) {
    if (!item || typeof item !== 'object') continue;
    const name =
      'sysResName' in item && typeof item.sysResName === 'string'
        ? item.sysResName
        : '';
    const path = parent ? `${parent} / ${name}` : name;
    const meta = 'routeMeta' in item && item.routeMeta;
    if (
      meta &&
      typeof meta === 'object' &&
      'icon' in meta &&
      meta.icon !== null &&
      meta.icon !== undefined &&
      meta.icon !== ''
    ) {
      const icon = resolveAppIcon(meta.icon);
      if (!icon) return path;
      meta.icon = icon;
    }
    if ('children' in item && Array.isArray(item.children)) {
      const invalid = prepareSysResIcons(item.children, path);
      if (invalid !== undefined) return invalid;
    }
  }
  return undefined;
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
