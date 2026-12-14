import { describe, expect, it } from 'vitest';

import { buildTreeNodes } from '../src/utils/tree-util';

describe('构建树节点', () => {
  it('保留命中节点的可见祖先以及服务端排序，允许从非根组织开始', () => {
    const items = [
      { id: 'a', parentId: 'outside' },
      { id: 'd', parentId: 'a' },
      { id: 'c', parentId: 'a' },
      { id: 'b', parentId: 'c' },
    ];
    const options = {
      getId: (row: (typeof items)[number]) => row.id,
      getTitle: (row: (typeof items)[number]) => row.id,
    };
    const all = buildTreeNodes(items, options);
    expect(all[0]?.children.map((node) => node.key)).toEqual(['d', 'c']);
    const result = buildTreeNodes(items, {
      ...options,
      matches: (row) => row.id === 'b',
    });
    const parents = buildTreeNodes(items, { ...options, excludeId: 'c' });
    expect(parents[0]?.children.map((node) => node.key)).toEqual(['d']);
    expect(result).toMatchObject([
      { key: 'a', children: [{ key: 'c', children: [{ key: 'b' }] }] },
    ]);
  });

  it('排除角色及整支下级，即使下级先出现且命中筛选也不能成为上级', () => {
    const rows = [
      { id: 'child', parentId: 'current' },
      { id: 'current', parentId: 'root' },
      { id: 'root', parentId: null },
    ];
    const nodes = buildTreeNodes(rows, {
      getId: (row) => row.id,
      getTitle: (row) => row.id,
      matches: (row) => row.id === 'child',
      excludeId: 'current',
    });
    expect(nodes).toEqual([]);
  });

  it('子节点可先于父节点返回，保留原始对象并独立生成控件字段', () => {
    const child = Object.freeze({
      id: '001001',
      parentId: '001',
      name: '入库组',
    });
    const parent = Object.freeze({ id: '001', parentId: null, name: '公司' });
    const tree = buildTreeNodes([child, parent], {
      getId: (row) => row.id,
      getTitle: (row) => `${row.name} · ${row.id}`,
    });
    const node = tree[0]?.children[0];
    expect(node).toMatchObject({
      key: '001001',
      value: '001001',
      title: '入库组 · 001001',
      children: [],
    });
    expect(node?.row).toBe(child);
    expect(tree[0]?.row).toBe(parent);
  });

  it('组织编码保留前导零和命中节点的祖先', () => {
    const orgs = [
      { code: '001', parentId: null },
      { code: '001001', parentId: '001' },
      { code: '001002', parentId: '001' },
    ];
    const rows = buildTreeNodes(orgs, {
      getId: (row) => row.code,
      getTitle: (row) => row.code,
      matches: (row) => row.code.includes('001002'),
    });
    expect(rows[0]?.key).toBe('001');
    expect(rows[0]?.children.map((child) => child.key)).toEqual(['001002']);
  });
});
