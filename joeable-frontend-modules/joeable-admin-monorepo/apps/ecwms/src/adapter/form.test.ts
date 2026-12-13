import { nextTick } from 'vue';

import { afterEach, describe, expect, it, vi } from 'vitest';

import { formValidation, initSetupVbenForm } from './form';

const mocks = vi.hoisted(() => ({
  setupVbenForm: vi.fn(),
}));

vi.mock('@vben/common-ui', () => ({
  setupVbenForm: mocks.setupVbenForm,
  useVbenForm: vi.fn(),
  z: {},
}));

vi.mock('@vben/locales', () => ({
  $t: (key: string) => key,
}));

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
      ['username', input],
      ['disabled', disabled],
      ['hidden', hidden],
      ['icon', { $el: fragment }],
      ['extraOrgIds', { $el: fragment }],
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
      { field: 'sysUserCode', message: '账号不能为空' },
      { field: 'routeMeta.icon', message: '图标无效' },
      { field: 'extraOrgIds[0]', message: '组织不可用' },
      { field: 'extraOrgIds[1]', message: '组织不可用' },
      { field: 'extraOrgIds[3]', message: '组织重复' },
    ]);
    expect(remaining).toEqual([]);
    expect(form.setFieldError.mock.calls).toEqual([
      ['username', '账号不能为空'],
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
        { field: 'username', message: '账号无效' },
      ]),
    ).toEqual(unbound);
    expect(form.setFieldError).toHaveBeenCalledExactlyOnceWith(
      'username',
      '账号无效',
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
