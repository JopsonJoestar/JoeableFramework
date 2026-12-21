import type { VbenFormProps, VbenFormSchema } from './form';

import { isReactive, nextTick, reactive } from 'vue';

import { afterEach, assert, describe, expect, it, vi } from 'vitest';

import {
  formValidation,
  getEnabledFilterSchema,
  initSetupVbenForm,
  queryFormOptions,
  useVbenForm,
} from './form';

const mocks = vi.hoisted(() => ({
  useGrid: vi.fn(),
  setupVbenForm: vi.fn(),
  setupVbenVxeTable:
    vi.fn<
      (config: { useVbenForm: (options: VbenFormProps) => void }) => void
    >(),
  useVbenForm: vi.fn<(options: VbenFormProps) => void>(),
}));

vi.mock('@vben/common-ui', () => ({
  setupVbenForm: mocks.setupVbenForm,
  useVbenForm: mocks.useVbenForm,
  z: {},
}));

vi.mock('@vben/locales', () => ({
  $t: (key: string) => key,
}));

vi.mock('@vben/plugins/vxe-table', () => ({
  setupVbenVxeTable: mocks.setupVbenVxeTable,
  useVbenVxeGrid: mocks.useGrid,
}));

vi.mock('antdv-next', () => ({ Button: {}, Image: {} }));

describe('表单布局', () => {
  it('编辑表单自动对齐标签，保留字段和联动回调', () => {
    const schema: VbenFormSchema[] = [
      { component: 'Input', fieldName: 'name' },
    ];
    const handleValuesChange = vi.fn();
    useVbenForm({ schema, handleValuesChange });
    const options = mocks.useVbenForm.mock.lastCall?.[0];
    expect(options).toMatchObject({
      layout: 'horizontal',
      commonConfig: { labelWidth: 'auto' },
      wrapperClass:
        'grid-cols-1 @[520px]:grid-cols-2 @[800px]:grid-cols-3 @[1080px]:grid-cols-4',
      showDefaultActions: false,
      scrollToFirstError: true,
    });
    expect(options?.schema).toBe(schema);
    expect(options?.handleValuesChange).toBe(handleValuesChange);
  });

  it('保留 Vben 对响应式配置中 schema 整体替换的监听', () => {
    const options = reactive({
      schema: [{ component: 'Input' as const, fieldName: 'name' }],
    });
    useVbenForm(options);
    const merged = mocks.useVbenForm.mock.lastCall?.[0];
    expect(isReactive(merged)).toBe(true);
    options.schema = [];
    expect(merged?.schema).toBe(options.schema);
  });

  it('页面可单独覆盖嵌套设置，不影响其他表单', () => {
    useVbenForm({
      commonConfig: { componentProps: { disabled: true } },
      wrapperClass: 'grid-cols-1',
      showDefaultActions: true,
      scrollToFirstError: false,
    });
    expect(mocks.useVbenForm.mock.lastCall?.[0]).toMatchObject({
      commonConfig: { labelWidth: 'auto', componentProps: { disabled: true } },
      wrapperClass: 'grid-cols-1',
      showDefaultActions: true,
      scrollToFirstError: false,
    });
    useVbenForm({ commonConfig: { labelWidth: 120 } });
    expect(mocks.useVbenForm.mock.lastCall?.[0].commonConfig).toEqual({
      labelWidth: 120,
    });
  });

  it('短查询可关闭折叠，启停选项保留数值编码', () => {
    useVbenForm({
      ...queryFormOptions,
      wrapperClass: 'grid-cols-1',
      showCollapseButton: false,
      schema: [getEnabledFilterSchema()],
    });
    expect(mocks.useVbenForm.mock.lastCall?.[0]).toMatchObject({
      wrapperClass: 'grid-cols-1',
      showDefaultActions: true,
      showCollapseButton: false,
      submitOnEnter: true,
      schema: [
        {
          component: 'Select',
          fieldName: 'enabled',
          componentProps: {
            allowClear: true,
            options: [{ value: 1 }, { value: 0 }],
          },
        },
      ],
    });
  });

  it('表格为查询提供宽度容器，保留页面的查询及表格配置', async () => {
    const { useVbenVxeGrid } = await import('./vxe-table');
    const formOptions = {
      schema: [getEnabledFilterSchema()],
      showCollapseButton: false,
    };
    useVbenVxeGrid({ formOptions, gridClass: 'stock-list' });
    expect(mocks.useGrid).toHaveBeenCalledWith({
      formClass: '@container',
      gridClass: 'stock-list',
      formOptions,
    });
  });

  it('表格查询由 Vben 折叠一行并在行尾显示操作，查询与重置保持代理处理', async () => {
    await import('./vxe-table');
    const grid = mocks.setupVbenVxeTable.mock.lastCall?.[0];
    assert.isDefined(grid);
    const handleSubmit = vi.fn();
    const handleReset = vi.fn();
    grid.useVbenForm({
      wrapperClass: 'grid-cols-1 md:grid-cols-2 lg:grid-cols-3',
      showCollapseButton: false,
      handleSubmit,
      handleReset,
    });
    expect(mocks.useVbenForm.mock.lastCall?.[0]).toMatchObject({
      commonConfig: { labelWidth: 'auto', componentProps: { class: 'w-full' } },
      wrapperClass:
        'grid-cols-1 @[500px]:grid-cols-2 @[740px]:grid-cols-3 @[980px]:grid-cols-4',
      compact: true,
      submitOnEnter: true,
      showDefaultActions: true,
      layout: 'horizontal',
      collapsed: true,
      collapsedRows: 1,
      showCollapseButton: true,
      collapseTriggerResize: true,
      actionLayout: 'rowEnd',
      actionButtonsReverse: true,
      scrollToFirstError: false,
      handleSubmit,
      handleReset,
    });
    useVbenForm({ schema: [] });
    const editor = mocks.useVbenForm.mock.lastCall?.[0];
    expect(editor).toMatchObject({ showDefaultActions: false, schema: [] });
    expect(editor?.submitOnEnter).toBeUndefined();
  });
});

