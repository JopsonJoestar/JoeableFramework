import type { LocinOrderDetail } from '../src/api/locin/order/model';

import { afterEach, beforeEach, expect, it, vi } from 'vitest';

import { useLocinOrderPrint } from '../src/views/locin/order/use-locin-order-print';

const { post, permissions, resolve, warning } = vi.hoisted(() => ({
  post: vi.fn(),
  permissions: new Set<string>(),
  resolve: vi.fn(() => ({ href: '/#/designer/report-preview?runId=result' })),
  warning: vi.fn(),
}));
vi.mock('@joeable/core/api/request', () => ({ requestClient: { post } }));
vi.mock('@joeable/core/hooks/use-sys-rights', () => ({
  useSysRights: () => ({
    hasPermission: (code: string) => permissions.has(code),
  }),
}));
vi.mock('@joeable/core/locales', () => ({ $t: (key: string) => key }));
vi.mock('vue-router', () => ({ useRouter: () => ({ resolve }) }));
vi.mock('antdv-next', () => ({ message: { warning } }));

const order: LocinOrderDetail = {
  locinOrderId: 'id',
  locinOrderNo: 'IN-1',
  locinType: '01',
  locinStatus: 10,
  warehouseId: 'wh',
  entrusterId: 'client',
  bonded: false,
  version: 1,
  warehouseName: '测试仓',
  entrusterName: '委托人',
  items: [],
  totals: [],
};
const popup = { close: vi.fn(), location: { replace: vi.fn() }, opener: null };
beforeEach(() => {
  vi.clearAllMocks();
  vi.stubGlobal(
    'open',
    vi.fn(() => popup),
  );
  permissions.add('Ecwms:Locin:Order:Print');
  permissions.add('Ecwms:Locin:Order:GetById');
});
afterEach(() => vi.unstubAllGlobals());

it('入库订单交给公共预览，进行中的点击只运行一次', async () => {
  const { printOrder, printing } = useLocinOrderPrint();
  post.mockResolvedValueOnce({ runId: 'result' });
  const first = printOrder(order);
  expect(printing.value).toBe(true);
  await Promise.all([first, printOrder(order)]);
  expect(post).toHaveBeenCalledExactlyOnceWith(
    '/designer/sys-report/run-by-code',
    { reportCode: 'ECWMS_LOCIN_ORDER', parameters: { locinOrderId: 'id' } },
  );
  expect(resolve).toHaveBeenCalledWith({
    name: 'ReportPreview',
    query: { runId: 'result' },
  });
  expect(popup.location.replace).toHaveBeenCalledWith(
    '/#/designer/report-preview?runId=result',
  );
  expect(window.open).toHaveBeenCalledOnce();
  expect(printing.value).toBe(false);
});
it.each(['Print', 'GetById'])(
  '缺少 %s 或未审核时不打开窗口',
  async (action) => {
    const { printOrder } = useLocinOrderPrint();
    await printOrder({ ...order, locinStatus: 0 });
    permissions.delete(`Ecwms:Locin:Order:${action}`);
    await printOrder(order);
    expect(window.open).not.toHaveBeenCalled();
    expect(post).not.toHaveBeenCalled();
  },
);
it('被浏览器拦截时不运行报表，服务端拒绝时关闭空窗口', async () => {
  const { printOrder, printing } = useLocinOrderPrint();
  vi.mocked(window.open).mockReturnValueOnce(null);
  await printOrder(order);
  expect(warning).toHaveBeenCalledWith('designer.allowPopup');
  expect(post).not.toHaveBeenCalled();
  post.mockRejectedValueOnce(new Error('拒绝'));
  await printOrder(order);
  expect(popup.close).toHaveBeenCalledOnce();
  expect(printing.value).toBe(false);
  expect(resolve).not.toHaveBeenCalled();
});
