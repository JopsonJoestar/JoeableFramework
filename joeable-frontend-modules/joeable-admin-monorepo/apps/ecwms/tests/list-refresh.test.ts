import { effectScope } from 'vue';

import { describe, expect, it, vi } from 'vitest';

import { usePageQuery } from '../src/hooks/use-page-query';
import { useTreeQuery } from '../src/hooks/use-tree-query';
import { buildTreeNodes, loadTreeRows } from '../src/utils/tree-util';

describe('列表刷新', () => {
  const page = { currentPage: 3, pageSize: 10 };
  const filters = { keyword: '仓库' };
  it('在 VXE 查询前等待网络，只提交最后一组筛选结果', async () => {
    const first = Promise.withResolvers<unknown>();
    const load = vi
      .fn()
      .mockReturnValueOnce(first.promise)
      .mockResolvedValueOnce({ items: ['new'], total: 21 })
      .mockRejectedValueOnce(new Error('offline'));
    const state = usePageQuery(load);
    const submitted = vi.fn().mockReturnValueOnce({}).mockReturnValue(filters);
    const { ajax } = state.proxyConfig(submitted);
    const $grid = { loadData: vi.fn() };
    const initial = { page, $grid };
    const latest = { page, $grid };
    const stale = ajax.beforeQuery(initial, { keyword: 'initial' });
    expect(await ajax.beforeQuery(latest)).toBe(true);
    expect(await ajax.query(latest)).toEqual({ items: ['new'], total: 21 });
    first.resolve({ items: ['old'], total: 27 });
    expect(await stale).toBe(false);
    expect(state.appliedFilters.value).toEqual(filters);
    expect(load.mock.calls[0]?.[1]).toEqual({ keyword: 'initial' });
    expect(load.mock.calls[1]?.[1]).toEqual(filters);
    expect($grid.loadData).not.toHaveBeenCalled();
    expect(await ajax.beforeQuery({ page, $grid })).toBe(false);
    expect(state.failed.value).toBe(true);
    expect($grid.loadData).toHaveBeenCalledExactlyOnceWith([]);
  });
  it.each(['success', 'error'])('忽略先结束的失效查询 %s', async (status) => {
    const first = Promise.withResolvers<unknown>();
    const last = Promise.withResolvers<unknown>();
    const fetch = vi
      .fn()
      .mockReturnValueOnce(first.promise)
      .mockReturnValueOnce(last.promise);
    const { query, failed, loadingRows } = usePageQuery(fetch);
    const $grid = { loadData: vi.fn() };
    const old = query({ page, $grid }, filters);
    const current = query({ page, $grid }, {});
    expect(fetch.mock.calls[0]?.[2].aborted).toBe(true);
    if (status === 'error') first.reject(new Error('offline'));
    else first.resolve({ items: ['stale'], total: 1 });
    await expect(old).rejects.toMatchObject({ name: 'AbortError' });
    expect(loadingRows.value).toBe(true);
    expect(failed.value).toBe(false);
    expect($grid.loadData).not.toHaveBeenCalled();
    last.resolve({ items: ['new'], total: 21 });
    await expect(current).resolves.toEqual({ items: ['new'], total: 21 });
    expect(loadingRows.value).toBe(false);
    expect(fetch).toHaveBeenCalledTimes(2);
  });

  it('补查与原查询共用信号，不能覆盖新查询，离开页面取消请求', async () => {
    const delayed = Promise.withResolvers<unknown>();
    const load = vi
      .fn()
      .mockResolvedValueOnce({ items: [], total: 20 })
      .mockReturnValueOnce(delayed.promise)
      .mockResolvedValueOnce({ items: ['new'], total: 22 })
      .mockResolvedValueOnce({ items: [], total: 0 });
    const scope = effectScope();
    const state = scope.run(() => usePageQuery(load));
    if (!state) throw new Error('missing scope');
    const $grid = { loadData: vi.fn() };
    const old = state.query({ page, $grid }, filters);
    await Promise.resolve();
    expect(load.mock.calls[1]?.[2]).toBe(load.mock.calls[0]?.[2]);
    await expect(state.query({ page, $grid }, filters)).resolves.toMatchObject({
      total: 22,
    });
    delayed.resolve({ items: ['old'], total: 20 });
    await expect(old).rejects.toMatchObject({ name: 'AbortError' });
    const disposed = state.query({ page, $grid }, filters);
    scope.stop();
    expect(load.mock.calls[3]?.[2].aborted).toBe(true);
    await expect(disposed).rejects.toMatchObject({ name: 'AbortError' });
    expect($grid.loadData).not.toHaveBeenCalled();
  });

  it('最后一页删除后按原条件读取有效页，空列表不补查', async () => {
    const load = vi
      .fn()
      .mockResolvedValueOnce({ items: [], total: 20 })
      .mockResolvedValueOnce({ items: ['last'], total: 20 })
      .mockResolvedValueOnce({ items: null, total: 0 });
    const { query } = usePageQuery(load);
    const $grid = { loadData: vi.fn() };
    expect(await query({ page, $grid }, filters)).toEqual({
      items: ['last'],
      total: 20,
    });
    expect(load).toHaveBeenLastCalledWith(
      { currentPage: 2, pageSize: 10 },
      filters,
      expect.any(AbortSignal),
    );
    expect(await query({ page, $grid }, filters)).toEqual({
      items: null,
      total: 0,
    });
    expect(load).toHaveBeenCalledTimes(3);
  });

  it('查询失败清除旧行，重试成功后恢复正常状态', async () => {
    const load = vi
      .fn()
      .mockRejectedValueOnce(new Error('offline'))
      .mockResolvedValueOnce({ items: ['row'], total: 21 });
    const { query, failed, loadingRows } = usePageQuery(load);
    const $grid = { loadData: vi.fn() };
    await expect(query({ page, $grid }, filters)).rejects.toThrow('offline');
    expect(failed.value).toBe(true);
    expect(loadingRows.value).toBe(false);
    expect($grid.loadData).toHaveBeenCalledExactlyOnceWith([]);
    await query({ page, $grid }, filters);
    expect(failed.value).toBe(false);
    expect(load).toHaveBeenLastCalledWith(
      page,
      filters,
      expect.any(AbortSignal),
    );
  });

  it('树形刷新去重，失败重试保留筛选和收起状态', async () => {
    const data = [
      { id: 'parent', parentId: null },
      { id: 'child', parentId: 'parent' },
    ];
    const fetchRows = vi.fn().mockResolvedValue(data);
    const grid = {
      getTreeExpandRecords: () => [],
      loadData: vi.fn(),
      setAllTreeExpand: vi.fn(),
      clearTreeExpand: vi.fn(),
      setTreeExpand: vi.fn(),
      getRowById: vi.fn(),
    };
    let keyword = '';
    const tree = useTreeQuery<(typeof data)[number]>(
      () => grid,
      fetchRows,
      (rows) =>
        buildTreeNodes(rows, {
          getId: (row) => row.id,
          getTitle: (row) => row.id,
          matches: (row) => row.id.includes(keyword),
        }),
    );
    await Promise.all([tree.reload(), tree.reload()]);
    expect(fetchRows).toHaveBeenCalledOnce();
    expect(grid.setAllTreeExpand).toHaveBeenCalledOnce();
    keyword = 'child';
    await tree.render();
    fetchRows.mockRejectedValueOnce(new Error('offline'));
    await tree.reload();
    expect(tree.failed.value).toBe(true);
    expect(grid.loadData).toHaveBeenLastCalledWith([]);
    await tree.reload();
    expect(tree.failed.value).toBe(false);
    expect(grid.clearTreeExpand).toHaveBeenCalledOnce();
    expect(grid.setAllTreeExpand).toHaveBeenCalledTimes(2);
    expect(grid.loadData).toHaveBeenLastCalledWith([
      expect.objectContaining({
        key: 'parent',
        children: [expect.objectContaining({ key: 'child' })],
      }),
    ]);
  });

  it('仅恢复仍在树中的节点，全部收起后刷新保持收起', async () => {
    const rows = [{ id: 'a' }, { id: 'b' }];
    const grid = {
      loadData: vi.fn(),
      setAllTreeExpand: vi.fn(),
      clearTreeExpand: vi.fn(),
      setTreeExpand: vi.fn(),
      getRowById: (id: string) => rows.find((row) => row.id === id),
    };
    await loadTreeRows(grid, rows, ['removed', 'b']);
    expect(grid.setTreeExpand).toHaveBeenCalledExactlyOnceWith([rows[1]], true);
    await loadTreeRows(grid, rows, []);
    expect(grid.clearTreeExpand).toHaveBeenCalledTimes(2);
    expect(grid.setAllTreeExpand).not.toHaveBeenCalled();
    await loadTreeRows(grid, rows);
    expect(grid.setAllTreeExpand).toHaveBeenCalledExactlyOnceWith(true);
  });
});
