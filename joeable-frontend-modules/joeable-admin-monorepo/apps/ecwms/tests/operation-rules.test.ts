import { describe, expect, it } from 'vitest';

import menu from '../src/resources/rule.json';
import {
  configOf,
  dailyTime,
  reorder,
  schedule,
  stepOf,
} from '../src/views/rule/shared/configuration/rule-config';
import { sample } from '../src/views/rule/shared/configuration/rule-samples';

describe('仓储作业规则', () => {
  it('步骤换序保留顺序号范围且不修改原草稿', () => {
    const first = stepOf({
      ruleCode: 'EXPIRY',
      ruleOrder: 10,
      missingExpiryPolicy: 'LAST',
      enabled: true,
    });
    const second = stepOf({
      ruleCode: 'EXACT',
      measureDimension: 'QUANTITY',
      ruleOrder: 30,
      enabled: true,
    });
    const source = [first, second];
    expect(reorder(source, 1, 0)).toEqual([
      { ...second, ruleOrder: 10 },
      { ...first, ruleOrder: 30 },
    ]);
    expect(first.ruleOrder).toBe(10);
    expect(first.ruleParams).toEqual({});
    expect(second.ruleParams).toEqual({});
    expect(reorder(source, 0, -1)).toBe(source);
  });
  it('停用步骤和空值配置不丢失，复制移除主键和审计信息', () => {
    const item = stepOf({
      ruleCode: 'PLATFORM',
      ruleOrder: 20,
      values: ['A'],
      group: false,
      enabled: false,
    });
    expect(item.ruleParams).toEqual({ values: ['A'], group: false });
    const original = {
      ruleName: '波次',
      warehouseId: 'WH',
      rulePriority: 0,
      ruleId: 'ID',
      version: 3,
      items: [item],
      enabled: true,
      skuId: 'S',
    };
    const next = configOf(original, original.items, 'wave');
    expect(next).not.toHaveProperty('ruleId');
    expect(next).not.toHaveProperty('version');
    expect(next).not.toHaveProperty('skuId');
    expect(next.rulePriority).toBe(0);
    expect(next.items[0]?.enabled).toBe(false);
  });
  it('空时间为手工，多时间按小时排序', () => {
    expect(dailyTime('0 5 0,9,11 * * *')).toEqual({
      minute: 5,
      hours: [0, 9, 11],
    });
    expect(dailyTime('0 5 12 * * MON')).toEqual({ minute: 0, hours: [] });
    expect(schedule([], 0)).toBeUndefined();
    expect(schedule([11, 0, 9], 5)).toBe('0 5 0,9,11 * * *');
  });
  it('试算示例保留来源、完整包装证据及可编辑的独立订单', () => {
    const context = {
      warehouseId: 'wh',
      skuId: 's',
      carrierId: 'c',
      entrusterId: 'e',
      shipperId: 'o',
      bonded: false,
    };
    const stocks = sample('pick', context, 1, 'bin');
    expect(stocks).toMatchObject({
      source: 'SIM-0001',
      wareBinId: 'bin',
      qty: 100,
      usedQty: 20,
      frozenQty: 10,
      cartons: 2,
      cartonQty: 24,
    });
    expect(sample('put', context, 1, 'bin')).toMatchObject({
      planned: true,
      qty: 40,
      wareBinId: 'bin',
    });
    const orders = Array.from({ length: 150 }, (_, i) =>
      sample('wave', context, i + 1),
    );
    expect(new Set(orders.map((row) => row.orderNo)).size).toBe(150);
    expect(orders[0]).toMatchObject({
      audited: true,
      grouped: false,
      entrusterId: 'e',
      carrierId: 'c',
    });
  });
  it('三个菜单各自具有独立的七项操作权限', () => {
    const menus = menu.children.flatMap((root) => root.children);
    expect(menus.map((m) => m.routeName)).toEqual([
      'PutRule',
      'PickRule',
      'WaveRule',
    ]);
    const rights = menus.flatMap((m) => [
      m.permission,
      ...m.children.map((c) => c.permission),
    ]);
    expect(new Set(rights).size).toBe(24);
    for (const item of rights)
      expect(item).toMatch(/^Ecwms:Rule:(Pick|Put|Wave)Rule:[A-Za-z]+$/);
  });
});
