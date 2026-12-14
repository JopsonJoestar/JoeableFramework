export interface TreeNode<T> {
  key: string;
  value: string;
  title: string;
  row: T;
  children: TreeNode<T>[];
  disabled?: boolean;
}

interface BuildTreeOptions<T> {
  getId: (row: T) => string;
  getTitle: (row: T) => string;
  matches?: (row: T) => boolean;
  excludeId?: string;
}

export function buildTreeNodes<T extends { parentId: null | string }>(
  items: readonly T[],
  { getId, getTitle, matches, excludeId }: BuildTreeOptions<T>,
) {
  const nodes = new Map<string, TreeNode<T>>();
  for (const row of items) {
    const key = getId(row);
    nodes.set(key, {
      key,
      value: key,
      title: getTitle(row),
      row,
      children: [],
    });
  }
  const roots: TreeNode<T>[] = [];
  for (const item of nodes.values()) {
    const parent = item.row.parentId && nodes.get(item.row.parentId);
    if (parent) parent.children.push(item);
    else roots.push(item);
  }
  if (!matches && excludeId === undefined) return roots;

  // 排除整个分支，其他节点在筛选子级后保留命中项的祖先。
  function keep(item: TreeNode<T>) {
    if (item.key === excludeId) return false;
    item.children = item.children.filter((child) => keep(child));
    return item.children.length > 0 || !matches || matches(item.row);
  }
  return roots.filter((root) => keep(root));
}
