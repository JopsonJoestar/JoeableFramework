import { describe, expect, it } from 'vitest';

import {
  numeric,
  payload,
  proportional,
  sumLines,
} from './locin-document-draft';
describe('入库单据', () => {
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
      locinStatus: 60,
      locinExtJson: { flag: false },
      items: [{ itemExtJson: {}, taskQty: '5', actQty: '5', putQty: '5' }],
    });
    expect(data).not.toHaveProperty('locinStatus');
    expect(data.locinExtJson.flag).toBe(false);
    expect(data.items[0]).not.toHaveProperty('actQty');
    expect(data.items[0]).not.toHaveProperty('putQty');
  });
});
