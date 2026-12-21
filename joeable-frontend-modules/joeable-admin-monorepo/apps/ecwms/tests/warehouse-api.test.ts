import { beforeEach, expect, it, vi } from 'vitest';

import { locinJobApi } from '../src/api/locin/job';
import { locinJobActApi } from '../src/api/locin/job-act';
import { locinJobPlanApi } from '../src/api/locin/job-plan';
import { locinJobPutApi } from '../src/api/locin/job-put';
import { locinOrderApi } from '../src/api/locin/order';
import { batchCreateJobs, locoutJobApi } from '../src/api/locout/job';
import { reallocate } from '../src/api/locout/job-pick';
import { locoutOrderApi } from '../src/api/locout/order';
import { stockTabs } from '../src/views/stock/item/stock-item-tabs';

const client = vi.hoisted(() => ({ get: vi.fn(), post: vi.fn() }));
vi.mock('@joeable/core/api/request', () => ({ requestClient: client }));

beforeEach(() => {
  vi.clearAllMocks();
});

it.each([
  ['/locin/order', locinOrderApi, 'locinOrderId'],
  ['/locin/job', locinJobApi, 'locinJobId'],
  ['/locout/order', locoutOrderApi, 'locoutOrderId'],
  ['/locout/job', locoutJobApi, 'locoutJobId'],
] as const)(
  '订单和作业使用各自的详情主键及撤审参数 %s',
  async (path, api, id) => {
    const { signal } = new AbortController();
    await api.detail('42', true, signal);
    expect(client.get).toHaveBeenCalledWith(`${path}/get-by-id`, {
      params: { [id]: '42', edit: true },
      signal,
    });
    await api.change('42', 3, 'withdraw');
    expect(client.post).toHaveBeenCalledWith(`${path}/audit`, {
      [id]: '42',
      version: 3,
      audit: false,
    });
  },
);

it('出库来源订单只改变新建作业的请求，批量分配提交订单版本', async () => {
  const data = { locoutOrderId: '42', version: 3 };
  await locoutJobApi.save(false, data);
  await locoutJobApi.save(true, data);
  await locoutJobApi.save(false, {});
  await batchCreateJobs([data]);
  expect(client.post.mock.calls).toEqual([
    ['/locout/job/create-from-order', data],
    ['/locout/job/update-by-id', data],
    ['/locout/job/create', {}],
    ['/locout/job/batch-create', { items: [data] }],
  ]);
});

it('入库作业的实收、计划、上架记录按页签独立查询', async () => {
  const { signal } = new AbortController();
  const config = { params: { locinJobId: '42' }, signal };
  await locinJobActApi.receipts('42', signal);
  await locinJobPlanApi.plans('42', signal);
  await locinJobPutApi.puts('42', signal);
  expect(client.get.mock.calls).toEqual([
    ['/locin/job-act/records', config],
    ['/locin/job-plan/list', config],
    ['/locin/job-put/records', config],
  ]);
});

it('出库重新分配使用拣货明细和指定库存', async () => {
  const input = {
    adjustReason: '调整库位',
    eventKey: 'reallocate-1',
    locoutJobPickItemId: '7',
    stocks: [{ stockItemId: '9', qty: '1.50' }],
    version: 1,
  };
  await reallocate(input);
  expect(client.post).toHaveBeenCalledWith(
    '/locout/job-pick/reallocate',
    input,
  );
});

it.each([
  ['summary', 'Item:Page', '/stock/item/page'],
  ['details', 'Item:Details', '/stock/item/details'],
  ['origins', 'Origin:Page', '/stock/origin/page'],
  ['events', 'Event:Page', '/stock/event/page'],
] as const)('库存页签 %s 的授权与查询对应', async (tab, permission, path) => {
  const { signal } = new AbortController();
  const params = { warehouseId: '1', page: 1, pageSize: 20 };
  expect(stockTabs[tab].permission).toBe(permission);
  await stockTabs[tab].query(params, signal);
  expect(client.get).toHaveBeenCalledWith(path, { params, signal });
});
