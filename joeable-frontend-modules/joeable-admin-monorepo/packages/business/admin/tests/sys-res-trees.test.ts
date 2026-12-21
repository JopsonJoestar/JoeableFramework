import { describe, expect, it, vi } from 'vitest';

import { getSysResTreeOptions } from '../src/api/rights/sys-role-auth';
import { useSysResTrees } from '../src/hooks/use-sys-res-trees';

vi.mock('../src/api/rights/sys-role-auth', () => ({
  getSysResTreeOptions: vi.fn(),
}));
vi.mock('@vben/locales', () => ({
  $te: (key: string) => key === 'admin.sysRes.tree.SYS_RES_WEB_TREE',
  $t: (key: string) =>
    key === 'admin.sysRes.tree.SYS_RES_WEB_TREE' ? 'Web console' : key,
}));

describe('资源树选项', () => {
  it('优先选择网页树，保留服务端顺序，缺少翻译时使用服务端名称', async () => {
    const { treeOptions, defaultTreeOption, loadTreeOptions } =
      useSysResTrees();
    vi.mocked(getSysResTreeOptions).mockResolvedValueOnce([
      { code: 'External_01', label: '扩展终端', website: false },
      { code: 'SYS_RES_WEB_TREE', label: '网页后台', website: true },
    ]);
    await loadTreeOptions();
    expect(treeOptions.value).toEqual([
      { label: '扩展终端', value: 'External_01', website: false },
      { label: 'Web console', value: 'SYS_RES_WEB_TREE', website: true },
    ]);
    expect(defaultTreeOption.value).toBe(treeOptions.value[1]);
  });

  it('各页面独立加载，缺少网页树时选择首项，空列表不设置默认树', async () => {
    const resources = useSysResTrees();
    const grants = useSysResTrees();
    vi.mocked(getSysResTreeOptions)
      .mockResolvedValueOnce([
        { code: 'PDA', label: '手持终端', website: false },
        { code: 'External_01', label: '扩展终端', website: false },
      ])
      .mockResolvedValueOnce([]);
    await resources.loadTreeOptions();
    await grants.loadTreeOptions();
    expect(resources.defaultTreeOption.value?.value).toBe('PDA');
    expect(grants.treeOptions.value).toEqual([]);
    expect(grants.defaultTreeOption.value).toBeUndefined();
  });

  it('请求失败交由页面处理，重试成功后更新选项和默认树', async () => {
    const { treeOptions, defaultTreeOption, loadTreeOptions } =
      useSysResTrees();
    const failure = new Error('加载失败');
    vi.mocked(getSysResTreeOptions)
      .mockRejectedValueOnce(failure)
      .mockResolvedValueOnce([
        { code: 'SYS_RES_WEB_TREE', label: '网页后台', website: true },
      ]);
    await expect(loadTreeOptions()).rejects.toBe(failure);
    expect(treeOptions.value).toEqual([]);
    expect(defaultTreeOption.value).toBeUndefined();
    await loadTreeOptions();
    expect(defaultTreeOption.value?.value).toBe('SYS_RES_WEB_TREE');
  });
});
