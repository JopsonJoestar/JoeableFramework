import type { PlanSource, TaskResult } from '#/api/locout/job-task';
import type { LocoutJobTaskItemRow } from '#/api/locout/job/model';

import { describe, expect, it } from 'vitest';

import { confirmLines, eligible } from './selection';

describe('按所选任务安排拣货计划', () => {
  it('只确认成功项并保持执行顺序、版本和库存来源精度', () => {
    const line: TaskResult = {
      locoutJobTaskItemId: 'T2',
      version: 8,
      success: true,
      fingerprint: 'f',
      taskQty: '60',
      qtyUnit: '035',
    };
    const stock: PlanSource = {
      stockItemId: 'S',
      stockOriginId: 'O',
      wareBinCode: 'A01',
      availableQty: '100',
      receiveTime: '2026-01-01',
      qty: '0.000001',
    };
    expect(
      confirmLines([
        line,
        { ...line, success: false, locoutJobTaskItemId: 'failed' },
        {
          ...line,
          manual: true,
          locoutJobTaskItemId: 'T1',
          taskQty: '0.000001',
          sources: [stock, { ...stock, stockItemId: 'unused', qty: '0' }],
        },
      ]),
    ).toEqual([
      { locoutJobTaskItemId: 'T2', version: 8, fingerprint: 'f' },
      {
        locoutJobTaskItemId: 'T1',
        version: 8,
        fingerprint: 'f',
        stocks: [{ stockItemId: 'S', qty: '0.000001' }],
      },
    ]);
  });
  it('已分配、已入波和已拣行不能重复安排', () => {
    const task = {
      locoutStatus: 10,
      taskQty: '100',
      planQty: '0',
      pickQty: '0',
    } as LocoutJobTaskItemRow;
    expect(eligible(task, false)).toBe(true);
    expect(eligible({ ...task, locoutJobWaveId: 'W' }, false)).toBe(false);
    const planned = { ...task, locoutStatus: 20, planQty: '100.000000' };
    expect(eligible(planned, false)).toBe(false);
    expect(eligible(planned, true)).toBe(true);
    expect(eligible({ ...planned, pickQty: '0.000001' }, true)).toBe(false);
  });
});
