import { effectScope, nextTick, ref, shallowRef } from 'vue';

import { expect, it, vi } from 'vitest';

import { useQueryLayout } from '../src/hooks/use-query-layout';

const width = ref(0);
vi.mock('@vueuse/core', () => ({ useElementSize: () => ({ width }) }));

it('只统计已提交且被折叠的筛选，切换宽度和重置后重新计算', async () => {
  const scope = effectScope();
  const form = {
    getState: () => ({
      schema: ['name', 'result', 'dates', 'enabled', 'ip', 'role'].map(
        (fieldName) => ({ fieldName, component: 'Input' as const }),
      ),
    }),
    setState: vi.fn(),
  };
  const filters = shallowRef<Record<string, unknown>>({
    name: '测试',
    result: false,
    dates: ['2026-12-11', '2026-12-17'],
    enabled: 0,
    ip: '',
    role: null,
  });
  const count = scope.run(() =>
    useQueryLayout(shallowRef(null), () => form, filters),
  );
  try {
    width.value = 1094;
    await nextTick();
    expect(count?.value).toBe(1);
    const layout = form.setState.mock.lastCall?.[0];
    layout.handleCollapsedChange(false);
    expect(count?.value).toBe(0);
    layout.handleCollapsedChange(true);
    width.value = 342;
    await nextTick();
    expect(count?.value).toBe(3);
    filters.value = { dates: [], result: undefined };
    expect(count?.value).toBe(0);
    filters.value = { dates: ['2026-12-11', '2026-12-17'] };
    expect(count?.value).toBe(1);
    width.value = 1094;
    await nextTick();
    expect(count?.value).toBe(0);
  } finally {
    scope.stop();
  }
});
