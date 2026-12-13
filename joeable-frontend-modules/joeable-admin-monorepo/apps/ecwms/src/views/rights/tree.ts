export interface TreeItem<T> {
  key: string;
  value: string;
  title: string;
  row: T;
  children: TreeItem<T>[];
  disabled?: boolean;
}

export function buildTree<T extends { parentId: null | string }>(
  items: T[],
  identify: (row: T) => string,
  title: (row: T) => string,
  matches: (row: T) => boolean = () => true,
  excludeBranch?: string,
) {
  const nodes = new Map<string, TreeItem<T>>();
  for (const row of items) {
    const key = identify(row);
    nodes.set(key, { key, value: key, title: title(row), row, children: [] });
  }
  const roots: TreeItem<T>[] = [];
  for (const item of nodes.values()) {
    const parent = item.row.parentId && nodes.get(item.row.parentId);
    if (parent) parent.children.push(item);
    else roots.push(item);
  }
  function keep(item: TreeItem<T>) {
    if (item.key === excludeBranch) return false;
    item.children = item.children.filter((child) => keep(child));
    return item.children.length > 0 || matches(item.row);
  }
  return roots.filter((root) => keep(root));
}
