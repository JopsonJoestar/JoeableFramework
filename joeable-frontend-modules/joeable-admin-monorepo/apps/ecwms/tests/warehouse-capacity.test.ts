import type { WareBinChanges } from '../src/api/basedata/ware-bin/model';

import { createApp, h, nextTick, ref } from 'vue';

import { globalShareState } from '@vben/common-ui';

import { initSetupVbenForm } from '@joeable/core/adapter/form';
import { afterAll, afterEach, assert, beforeAll, expect, it, vi } from 'vitest';

import Capacity from '../src/views/basedata/ware-bin/components/ware-bin-capacity-form.vue';

const { getWareBinCapacity } = vi.hoisted(() => ({
  getWareBinCapacity: vi.fn(),
}));
vi.mock('@joeable/core/hooks/use-sys-rights', () => ({
  useSysRights: () => ({ hasPermission: () => true }),
}));
vi.mock('antdv-next', () => ({ Button: 'button' }));
vi.mock('#/api/basedata/ware-bin', () => ({ getWareBinCapacity }));
vi.mock('#/components/basedata', () => ({ UnitSelect: () => h('select') }));
vi.mock('@joeable/core/locales', () => ({ $t: (key: string) => key }));

const originalComponents = globalShareState.getComponents();
beforeAll(async () => {
  globalShareState.setComponents({
    Input: () => h('input'),
    InputNumber: () => h('input', { type: 'number' }),
  });
  await initSetupVbenForm();
});
const container = document.createElement('div');
let app: ReturnType<typeof createApp>;
afterEach(() => {
  app.unmount();
  container.remove();
  vi.useRealTimers();
  getWareBinCapacity.mockReset();
});

afterAll(async () => {
  globalShareState.setComponents(originalComponents);
  await initSetupVbenForm();
});

function renderCapacity() {
  vi.useFakeTimers();
  const draft = ref<WareBinChanges>({
    wareBinLength: 2,
    wareBinWidth: 1,
    wareBinHeight: 1.5,
    sizeUnit: '001',
    maxArea: 1.8,
    maxVolume: 2.5,
    maxWeight: 100,
  });
  app = createApp({
    render() {
      return h(Capacity, { modelValue: draft.value });
    },
  });
  document.body.append(container);
  app.mount(container);
  return draft;
}

it('仅显式带入才改变实际容量，改尺寸、手工调整及试算都不改动承重', async () => {
  getWareBinCapacity
    .mockResolvedValueOnce({
      area: 2,
      volume: 3,
      areaUnit: '002',
      volumeUnit: '003',
      areaLabel: 'm²',
      volumeLabel: 'm³',
    })
    .mockResolvedValue({
      area: 4,
      volume: 6,
      areaUnit: '002',
      volumeUnit: '003',
    });
  const draft = renderCapacity();
  await vi.advanceTimersByTimeAsync(300);
  expect(container.textContent).toContain('m²');
  const fields = container.querySelectorAll('input, select');
  expect(fields.length).toBeGreaterThan(0);
  for (const control of fields) {
    const row = control.closest('.flex-row');
    assert.isNotNull(row);
    expect(row.querySelector('label')).not.toBeNull();
  }
  expect(draft.value.maxArea).toBe(1.8);
  expect(draft.value.maxVolume).toBe(2.5);
  const applyArea = [...container.querySelectorAll('button')].find((button) =>
    button.textContent?.includes('warehouse.applyArea'),
  );
  assert.isDefined(applyArea);
  applyArea.click();
  expect(draft.value.maxArea).toBe(2);
  expect(draft.value.areaUnit).toBe('002');
  expect(draft.value.maxVolume).toBe(2.5);
  draft.value.maxArea = 1.7;
  draft.value.wareBinLength = 4;
  await nextTick();
  await vi.advanceTimersByTimeAsync(300);
  expect(getWareBinCapacity).toHaveBeenCalledTimes(2);
  expect(draft.value.maxArea).toBe(1.7);
  expect(draft.value.maxVolume).toBe(2.5);
  expect(draft.value.maxWeight).toBe(100);
});

it('物理换算关系不足时保留已有容量并提示手填', async () => {
  getWareBinCapacity.mockResolvedValue({});
  const draft = renderCapacity();
  await vi.advanceTimersByTimeAsync(300);
  expect(container.textContent).toContain('warehouse.missingUnits');
  expect(container.textContent).not.toContain('warehouse.applyArea');
  expect(draft.value.maxVolume).toBe(2.5);
});
