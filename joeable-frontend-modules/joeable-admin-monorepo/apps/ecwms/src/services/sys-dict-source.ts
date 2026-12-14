import type { JoeDictItem, JoeDictSource } from '@joeable/ui';

import { shallowReactive } from 'vue';

export function createSysDictSource(
  fetchOptions: (codes: string[]) => Promise<Record<string, JoeDictItem[]>>,
) {
  const items = shallowReactive(new Map<string, JoeDictItem[]>());
  const loading = shallowReactive(new Set<string>());
  const pending = new Map<string, Promise<void>>();
  let batch: Promise<void> | undefined;

  function load(code: string, refresh = false): Promise<void> {
    const existing = pending.get(code);
    if (!refresh && existing) return existing;
    if (!refresh && items.has(code)) return Promise.resolve();

    // 同一轮渲染中的行、搜索框和抽屉共用一次请求。
    batch ??= Promise.resolve().then(async () => {
      const request = batch;
      batch = undefined;
      const codes = [...pending.keys()].filter(
        (key) => pending.get(key) === request,
      );
      if (codes.length === 0) return;
      try {
        const result = await fetchOptions(codes);
        for (const key of codes) {
          if (pending.get(key) === request) {
            const values = result[key];
            items.set(key, Array.isArray(values) ? values : []);
          }
        }
      } catch {
        // 请求层统一提示，失败不缓存空结果，已加载的数据继续用于回显。
      } finally {
        for (const key of codes) {
          if (pending.get(key) === request) {
            pending.delete(key);
            loading.delete(key);
          }
        }
      }
    });
    pending.set(code, batch);
    loading.add(code);
    return batch;
  }

  function clear() {
    pending.clear();
    loading.clear();
    items.clear();
  }

  function refresh(code?: string) {
    const keys = new Set([...items.keys(), ...pending.keys()]);
    for (const key of keys) {
      if (code === undefined || key === code) void load(key, true);
    }
  }

  return { items, loading, load, clear, refresh } satisfies JoeDictSource & {
    clear: () => void;
  };
}
