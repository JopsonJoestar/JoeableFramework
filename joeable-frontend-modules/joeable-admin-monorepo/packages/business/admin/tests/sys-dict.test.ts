import type { JoeDictItem } from '@joeable/ui';

import type { Component } from 'vue';

import { createApp, h, nextTick, ref } from 'vue';

import { createSysDictSource } from '@joeable/core/services/sys-dict-source';
import {
  getDictTagColor,
  getDictTagProps,
  joeDictKey,
  JoeDictSelect,
  JoeDictTag,
  useJoeDict,
} from '@joeable/ui';
import { afterEach, assert, describe, expect, it, vi } from 'vitest';

import SysDictBadges from '../src/views/basedata/sys-dict/components/sys-dict-badges.vue';
import SysDictColorPicker from '../src/views/basedata/sys-dict/components/sys-dict-color-picker.vue';

vi.mock('@joeable/core/locales', () => ({
  $t: (key: string) => key,
}));

const items: JoeDictItem[] = [
  { code: '01', label: '空运', color: 'blue', enabled: true },
  { code: '1', label: '陆运', color: null, enabled: false },
  { code: 'C', label: '海运', color: 'green', enabled: true },
];

describe('会话内字典加载', () => {
  it('合并同行和同批字典，命中缓存后仅刷新指定字典', async () => {
    const fetch = vi.fn(async (_codes: string[]) => ({ A: items, B: [] }));
    const source = createSysDictSource(fetch);
    const first = source.load('A');
    expect(source.load('A')).toBe(first);
    expect(source.loading.has('A')).toBe(true);
    await Promise.all([first, source.load('B')]);
    await source.load('A');
    expect(fetch).toHaveBeenCalledExactlyOnceWith(['A', 'B']);
    expect(source.items.get('A')).toEqual(items);
    expect(source.loading.size).toBe(0);
    source.refresh('A');
    await source.load('A');
    expect(fetch).toHaveBeenLastCalledWith(['A']);
    expect(fetch).toHaveBeenCalledTimes(2);
  });

  it('切换身份或刷新后，先前的响应不能覆盖新数据', async () => {
    for (const reset of [true, false]) {
      let finish = () => {};
      const first = new Promise<Record<string, JoeDictItem[]>>((resolve) => {
        finish = () => resolve({ A: [] });
      });
      const source = createSysDictSource(
        vi.fn().mockReturnValueOnce(first).mockResolvedValue({ A: items }),
      );
      const old = source.load('A');
      await Promise.resolve();
      if (reset) source.clear();
      await source.load('A', true);
      finish();
      await old;
      expect(source.items.get('A')).toEqual(items);
      source.clear();
      expect(source.items.size).toBe(0);
    }
  });

  it('请求失败允许再试，取消尚未发出的请求', async () => {
    const fetch = vi
      .fn()
      .mockRejectedValueOnce(new Error('offline'))
      .mockResolvedValue({ A: items });
    const source = createSysDictSource(fetch);
    const previous = source.load('other');
    source.clear();
    await previous;
    expect(fetch).not.toHaveBeenCalled();
    await source.load('A');
    expect(source.loading.size).toBe(0);
    expect(source.items.has('A')).toBe(false);
    await source.load('A');
    expect(source.items.get('A')).toEqual(items);
  });
});