describe('antdv-next form adapter', () => {
  it('keeps VbenTiptap on the standard Vue model protocol', async () => {
    await initSetupVbenForm();

    expect(mocks.setupVbenForm).toHaveBeenCalledWith(
      expect.objectContaining({
        config: expect.objectContaining({
          modelPropNameMap: expect.objectContaining({
            RichEditor: 'modelValue',
          }),
        }),
      }),
    );
  });
});

describe('请求级表单校验', () => {
  const container = document.createElement('div');

  afterEach(() => {
    container.replaceChildren();
    container.remove();
  });

  function createForm() {
    document.body.append(container);
    const input = document.createElement('input');
    const disabled = document.createElement('input');
    disabled.disabled = true;
    const hidden = document.createElement('input');
    hidden.checkVisibility = () => false;
    const fragment = document.createTextNode('');
    container.append(input, disabled, hidden, fragment);
    const controls = new Map<string, unknown>([
      ['disabled', disabled],
      ['extraOrgIds', { $el: fragment }],
      ['hidden', hidden],
      ['icon', { $el: fragment }],
      ['username', input],
    ]);
    const form = { values: {}, setFieldError: vi.fn() };
    const api = {
      isMounted: true,
      form,
      getFieldComponentRef: (name: string) => controls.get(name),
      scrollToFirstError: vi.fn(),
    } as unknown as Parameters<typeof formValidation>[0];
    return { api, form };
  }

  it('按别名和下标匹配控件，同一控件去重后只定位一次', async () => {
    const { api, form } = createForm();
    const config = formValidation(api, {
      sysUserCode: 'username',
      'routeMeta.icon': 'icon',
    });
    const remaining = config.onValidationError?.([
      { field: 'sysUserCode', message: '用户代码不能为空' },
      { field: 'routeMeta.icon', message: '图标无效' },
      { field: 'extraOrgIds[0]', message: '组织不可用' },
      { field: 'extraOrgIds[1]', message: '组织不可用' },
      { field: 'extraOrgIds[3]', message: '组织重复' },
    ]);
    expect(remaining).toEqual([]);
    expect(form.setFieldError.mock.calls).toEqual([
      ['username', '用户代码不能为空'],
      ['icon', '图标无效'],
      ['extraOrgIds', '组织不可用 · 组织重复'],
    ]);
    await nextTick();
    expect(api.scrollToFirstError).toHaveBeenCalledExactlyOnceWith('username');
  });

  it('仅回传表单级、隐藏、禁用和不存在的字段错误', () => {
    const { api, form } = createForm();
    const unbound = [null, 'hidden', 'disabled', 'missing'].map((field) => ({
      field,
      message: '请检查输入',
    }));
    expect(
      formValidation(api).onValidationError?.([
        ...unbound,
        { field: 'username', message: '用户代码无效' },
      ]),
    ).toEqual(unbound);
    expect(form.setFieldError).toHaveBeenCalledExactlyOnceWith(
      'username',
      '用户代码无效',
    );
  });

  it('独立表单互不干扰，同一表单只接收最后一次提交的结果', async () => {
    const first = createForm();
    const second = createForm();
    const stale = formValidation(first.api);
    const other = formValidation(second.api);
    const latest = formValidation(first.api);
    latest.onValidationError?.([{ field: 'username', message: '最新错误' }]);
    other.onValidationError?.([{ field: 'username', message: '另一表单' }]);
    expect(
      stale.onValidationError?.([{ field: 'username', message: '过期错误' }]),
    ).toEqual([]);
    first.api.isMounted = false;
    await nextTick();
    expect(first.form.setFieldError).toHaveBeenCalledExactlyOnceWith(
      'username',
      '最新错误',
    );
    expect(first.api.scrollToFirstError).not.toHaveBeenCalled();
    expect(second.form.setFieldError).toHaveBeenCalledExactlyOnceWith(
      'username',
      '另一表单',
    );
    expect(second.api.scrollToFirstError).toHaveBeenCalledTimes(1);
  });

  it('修改内容、关闭和重新挂载后均丢弃旧响应', () => {
    const { api, form } = createForm();
    const errors = [
      { field: 'username', message: '过期错误' },
      { field: null, message: '旧提示' },
    ];
    const beforeEdit = formValidation(api);
    form.values = { username: 'new' };
    expect(beforeEdit.onValidationError?.(errors)).toEqual([]);
    const beforeClose = formValidation(api);
    api.isMounted = false;
    expect(beforeClose.onValidationError?.(errors)).toEqual([]);
    api.isMounted = true;
    api.form = { ...api.form };
    expect(beforeClose.onValidationError?.(errors)).toEqual([]);
    expect(form.setFieldError).not.toHaveBeenCalled();
  });
});
