import { createApp, nextTick } from 'vue';

import { assert, expect, it, vi } from 'vitest';

import { queryFormOptions, useVbenForm } from '../src/adapter/form';

it('查询表单通过 Vben 原生按钮展开和收起，保留已填写的条件', async () => {
  const [Form, api] = useVbenForm({
    ...queryFormOptions,
    commonConfig: { labelWidth: 80 },
    schema: ['warehouse', 'keyword', 'status', 'batch'].map((fieldName) => ({
      fieldName,
      component: 'VbenInput' as const,
      label: fieldName,
    })),
  });
  const root = document.createElement('div');
  const app = createApp(Form);
  try {
    document.body.append(root);
    app.mount(root);
    const grid = root.querySelector<HTMLElement>('form .grid');
    assert.isNotNull(grid);
    // DOM 测试环境没有排版引擎，给原生表单提供四列两行的测量结果。
    grid.style.gridTemplateRows = '34px 34px';
    const actions = grid.lastElementChild;
    assert.isNotNull(actions);
    vi.spyOn(actions, 'getBoundingClientRect').mockReturnValue(
      new DOMRect(0, 42, 240, 34),
    );
    const toggle = actions.querySelector<HTMLElement>('.vben-link');
    assert.isNotNull(toggle);
    const fields = () =>
      [...grid.children].filter(
        (el) => el.querySelector('input') && !el.classList.contains('hidden'),
      );
    await vi.waitFor(() => expect(fields()).toHaveLength(3));
    toggle.click();
    await nextTick();
    expect(fields()).toHaveLength(4);
    await api.setFieldValue('batch', 'QA-01');
    toggle.click();
    await nextTick();
    expect(fields()).toHaveLength(3);
    expect(await api.getValues()).toMatchObject({ batch: 'QA-01' });
  } finally {
    app.unmount();
    root.remove();
    vi.restoreAllMocks();
  }
});
