import type { AnalysisResult } from '../src/api/analysis/shared/query/model';

import { createApp } from 'vue';

import { afterEach, expect, it, vi } from 'vitest';

import { queryAnalysis } from '../src/api/analysis/shared/query';
import { useAnalysisStatistics } from '../src/hooks/use-analysis-statistics';

vi.mock('#/api/analysis/shared/query', () => ({ queryAnalysis: vi.fn() }));
vi.mock('#/services/warehouse-revision', () => ({
  warehouseRevision: { value: 1 },
}));
vi.mock('@joeable/core/hooks/use-sys-rights', () => ({
  useSysRights: () => ({ currentRights: { value: { sysRightsId: 'qa' } } }),
}));
vi.mock('@vben/stores', () => ({
  useAccessStore: () => ({ accessCodes: [] }),
}));

const api = vi.mocked(queryAnalysis);
let app: ReturnType<typeof createApp>;

function mount(ids: string[]) {
  const requests: {
    finish: (restricted?: boolean) => void;
    fail: () => void;
  }[] = [];
  api.mockImplementation(
    (_module, _view, params) =>
      new Promise<AnalysisResult>((resolve, reject) => {
        requests.push({
          fail: () => reject(new Error('failed')),
          finish: (restricted = false) =>
            resolve({
              warehouseId: String(params.warehouseId),
              warehouseName: 'QA',
              cutoff: 123,
              restricted,
              timeZone: 'UTC',
              today: '2026-02-01',
              startDate: '2026-01-02',
              endDate: '2026-01-31',
              pending: {},
              items: [],
              total: 0,
            }),
        });
      }),
  );
  let stats!: ReturnType<typeof useAnalysisStatistics>;
  app = createApp({
    setup() {
      stats = useAnalysisStatistics('stock', () => ({
        ids: [...ids],
        panels: [{ view: 'turnover' }],
        filters: {},
      }));
      return () => null;
    },
  });
  app.mount(document.createElement('div'));
  return { stats, requests };
}

afterEach(() => {
  app.unmount();
  api.mockReset();
});

it('首仓确定截止时间，重复提交、翻页和失败重试共用两个并发名额', async () => {
  const { stats, requests } = mount(['A', 'B', 'C', 'D']);
  void stats.refresh();
  expect(api).toHaveBeenCalledTimes(1);
  requests[0]?.finish();
  await vi.waitFor(() => expect(api).toHaveBeenCalledTimes(3));
  void stats.load('A', 'turnover', 2);
  void stats.load('A', 'turnover', 2);
  expect(api).toHaveBeenCalledTimes(3);
  requests[1]?.fail();
  await vi.waitFor(() => expect(api).toHaveBeenCalledTimes(4));
  expect(stats.results.B?.turnover?.failed).toBe(true);
  void stats.load('B', 'turnover');
  requests[2]?.finish(true);
  await vi.waitFor(() => expect(api).toHaveBeenCalledTimes(5));
  requests[3]?.finish();
  await vi.waitFor(() => expect(api).toHaveBeenCalledTimes(6));
  requests[4]?.finish();
  requests[5]?.finish();
  await vi.waitFor(() =>
    expect(stats.results.B?.turnover?.loading).toBe(false),
  );
  expect(stats.results.C?.turnover?.data?.restricted).toBe(true);
  expect(
    api.mock.calls.map((call) => {
      const { warehouseId, page, cutoff } = call[2];
      return [warehouseId, page, cutoff];
    }),
  ).toEqual([
    ['A', 1, undefined],
    ['B', 1, 123],
    ['C', 1, 123],
    ['D', 1, 123],
    ['A', 2, 123],
    ['B', 1, 123],
  ]);
});

it('切仓取消已发请求并跳过队列中的旧仓，晚到结果不能回填', async () => {
  const ids = ['A', 'B', 'C', 'D'];
  const { stats, requests } = mount(ids);
  requests[0]?.finish();
  await vi.waitFor(() => expect(api).toHaveBeenCalledTimes(3));
  ids.splice(0, ids.length, 'E');
  const refreshed = stats.refresh();
  expect(api.mock.calls[1]?.[3].aborted).toBe(true);
  expect(api.mock.calls[2]?.[3].aborted).toBe(true);
  requests[1]?.finish();
  await vi.waitFor(() => expect(api).toHaveBeenCalledTimes(4));
  expect(api.mock.calls[3]?.[2]).toMatchObject({
    warehouseId: 'E',
    cutoff: undefined,
  });
  requests[3]?.finish();
  await refreshed;
  requests[2]?.finish();
  await Promise.resolve();
  expect(Object.keys(stats.results)).toEqual(['E']);
  expect(stats.results.E?.turnover?.data?.warehouseId).toBe('E');
});
