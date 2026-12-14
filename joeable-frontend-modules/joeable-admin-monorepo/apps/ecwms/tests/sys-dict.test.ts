import type { JoeDictItem } from '@joeable/ui';

import { createApp, h, nextTick, ref } from 'vue';

import {
  dictColorClass,
  joeDictKey,
  JoeDictSelect,
  JoeDictTag,
  useJoeDict,
} from '@joeable/ui';
import { afterEach, describe, expect, it, vi } from 'vitest';

import { createSysDictSource } from '../src/services/sys-dict-source';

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
  afterEach(() => {
    app.unmount();
    container.remove();
  });

  it('编码精确匹配，停用项仅回显，明细改码或删除后回退原值', async () => {
    const code = ref('SHIP');
    const source = createSysDictSource(async () => ({
      SHIP: items,
      EMPTY: [],
    }));
    let dict: ReturnType<typeof useJoeDict> | undefined;
    app = createApp({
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
    app.provide(joeDictKey, source);
    app.mount(container);
    await source.load('SHIP');
    await nextTick();
    expect(container.textContent).toBe('空运陆运—');
    expect(dict?.options.value).toEqual([
      { value: '01', label: '空运' },
      { value: 'C', label: '海运' },
    ]);
    expect(dict?.getColor('01')).toBe('blue');
    expect(dict?.getLabel('1')).toBe('陆运');
    expect(dictColorClass('__proto__')).toBe(dictColorClass(null));
    code.value = 'EMPTY';
    await nextTick();
    await source.load('EMPTY');
    expect(container.textContent).toBe('011—');
  });

  it.each([false, true])(
    '单选和多选保留旧值，清空使用约定的值类型，multiple=%s',
    async (multiple) => {
      const source = createSysDictSource(async () => ({ SHIP: items }));
      await source.load('SHIP');
      const update = vi.fn();
      const props = {
        allowClear: true,
        dictCode: 'SHIP',
        multiple,
        modelValue: multiple ? ['01', '1', 'old'] : '1',
        'onUpdate:modelValue': update,
      };
      app = createApp(JoeDictSelect, props);
      app.provide(joeDictKey, source);
      document.body.append(container);
      app.mount(container);
      await nextTick();
      const trigger = container.querySelector('[data-slot="select-trigger"]');
      expect(trigger?.textContent).toContain(
        multiple ? '空运, 陆运, old' : '陆运',
      );
      container
        .querySelector<HTMLButtonElement>('button[aria-label="Clear"]')
        ?.click();
      expect(update).toHaveBeenCalledExactlyOnceWith(multiple ? [] : undefined);
    },
  );
});
