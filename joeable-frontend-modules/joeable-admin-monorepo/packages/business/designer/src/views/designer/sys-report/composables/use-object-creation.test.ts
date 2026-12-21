import { mount } from '@vue/test-utils';
import { computed, ref } from 'vue';

import { describe, expect, it, vi } from 'vitest';

import { newReport } from '../engine/model';
import { requiredValue } from '../engine/required-value';
import { useObjectCreation } from './use-object-creation';

import '../sys-report-test-locale';

vi.mock('antdv-next', () => ({ message: { error: vi.fn() } }));

function setupCreation() {
  const definition = ref(newReport());
  const sheet = computed(() => requiredValue(definition.value.sheets[0]));
  const apply = vi.fn();
  const validate = vi.fn(async () => true);
  let creation!: ReturnType<typeof useObjectCreation>;
  const wrapper = mount({
    setup() {
      creation = useObjectCreation({
        definition,
        sheet,
        apply,
        validate,
        dataset: ref('orders'),
        selection: ref({
          startRow: 2,
          endRow: 3,
          startColumn: 1,
          endColumn: 4,
        }),
      });
      return () => null;
    },
  });
  return { creation, sheet, apply, validate, wrapper };
}

describe('对象创建的切换保护', () => {
  it('继续配置保留草稿，放弃时不提交对象和历史', async () => {
    const { creation, sheet, apply, wrapper } = setupCreation();
    try {
      creation.begin('bar');
      const chart = creation.draft.value;
      expect(chart).toMatchObject({
        kind: 'layers',
        value: { datasetId: 'orders', anchorRow: 2, anchorColumn: 1 },
      });
      const first = creation.guard();
      expect(creation.deciding.value).toBe(true);
      expect(await creation.guard()).toBe(false);
      await creation.decide('cancel');
      expect(await first).toBe(false);
      expect(creation.draft.value).toBe(chart);
      const second = creation.guard();
      await creation.decide('discard');
      expect(await second).toBe(true);
      expect(creation.draft.value).toBeUndefined();
      expect(sheet.value.layers).toEqual([]);
      expect(apply).not.toHaveBeenCalled();
    } finally {
      wrapper.unmount();
    }
  });
  it('校验失败阻止切换，完成后只提交一次并选中新对象', async () => {
    const { creation, sheet, apply, validate, wrapper } = setupCreation();
    try {
      creation.begin('TEXT');
      const draft = creation.draft.value;
      if (draft?.kind !== 'layers') throw new Error('缺少文本草稿');
      validate.mockResolvedValueOnce(false);
      const pending = creation.guard();
      await creation.decide('finish');
      expect(await pending).toBe(false);
      expect(creation.draft.value).toBe(draft);
      draft.value.text = '入库订单';
      const next = creation.guard();
      await creation.decide('finish');
      expect(await next).toBe(true);
      expect(await creation.submit()).toBe(false);
      expect(sheet.value.layers).toHaveLength(1);
      expect(apply).toHaveBeenCalledExactlyOnceWith({
        kind: 'layers',
        id: draft.value.id,
      });
    } finally {
      wrapper.unmount();
    }
  });
  it('校验中取消并重新创建，前一次完成不能覆盖后一次', async () => {
    const { creation, sheet, apply, wrapper } = setupCreation();
    try {
      creation.begin('TEXT');
      const first = creation.submit();
      creation.cancel();
      creation.begin('IMAGE');
      expect(await first).toBe(false);
      expect(creation.draft.value?.value).toMatchObject({ type: 'IMAGE' });
      expect(sheet.value.layers).toEqual([]);
      expect(apply).not.toHaveBeenCalled();
    } finally {
      wrapper.unmount();
    }
  });
});
