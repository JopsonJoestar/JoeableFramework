import type { FrozenItem } from '#/api/locner/frozen/model';
import type { MoveItem } from '#/api/locner/move/model';
import type { StockRow } from '#/api/stock/item/model';

import { describe, expect, it } from 'vitest';

import {
  available,
  invalidQuantity,
  lineFromRecord,
  selectStock,
} from './locner-transfer';

const stock: StockRow = {
  stockItemId: 'sku-one',
  stockQty: '100',
  usedQty: '20',
  frozenQty: '10',
  palletNo: 'P01',
  createId: null,
  createTime: null,
  createName: null,
  updateId: null,
  updateTime: null,
  updateName: null,
};

const source = {
  stockItemId: 'sku-one',
  stockOriginId: 'source',
  stockVersion: 0,
  skuCode: '001',
  skuName: '铅笔',
  qcStatus: 'NORMAL',
  qtyUnit: '001',
};

const move: MoveItem = {
  ...source,
  locnerMoveItemId: 'move',
  sourceWareBinId: 'a',
  sourceWareBinCode: 'A',
  targetWareBinId: 'b',
  targetWareBinCode: 'B',
  freeQty: '70',
  planQty: '30',
  moveQty: '8.000001',
  cancelQty: '11.999999',
};

const frozen: FrozenItem = {
  ...source,
  locnerFrozenItemId: 'freeze',
  wareBinCode: 'A',
  frozenQty: '25',
  unfrozenQty: '20',
};

describe('移仓和冻结明细', () => {
  it('扣除全部占用和冻结，优先使用服务端可操作量，保留最小计量精度', () => {
    expect(available(stock)).toBe('70');
    expect(available({ ...stock, freeQty: 0 })).toBe('0');
    expect(available({ ...stock, stockQty: '30.000001' })).toBe('0.000001');
  });

  it('增选来源保留原明细的手工调整，给新增来源带入可操作量和目标库位', () => {
    const edited = {
      ...lineFromRecord(move, true),
      quantity: '4',
      targetPalletNo: 'P02',
    };
    const lines = selectStock(
      [stock, { ...stock, stockItemId: 'sku-two' }],
      [edited],
      'default',
    );
    expect(lines[0]).toBe(edited);
    expect(lines[1]).toMatchObject({
      quantity: '70',
      targetPalletNo: 'P01',
      targetWareBinId: 'default',
    });
    expect(selectStock([], lines)).toStrictEqual([]);
  });

  it('执行只允许剩余计划量，解冻不得借用其他冻结单的数量', () => {
    const transfer = lineFromRecord(move);
    const release = lineFromRecord(frozen);
    expect(transfer.remaining).toBe('10');
    expect(lineFromRecord(move, true).remaining).toBe('70');
    expect(release.remaining).toBe('5');
    expect(invalidQuantity({ ...release, quantity: '5' }, true)).toBe(false);
    expect(invalidQuantity({ ...release, quantity: '5.000001' }, true)).toBe(
      true,
    );
    expect(invalidQuantity({ ...transfer, quantity: '0' }, true)).toBe(false);
    expect(invalidQuantity({ ...transfer, quantity: '0' }, false)).toBe(true);
    expect(invalidQuantity({ ...transfer, quantity: '0.0000001' }, true)).toBe(
      true,
    );
  });
});
