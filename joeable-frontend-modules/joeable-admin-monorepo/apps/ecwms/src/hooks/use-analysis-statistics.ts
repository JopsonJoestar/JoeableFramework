import type {
  AnalysisResult,
  Filters,
  Module,
  View,
} from '#/api/analysis/shared/query/model';

import {
  onActivated,
  onDeactivated,
  onMounted,
  onScopeDispose,
  reactive,
  ref,
  watch,
} from 'vue';

import { useAccessStore } from '@vben/stores';
import { isEqual } from '@vben/utils';

import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { useDocumentVisibility } from '@vueuse/core';

import { queryAnalysis } from '#/api/analysis/shared/query';
import { warehouseRevision } from '#/services/warehouse-revision';

// 同仓多单位的 30 天到期分布应尽量在同一页展示。
export function pageSize(view: View) {
  return view === 'expiry' ? 200 : 20;
}
export interface Panel {
  view: View;
  params?: Filters;
  key?: string;
}
interface Section {
  data?: AnalysisResult;
  failed?: boolean;
  loading: boolean;
}
export function useAnalysisStatistics(
  module: Module,
  config: () => { ids: string[]; panels: Panel[]; filters: Filters },
) {
  const { currentRights } = useSysRights();
  const access = useAccessStore();
  const results = reactive<Record<string, Record<string, Section>>>({});
  const cutoff = ref<number>();
  const pending = new Map<
    string,
    { controller: AbortController; extra: Filters; page: number }
  >();
  // 首屏、翻页和单仓重试共用周转查询名额，其他区块互不等待。
  const waiting: (() => void)[] = [];
  let running = 0;
  let refreshing = false;
  let active = true;
  let updated = 0;
  let revision = 0;
  let generation = 0;
  let request: ReturnType<typeof config>;
  function clear() {
    generation++;
    refreshing = false;
    pending.forEach(({ controller }) => controller.abort());
    pending.clear();
    for (const id of Object.keys(results)) Reflect.deleteProperty(results, id);
    cutoff.value = undefined;
    updated = 0;
  }
  async function load(id: string, key: string, page = 1, extra: Filters = {}) {
    const panel = request.panels.find((p) => (p.key ?? p.view) === key);
    if (!panel || !request.ids.includes(id)) return;
    const token = `${id}/${key}`;
    const current = pending.get(token);
    if (current?.page === page && isEqual(current.extra, extra)) return;
    current?.controller.abort();
    const controller = new AbortController();
    pending.set(token, { controller, extra, page });
    results[id] ??= {};
    const group = results[id];
    if (!group) return;
    group[key] = { loading: true };
    const turnover = panel.view === 'turnover';
    try {
      if (turnover) {
        if (running < 2) running++;
        else await new Promise<void>((resolve) => waiting.push(resolve));
        if (controller.signal.aborted) return;
      }
      const data = await queryAnalysis(
        module,
        panel.view,
        {
          ...request.filters,
          ...panel.params,
          ...extra,
          warehouseId: id,
          cutoff: cutoff.value,
          page,
          pageSize: pageSize(panel.view),
        },
        controller.signal,
      );
      if (controller.signal.aborted) return;
      cutoff.value ??= data.cutoff;
      if (data.restricted) {
        for (const [name, row] of Object.entries(group))
          if (name !== 'pending') {
            pending.get(`${id}/${name}`)?.controller.abort();
            row.data = undefined;
            row.loading = false;
          }
      }
      group[key] = { data, loading: false };
    } catch {
      if (!controller.signal.aborted)
        group[key] = { failed: true, loading: false };
    } finally {
      if (pending.get(token)?.controller === controller) pending.delete(token);
      if (turnover) {
        const next = waiting.shift();
        if (next) next();
        else running--;
      }
    }
  }
  async function refresh() {
    const next = config();
    if (
      refreshing &&
      revision === warehouseRevision.value &&
      isEqual(request, next)
    )
      return;
    clear();
    request = next;
    refreshing = true;
    const batch = generation;
    revision = warehouseRevision.value;
    updated = Date.now();
    const tasks = request.ids.flatMap((id) =>
      request.panels.map((panel) => () => load(id, panel.key ?? panel.view)),
    );
    // 由首个成功区块取得服务端统一截止时间，失败区块可以独立重试。
    while (tasks.length > 0 && !cutoff.value) {
      await tasks.shift()?.();
      if (batch !== generation) return;
    }
    await Promise.all(tasks.map((run) => run()));
    if (batch === generation) refreshing = false;
  }
  function resume() {
    active = true;
    if (Date.now() - updated > 60_000 || revision !== warehouseRevision.value)
      void refresh();
  }
  watch(useDocumentVisibility(), (v) => {
    if (active && v === 'visible') resume();
  });
  watch(
    [() => currentRights.value?.sysRightsId, () => access.accessCodes],
    () => {
      clear();
      if (active) void refresh();
    },
  );
  onMounted(resume);
  onActivated(resume);
  onDeactivated(() => {
    active = false;
  });
  onScopeDispose(clear);
  return { results, load, refresh, cutoff, clear };
}
