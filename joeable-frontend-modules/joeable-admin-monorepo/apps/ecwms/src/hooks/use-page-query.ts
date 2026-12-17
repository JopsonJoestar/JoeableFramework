import type { PageResult } from '@vben/types';

import { onScopeDispose, ref, shallowRef } from 'vue';

interface Page {
  currentPage: number;
  pageSize: number;
}

interface PageContext<T> {
  page: Page;
  $grid: { loadData(rows: T[]): unknown };
}

export function usePageQuery<F, T>(
  fetchPage: (
    page: Page,
    filters: F,
    signal: AbortSignal,
  ) => Promise<PageResult<T>>,
) {
  const appliedFilters = shallowRef<F>();
  const failed = ref(false);
  const loadingRows = ref(false);
  let sequence = 0;
  let pending: AbortController | undefined;

  onScopeDispose(() => {
    sequence++;
    pending?.abort();
  }, true);

  async function query({ page, $grid }: PageContext<T>, filters: F) {
    appliedFilters.value = filters;
    const id = ++sequence;
    pending?.abort();
    pending = new AbortController();
    const { signal } = pending;
    failed.value = false;
    loadingRows.value = true;
    try {
      let result = await fetchPage(page, filters, signal);
      signal.throwIfAborted();
      const lastPage = Math.max(1, Math.ceil(result.total / page.pageSize));
      // VXE 会修正超出的页码，补查与原查询使用相同的条件和取消信号。
      if (result.total > 0 && page.currentPage > lastPage) {
        result = await fetchPage(
          { ...page, currentPage: lastPage },
          filters,
          signal,
        );
        signal.throwIfAborted();
      }
      return result;
    } catch (error) {
      // 拒绝已失效的查询，避免 VXE 用旧记录和总数覆盖新页。
      signal.throwIfAborted();
      failed.value = true;
      await $grid.loadData([]);
      throw error;
    } finally {
      if (id === sequence) {
        pending = undefined;
        loadingRows.value = false;
      }
    }
  }

  function proxyConfig(submitted: () => F) {
    // VXE 在 ajax.query 返回前忽略新的翻页和查询。网络等待放在 beforeQuery，
    // 只让仍然有效的请求进入表格提交阶段，记录与总数按本次代理参数配对。
    const results = new WeakMap<PageContext<T>, PageResult<T>>();
    return {
      showLoading: false,
      ajax: {
        async beforeQuery(params: PageContext<T>, initial?: F) {
          try {
            const result = await query(params, { ...initial, ...submitted() });
            results.set(params, result);
            return true;
          } catch {
            return false;
          }
        },
        query: (params: PageContext<T>) => Promise.resolve(results.get(params)),
      },
    };
  }

  // 只保留表格行的加载遮罩，让用户在请求期间仍可改条件、翻页或重置。
  const gridClass = '[&.is--loading::before]:hidden';
  return { appliedFilters, query, proxyConfig, gridClass, failed, loadingRows };
}
