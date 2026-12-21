import type { TreeNode } from '../utils/tree-util';

import { ref, shallowRef } from 'vue';

import { loadTreeRows } from '../utils/tree-util';

type TreeGrid<T> = Parameters<typeof loadTreeRows<TreeNode<T>>>[0] & {
  getTreeExpandRecords(): TreeNode<T>[];
};

export function useTreeQuery<T>(
  grid: () => TreeGrid<T>,
  fetchRows: () => Promise<T[]>,
  build: (rows: T[]) => TreeNode<T>[],
) {
  const rows = shallowRef<T[]>([]);
  const failed = ref(false);
  const loading = ref(false);
  let expanded: string[] | undefined;

  function render() {
    return loadTreeRows(grid(), build(rows.value));
  }

  async function reload() {
    if (loading.value) return;
    const table = grid();
    // 失败后保留上次的展开记录。空数组表示用户主动收起了所有节点。
    if (!failed.value) {
      expanded =
        rows.value.length > 0
          ? table.getTreeExpandRecords().map((node) => node.key)
          : undefined;
    }
    failed.value = false;
    loading.value = true;
    try {
      rows.value = await fetchRows();
      await loadTreeRows(table, build(rows.value), expanded);
    } catch {
      failed.value = true;
      rows.value = [];
      await table.loadData([]);
    } finally {
      loading.value = false;
    }
  }

  return { rows, failed, loading, reload, render };
}
