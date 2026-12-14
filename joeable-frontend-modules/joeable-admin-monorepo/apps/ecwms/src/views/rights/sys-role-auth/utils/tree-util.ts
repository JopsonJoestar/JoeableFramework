import type { SysResNode } from '#/api/rights/sys-res/model';

import { ResourceType } from '#/api/rights/sys-res/model';

export function buildSysRoleAuthGroups(
  nodes: SysResNode[],
  selected: Set<string>,
  changes?: Set<string>,
) {
  const groups: {
    node: SysResNode;
    depth: number;
    buttons: SysResNode[];
    selectedButtons: number;
  }[] = [];
  function visit(items: SysResNode[], depth: number) {
    for (const node of items) {
      if (node.sysResType === ResourceType.BUTTON) continue;
      if (node.sysResType === ResourceType.FOLDER) {
        const start = groups.length;
        groups.push({ node, depth, buttons: [], selectedButtons: 0 });
        visit(node.children, depth + 1);
        if (changes && groups.length === start + 1) groups.pop();
        continue;
      }
      const buttons = changes
        ? node.children.filter((btn) => changes.has(btn.sysResId))
        : node.children;
      if (changes && !changes.has(node.sysResId) && buttons.length === 0)
        continue;
      groups.push({
        node,
        depth,
        buttons,
        selectedButtons: node.children.filter((btn) =>
          selected.has(btn.sysResId),
        ).length,
      });
    }
  }
  visit(nodes, 0);
  return groups;
}
