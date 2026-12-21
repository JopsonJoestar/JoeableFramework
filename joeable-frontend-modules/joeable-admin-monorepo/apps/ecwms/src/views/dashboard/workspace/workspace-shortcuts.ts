import type { MenuRecordRaw } from '@vben/types';

export function workspaceGroups(
  menus: MenuRecordRaw[],
  canOpen: (path: string) => boolean,
) {
  const groups: { name: string; items: MenuRecordRaw[] }[] = [];
  const seen = new Set<string>();
  function visit(nodes: MenuRecordRaw[], group: string) {
    for (const node of nodes) {
      if (node.show === false || node.disabled) continue;
      if (node.children?.length) {
        visit(node.children, group || node.name);
        continue;
      }
      if (
        !node.path.startsWith('/') ||
        seen.has(node.path) ||
        !canOpen(node.path)
      )
        continue;
      seen.add(node.path);
      let section = groups.find((item) => item.name === group);
      if (!section) {
        section = { name: group, items: [] };
        groups.push(section);
      }
      section.items.push(node);
    }
  }
  visit(menus, '');
  return groups;
}
