import type { LocoutOrderDetail } from '#/api/locout/order/model';

import { describe, expect, it } from 'vitest';

import {
  draft,
  numeric,
  payload,
  proportional,
  sumLines,
} from './locout-document-draft';
describe('出库单据', () => {
  it('订单复制移除历史关联标记，全量下达按累计差额承接尾差', () => {
    const order = {
      locoutOrderId: 'O1',
      locoutOrderNo: 'OUT',
      locoutStatus: 15,
      expressNo: 'D1',
      version: 3,
      items: [
        {
          locoutOrderItemId: 'I',
          orderQty: '3',
          orderPiece: '1',
          taskQty: '2',
          availableQty: '1',
          taskPiece: '0.666666',
        },
      ],
    } as LocoutOrderDetail;
    const copy = draft('order', order, true);
    expect(copy).not.toHaveProperty('locoutOrderId');
    expect(copy).not.toHaveProperty('expressNo');
    expect(copy.items[0]).not.toHaveProperty('locoutOrderItemId');
    const job = payload('job', draft('job', order));
    expect(job.items[0]).toMatchObject({
      locoutOrderItemId: 'I',
      taskQty: '1',
      taskPiece: '0.333334',
    });
  });
  it('进度列接受接口数值和高精度字符串，保留零值', () => {
    expect(numeric(100)).toBe('100');
    expect(numeric(0)).toBe('0');
    expect(numeric('100.060000')).toBe('100.06');
    expect(numeric()).toBeUndefined();
  });
  it('按本次下达量同比折算件重，保留六位小数', () => {
    expect(proportional('1', '96', '100')).toBe('0.96');
    expect(proportional('20', '4', '100')).toBe('0.8');
    expect(proportional('1', '2', '3')).toBe('0.666667');
    expect(proportional('999999999999.999999', '1', '1')).toBe(
      '999999999999.999999',
    );
  });
  it('不同主单位分别合计', () => {
    expect(
      sumLines(
        [
          { orderQty: '0.1', qtyUnit: '007', itemExtJson: {} },
          { orderQty: '0.2', qtyUnit: '007', itemExtJson: {} },
          { orderQty: '2', qtyUnit: '035', itemExtJson: {} },
        ],
        'orderQty',
        'qtyUnit',
      ),
    ).toBe('0.3 007 · 2 035');
  });
  it('保存作业仅发送可写字段，审计、状态与累计量均由服务端确定', () => {
    const data = payload('job', {
      locoutStatus: 60,
      locoutExtJson: { flag: false },
      items: [{ itemExtJson: {}, taskQty: '5', planQty: '5', loadQty: '5' }],
    });
    expect(data).not.toHaveProperty('locoutStatus');
    expect(data.locoutExtJson.flag).toBe(false);
    expect(data.items[0]).not.toHaveProperty('planQty');
    expect(data.items[0]).not.toHaveProperty('loadQty');
  });
});
