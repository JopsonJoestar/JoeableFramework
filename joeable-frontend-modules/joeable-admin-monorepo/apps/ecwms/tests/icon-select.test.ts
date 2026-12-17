import { createApp, h, nextTick, ref } from 'vue';

import { JoeIconSelect } from '@joeable/ui';
import {
  lucideIcons,
  resolveLucideIcon,
  searchLucideIcons,
} from '@joeable/ui/icon';
import { afterEach, assert, describe, expect, it, vi } from 'vitest';

import { Icon, listIcons, resolveAppIcon } from '../src/adapter/icons';

describe('离线 Lucide', () => {
  it('主图标可搜索，别名仍可解析且不会重复列出', () => {
    expect(searchLucideIcons('  Lucide:Warehouse ')).toContain(
      'lucide:warehouse',
    );
    expect(searchLucideIcons('仓库')).toContain('lucide:warehouse');
    expect(searchLucideIcons('用户')).toContain('lucide:users');
    expect(resolveLucideIcon('lucide:home')).toBe('lucide:house');
    expect(searchLucideIcons('home')).toContain('lucide:house');
    expect(lucideIcons).not.toContain('lucide:home');
    expect(new Set(lucideIcons).size).toBe(lucideIcons.length);
    expect(listIcons('', 'lucide')).toContain('lucide:home');
    expect(searchLucideIcons('no-such-icon-code')).toEqual([]);
  });

  it('框架历史编码和新编码渲染同一图形，不加载未知或远程图标', () => {
    const old = [
      'carbon:workspace',
      'ant-design:upload-outlined',
      'mdi:home-outline',
      'mdi:keyboard-esc',
      'ep:fold',
      'ep:expand',
      'fluent-mdl2:world-clock',
    ];
    const invalid = [
      'mdi:unknown',
      'https://example.invalid/remote.svg',
      'lucide:missing-icon',
    ];
    const request = vi.spyOn(globalThis, 'fetch');
    const host = document.createElement('div');
    const app = createApp(() =>
      h(
        'div',
        [...old, ...invalid].map((icon) =>
          h('span', [
            h(Icon, { icon }),
            h(Icon, { icon: resolveAppIcon(icon) ?? '' }),
          ]),
        ),
      ),
    );
    try {
      app.mount(host);
      const nodes = host.querySelectorAll('span');
      for (const [i, code] of old.entries()) {
        const icons = nodes[i]?.querySelectorAll('svg');
        expect(resolveAppIcon(code)).toMatch(/^lucide:/);
        expect(icons).toHaveLength(2);
        expect(icons?.[0]?.innerHTML).toBe(icons?.[1]?.innerHTML);
      }
      expect(host.querySelectorAll('svg')).toHaveLength(old.length * 2);
      expect(host.querySelector('img')).toBeNull();
      expect(request).not.toHaveBeenCalled();
    } finally {
      app.unmount();
      request.mockRestore();
    }
  });
});

describe('图标选择 JoeIconSelect', () => {
  const host = document.createElement('div');
  let app: ReturnType<typeof createApp>;
  afterEach(() => {
    app.unmount();
    host.remove();
  });

  function mountSelect(value?: string) {
    const model = ref(value);
    const disabled = ref(false);
    const change = vi.fn();
    app = createApp(() =>
      h(JoeIconSelect, {
        allowClear: true,
        disabled: disabled.value,
        modelValue: model.value,
        'onUpdate:modelValue': (code) => {
          model.value = code;
        },
        onChange: change,
      }),
    );
    document.body.append(host);
    app.mount(host);
    return { model, disabled, change };
  }

  it('仅渲染当前页，支持搜索、选中和清除', async () => {
    const { model, change } = mountSelect('lucide:home');
    const trigger = host.querySelector('input');
    assert.isNotNull(trigger);
    trigger.click();
    const buttons = () => document.querySelectorAll('button[aria-pressed]');
    await vi.waitFor(() => expect(buttons()).toHaveLength(48));
    expect(
      document.querySelector('[aria-pressed=true]')?.getAttribute('title'),
    ).toBe('lucide:house');
    const first = buttons()[0]?.getAttribute('title');
    document.querySelector<HTMLElement>('.ant-pagination-next')?.click();
    await vi.waitFor(() =>
      expect(buttons()[0]?.getAttribute('title')).not.toBe(first),
    );
    const input = document.querySelector<HTMLInputElement>(
      '[role=dialog] input',
    );
    assert.isNotNull(input);
    input.value = '仓库';
    input.dispatchEvent(new Event('input', { bubbles: true }));
    await vi.waitFor(() => expect(buttons()).toHaveLength(1));
    input.dispatchEvent(
      new KeyboardEvent('keydown', { bubbles: true, key: 'ArrowDown' }),
    );
    expect(document.activeElement?.getAttribute('title')).toBe(
      'lucide:warehouse',
    );
    document
      .querySelector<HTMLButtonElement>('button[title="lucide:warehouse"]')
      ?.click();
    await nextTick();
    expect(model.value).toBe('lucide:warehouse');
    expect(trigger.value).toBe('lucide:warehouse');
    expect(change).toHaveBeenCalledWith('lucide:warehouse');
    host
      .querySelector<HTMLButtonElement>('button[aria-label="清空图标"]')
      ?.click();
    await nextTick();
    expect(model.value).toBeUndefined();
    expect(change).toHaveBeenLastCalledWith(undefined);
    expect(change).toHaveBeenCalledTimes(2);
  });

  it('未知值保留原文并提示，禁用后不能清空或打开面板', async () => {
    const { model, disabled, change } = mountSelect(
      'https://example.invalid/unknown.svg',
    );
    expect(host.querySelector('[role=alert]')).toBeTruthy();
    expect(host.querySelector('img')).toBeNull();
    disabled.value = true;
    await nextTick();
    host.querySelector('input')?.click();
    expect(host.querySelector('button')).toBeNull();
    expect(host.querySelector('input')?.value).toBe(model.value);
    expect(host.querySelector('[aria-expanded=true]')).toBeNull();
    expect(change).not.toHaveBeenCalled();
  });
});