describe('字典组件', () => {
  const container = document.createElement('div');
  let app: ReturnType<typeof createApp>;
  function mountDict(
    source: ReturnType<typeof createSysDictSource> | undefined,
    component: Component,
    props?: Record<string, unknown>,
  ) {
    app = createApp(component, props);
    if (source) app.provide(joeDictKey, source);
    app.mount(container);
  }

  afterEach(() => {
    app.unmount();
    container.remove();
  });

  it.each([
    [true, true, false, ['common.status.builtIn']],
    [true, true, true, ['common.status.builtIn']],
    [false, true, false, ['common.status.custom']],
    [false, true, true, ['common.status.custom', 'common.status.enabled']],
    [false, false, false, ['common.status.custom', 'common.status.disabled']],
    [false, false, true, ['common.status.custom', 'common.status.disabled']],
  ] as const)(
    '字典来源及状态标签 fixed=%s enabled=%s showEnabled=%s',
    (fixed, enabled, showEnabled, expected) => {
      mountDict(undefined, SysDictBadges, {
        dict: { fixed, enabled },
        showEnabled,
      });
      expect([...container.children].map((tag) => tag.textContent)).toEqual(
        expected,
      );
    },
  );

  it('编码精确匹配，停用项仅回显，明细改码或删除后回退原值', async () => {
    const code = ref('SHIP');
    const source = createSysDictSource(async () => ({
      SHIP: items,
      EMPTY: [],
    }));
    let dict: ReturnType<typeof useJoeDict> | undefined;
    mountDict(source, {
      setup() {
        dict = useJoeDict(code);
        return () =>
          h('div', [
            h(JoeDictTag, { dictCode: code.value, code: '01' }),
            h(JoeDictTag, { dictCode: code.value, code: '1', text: true }),
            h(JoeDictTag, { dictCode: code.value, code: null }),
          ]);
      },
    });
    await source.load('SHIP');
    await nextTick();
    expect(container.textContent).toBe('空运陆运');
    expect(dict?.options.value).toEqual([
      { value: '01', label: '空运' },
      { value: 'C', label: '海运' },
    ]);
    expect(dict?.getColor('01')).toBe('blue');
    expect(dict?.getLabel('1')).toBe('陆运');
    code.value = 'EMPTY';
    await nextTick();
    await source.load('EMPTY');
    expect(container.textContent).toBe('011');
  });

  it('空编码默认留白，可指定占位文案，未知编码按原值回显', async () => {
    const source = createSysDictSource(async () => ({ SHIP: [] }));
    mountDict(source, {
      render: () =>
        h('div', [
          h(JoeDictTag, { dictCode: 'SHIP' }),
          h(JoeDictTag, { dictCode: 'SHIP', code: '', text: true }),
          h(JoeDictTag, {
            dictCode: 'SHIP',
            code: null,
            placeholder: '未指定',
          }),
          h(JoeDictTag, { dictCode: 'SHIP', code: '-' }),
          h(JoeDictTag, { dictCode: 'SHIP', code: '0' }),
        ]),
    });
    await source.load('SHIP');
    await nextTick();
    expect(container.textContent).toBe('未指定-0');
  });

  it('按原生类型匹配标签和颜色，保留零值、负数和前导零', async () => {
    const source = createSysDictSource(async () => ({
      MIXED: [
        { code: 0, label: '暂存', color: 'blue', enabled: true },
        { code: -100, label: '作废', color: null, enabled: false },
        { code: 1, label: '收入', color: 'green', enabled: true },
        ...items,
      ],
    }));
    await source.load('MIXED');
    mountDict(source, {
      setup() {
        const dict = useJoeDict('MIXED');
        expect(dict.getColor(1)).toBe('green');
        expect(dict.getColor('1')).toBeNull();
        expect(dict.getLabel('0')).toBe('0');
        return () =>
          h(
            'div',
            [0, -100, 1, '1', '01', -2].map((code) =>
              h(JoeDictTag, { dictCode: 'MIXED', code, placeholder: '未指定' }),
            ),
          );
      },
    });
    expect(container.textContent).toBe('暂存作废收入陆运空运-2');
    expect(container.querySelector('.ant-tag-blue')?.textContent).toBe('暂存');
    expect(container.querySelector('.opacity-60')?.textContent).toBe('作废');
  });

  it.each([false, true])(
    '数字选项按类型限制范围和禁用，选中零值保持数字类型，multiple=%s',
    async (multiple) => {
      const source = createSysDictSource(async () => ({
        STATUS: [
          { code: -100, label: '作废', color: null, enabled: true },
          { code: 0, label: '暂存', color: null, enabled: true },
          { code: '0', label: '未知', color: null, enabled: true },
          { code: 70, label: '装车完成', color: null, enabled: true },
        ],
      }));
      await source.load('STATUS');
      const update = vi.fn();
      document.body.append(container);
      mountDict(source, JoeDictSelect, {
        dictCode: 'STATUS',
        allowedCodes: [-100, 0, 70],
        disabledCodes: [-100, '0'],
        multiple,
        modelValue: multiple ? [70] : 70,
        open: true,
        virtual: false,
        'onUpdate:modelValue': update,
      });
      await vi.waitFor(() => {
        expect(document.querySelectorAll('[role="option"]')).toHaveLength(3);
      });
      const options = document.querySelectorAll<HTMLElement>('[role="option"]');
      expect(container.textContent).toContain('装车完成');
      expect(options[0]?.getAttribute('aria-disabled')).toBe('true');
      options[0]?.click();
      expect(update).not.toHaveBeenCalled();
      options[1]?.click();
      expect(update).toHaveBeenCalledExactlyOnceWith(multiple ? [70, 0] : 0);
    },
  );

  it('内置颜色使用预设色，非法颜色回退默认，统计插槽保留零值', async () => {
    const source = createSysDictSource(async () => ({ SHIP: items }));
    await source.load('SHIP');
    mountDict(source, {
      render: () =>
        h('div', [
          h(JoeDictTag, { dictCode: 'SHIP', code: '01' }, () => h('span', '0')),
          h(JoeDictTag, { dictCode: 'SHIP', code: '1' }),
          h(JoeDictTag, { dictCode: 'SHIP', code: '' }),
        ]),
    });
    expect(getDictTagColor('volcano')).toBe('volcano');
    expect(getDictTagColor('geekblue')).toBe('geekblue');
    for (const color of [
      null,
      undefined,
      'default',
      '__proto__',
      '#fff',
      '#12345678',
      'rgb(1,2,3)',
    ]) {
      expect(getDictTagColor(color)).toBeUndefined();
    }
    expect(container.querySelectorAll('.ant-tag')).toHaveLength(2);
    expect(container.querySelector('.ant-tag-blue')?.textContent).toBe('空运0');
    expect(container.querySelector('.opacity-60')?.textContent).toBe('陆运');
  });

  it.each([false, true])(
    '字典加载完成后允许选择，按单选和多选契约返回编码，multiple=%s',
    async (multiple) => {
      const source = createSysDictSource(async () => ({ SHIP: items }));
      const disabled = ref(false);
      const update = vi.fn();
      document.body.append(container);
      mountDict(source, {
        render: () =>
          h(JoeDictSelect, {
            dictCode: 'SHIP',
            disabled: disabled.value,
            multiple,
            modelValue: multiple ? ['01'] : '01',
            open: true,
            virtual: false,
            'onUpdate:modelValue': update,
          }),
      });
      const input = () =>
        container.querySelector<HTMLInputElement>('[role="combobox"]');
      expect(input()?.disabled).toBe(true);
      await source.load('SHIP');
      await nextTick();
      expect(input()?.disabled).toBe(false);
      await vi.waitFor(() => {
        expect(document.querySelectorAll('[role="option"]')).toHaveLength(2);
      });
      const options = document.querySelectorAll<HTMLElement>('[role="option"]');
      options[1]?.click();
      expect(update).toHaveBeenCalledExactlyOnceWith(
        multiple ? ['01', 'C'] : 'C',
      );
      disabled.value = true;
      await nextTick();
      expect(input()?.disabled).toBe(true);
    },
  );

  it('自定义颜色用实色背景和高对比度文字，不额外请求调色板', async () => {
    const fetch = vi.fn(async () => ({
      SHIP: items.map((item) => ({ ...item, color: '#112233' })),
    }));
    const source = createSysDictSource(fetch);
    mountDict(source, JoeDictTag, { dictCode: 'SHIP', code: '01' });
    await source.load('SHIP');
    await nextTick();
    expect(fetch).toHaveBeenCalledExactlyOnceWith(['SHIP']);
    const tag = container.querySelector<HTMLElement>('.ant-tag');
    expect(tag?.textContent).toBe('空运');
    const expected = document.createElement('span').style;
    expected.backgroundColor = '#112233';
    expected.color = '#fff';
    expect(tag?.style.backgroundColor).toBe(expected.backgroundColor);
    expect(tag?.style.color).toBe(expected.color);
    expect(getDictTagProps('#ffEE00')).toMatchObject({
      color: '#ffEE00',
      style: { color: '#000' },
    });
  });

  it('调色板加载失败保留原色，重试后按后端顺序和名称切换、手填及清除', async () => {
    const fetch = vi
      .fn(async () => ({
        SYS_DICT_COLOR: [
          { code: 'lime', label: '青柠', color: 'lime', enabled: true },
          { code: 'blue', label: '海蓝', color: 'blue', enabled: true },
        ],
      }))
      .mockRejectedValueOnce(new Error('offline'));
    const source = createSysDictSource(fetch);
    const color = ref<null | string>('blue');
    mountDict(source, {
      render: () =>
        h(SysDictColorPicker, {
          modelValue: color.value,
          'onUpdate:modelValue': (next: null | string) => {
            color.value = next;
          },
        }),
    });
    await source.load('SYS_DICT_COLOR');
    await nextTick();
    expect(color.value).toBe('blue');
    const button = (label: string) =>
      [...container.querySelectorAll('button')].find((el) =>
        el.textContent?.replaceAll(/\s/g, '').includes(label),
      );
    button('common.action.retry')?.click();
    await vi.waitFor(() => expect(container.textContent).toContain('海蓝'));
    expect(fetch).toHaveBeenCalledTimes(2);
    expect(container.textContent).toMatch(/青柠.*海蓝/s);
    expect(button('海蓝')?.getAttribute('aria-pressed')).toBe('true');
    button('青柠')?.click();
    await nextTick();
    expect(color.value).toBe('lime');
    const input = container.querySelector('input[placeholder="#RRGGBB"]');
    assert.instanceOf(input, HTMLInputElement);
    for (const value of ['#12', '#12AbCd']) {
      input.value = value;
      input.dispatchEvent(new Event('input', { bubbles: true }));
      await nextTick();
      expect(input.value).toBe(value);
      expect(getDictTagColor(color.value)).toBe(
        value === '#12' ? undefined : value,
      );
    }
    button('admin.sysDict.clearColor')?.click();
    await nextTick();
    expect(color.value).toBeNull();
    expect(input.value).toBe('');
    expect(
      button('admin.sysDict.defaultColor')?.getAttribute('aria-pressed'),
    ).toBe('true');
  });

  it('只提供范围内的选项，已选停用项和禁用项不能重新选择', async () => {
    const source = createSysDictSource(async () => ({ SHIP: items }));
    await source.load('SHIP');
    document.body.append(container);
    mountDict(source, JoeDictSelect, {
      dictCode: 'SHIP',
      allowedCodes: ['01'],
      disabledCodes: ['01'],
      modelValue: '1',
      open: true,
      virtual: false,
    });
    await vi.waitFor(() => {
      const options = document.querySelectorAll('[role="option"]');
      expect([...options].map((option) => option.textContent)).toEqual([
        '空运',
        '陆运',
      ]);
      expect(
        [...options].every(
          (option) => option.getAttribute('aria-disabled') === 'true',
        ),
      ).toBe(true);
    });
  });

  it.each([
    {
      multiple: false,
      modelValue: '1',
      expectedLabels: ['陆运'],
      clearedValue: undefined,
    },
    {
      multiple: true,
      modelValue: ['01', '1', 'old'],
      expectedLabels: ['空运', '陆运', 'old'],
      clearedValue: [],
    },
  ])(
    '单选和多选保留旧值，清空使用约定的值类型，multiple=$multiple',
    async ({ multiple, modelValue, expectedLabels, clearedValue }) => {
      const source = createSysDictSource(async () => ({ SHIP: items }));
      await source.load('SHIP');
      const update = vi.fn();
      const props = {
        allowClear: true,
        dictCode: 'SHIP',
        multiple,
        modelValue,
        'onUpdate:modelValue': update,
      };
      document.body.append(container);
      mountDict(source, JoeDictSelect, props);
      await nextTick();
      expect(container.querySelector('[role="combobox"]')).not.toBeNull();
      for (const label of expectedLabels) {
        expect(container.textContent).toContain(label);
      }
      const clearButton = container.querySelector<HTMLButtonElement>(
        'button.ant-select-clear',
      );
      assert.isNotNull(clearButton);
      clearButton.click();
      expect(update).toHaveBeenCalledExactlyOnceWith(clearedValue);
    },
  );
});
