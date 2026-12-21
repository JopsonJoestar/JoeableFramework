import type { TaskScan } from '../src/api/locin/job-act/model';
import type { PendingPutaway } from '../src/api/locin/job-put/model';

import { describe, expect, it } from 'vitest';

import { decimal, left, scaled } from '../src/utils/decimal';
import { submissionKey } from '../src/utils/submission-key';
import {
  addScans,
  fromScan,
  pieceFor,
  qtyFor,
  receiptLines,
} from '../src/views/locin/job-act/locin-job-act-measure';
import {
  byPallet,
  needsRebinding,
} from '../src/views/locin/shared/putaway/locin-putaway-draft';

const scan: TaskScan = {
  locinJobTaskItemId: 't1',
  skuCode: 'SKU',
  skuName: 'Test',
  skuId: 's1',
  shipperId: 'own',
  shipperName: 'Owner',
  taskQty: '100',
  taskPiece: '1',
  quantity: '100',
  qtyUnit: '007',
  pieceUnit: '120',
  packId: 'p1',
  decimalPlaces: 0,
};

describe('收货折算与品质登记', () => {
  it('按任务比例正反换算并保留六位小数', () => {
    expect(pieceFor(scan, '96')).toBe('0.96');
    expect(pieceFor(scan, '4')).toBe('0.04');
    expect(pieceFor(scan, '105')).toBe('1.05');
    expect(qtyFor(scan, '0.96')).toBe('96');
    expect(pieceFor({ ...scan, taskPiece: 2 }, '25')).toBe('0.5');
    expect(
      pieceFor({ ...scan, taskPiece: undefined, pieceQuantity: 24 }, 6),
    ).toBe('0.25');
    expect(pieceFor({ ...scan, taskPiece: undefined }, 6)).toBeUndefined();
    expect(pieceFor({ ...scan, taskQty: 3, actQty: 1 }, 1)).toBe('0.333334');
    expect(decimal(scaled('999999999999.999999'))).toBe('999999999999.999999');
  });
  it('切换品质带出余量，实测值和件数累计无尾差', () => {
    const row = fromScan(scan);
    row.normal = '96';
    row.defective = left(row.quantity, row.normal);
    row.measured = { grossWeight: 20, volume: 2, area: 1 };
    const lines = receiptLines([row]);
    expect(lines).toMatchObject([
      {
        qcStatus: 'NORMAL',
        qty: '96',
        piece: '0.96',
        grossWeight: '19.2',
        volume: '1.92',
        area: '0.96',
      },
      {
        qcStatus: 'DEFECTIVE',
        qty: '4',
        piece: '0.04',
        grossWeight: '0.8',
        volume: '0.08',
        area: '0.04',
      },
    ]);
    row.normal = '94';
    expect(receiptLines([row]).map((l) => l.qty)).toEqual(['94', '4']);
    row.defective = '0';
    expect(receiptLines([row])).toHaveLength(1);
    expect(left('100', '105')).toBe('0');
  });
  it('按任务、托盘和品质累计，保留分批来源', () => {
    const inner = { ...scan, quantity: 10 };
    const rows = addScans(
      [],
      [
        inner,
        inner,
        { ...inner, palletNo: 'PL1' },
        { ...inner, locinJobTaskItemId: 't2' },
      ],
    );
    expect(rows.map((r) => r.normal)).toEqual(['20', '10', '10']);
    const first = rows[0];
    if (!first) throw new Error('Missing receipt');
    first.quality = 'DEFECTIVE';
    const next = addScans(rows, [inner]);
    expect(next[0]).toMatchObject({ normal: '20', defective: '10' });
  });
  it('相同内容重试不更换执行键，换数量必须更换', () => {
    const key = submissionKey();
    const first = key({ qty: 100, version: 2 });
    expect(key({ qty: 100, version: 2 })).toBe(first);
    expect(key({ qty: 101, version: 2 })).not.toBe(first);
  });
});

describe('托盘上架', () => {
  it('原托盘匹配散放残次品，分批实物需先换托或散放', () => {
    const source = {
      qty: '96',
      palletNo: 'PL1',
      originalPalletNo: 'PL1',
    } as PendingPutaway;
    const good = { source, qty: '60', palletNo: 'PL1', selected: true };
    const bad = {
      source: { ...source, palletNo: undefined, qty: '4' },
      qty: '4',
      selected: false,
    };
    expect(byPallet([good, bad], 'PL1')).toHaveLength(2);
    expect(needsRebinding([good, bad])).toBe(true);
    expect(needsRebinding([{ ...good, palletNo: 'PL2' }, bad])).toBe(false);
    expect(needsRebinding([{ ...good, qty: '96' }, bad])).toBe(false);
  });
});
