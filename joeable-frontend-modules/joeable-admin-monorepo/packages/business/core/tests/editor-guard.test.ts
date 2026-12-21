import { beforeEach, describe, expect, it, vi } from 'vitest';

import { useEditorGuard } from '../src/hooks/use-editor-guard';

const { confirm } = vi.hoisted(() => ({ confirm: vi.fn() }));
vi.mock('@vben/common-ui', () => ({ confirm }));
vi.mock('../src/locales', () => ({ $t: (key: string) => key }));

function setup() {
  const initial = { name: '张三', extraOrgIds: ['1', '2'], phone: undefined };
  const values = { name: '李四', extraOrgIds: ['2', '1'], phone: '' };
  const form = {
    isMounted: true,
    getLatestSubmissionValues: () => initial,
    getValues: async () => values,
    validate: vi.fn(async () => ({ valid: true })),
  };
  const guard = useEditorGuard(form);
  const popup = {
    lock: vi.fn(),
    unlock: vi.fn(),
    close: vi.fn(async () => {
      expect(await guard.onBeforeClose()).toBe(true);
    }),
  };
  return { form, values, guard, popup };
}
describe('编辑保护', () => {
  beforeEach(() => confirm.mockReset());
  it('可选字段清空、组织重排和输入改回原值无需确认', async () => {
    const { guard, values } = setup();
    values.name = '张三';
    expect(await guard.onBeforeClose()).toBe(true);
    expect(confirm).not.toHaveBeenCalled();
  });
  it('放弃提示只弹一次，继续编辑保留输入，明确放弃后才能关闭', async () => {
    const { guard, values } = setup();
    confirm
      .mockRejectedValueOnce(new Error('cancel'))
      .mockResolvedValueOnce(true);
    const first = guard.onBeforeClose();
    expect(await guard.onBeforeClose()).toBe(false);
    expect(await first).toBe(false);
    expect(confirm).toHaveBeenCalledTimes(1);
    expect(values.name).toBe('李四');
    expect(await guard.onBeforeClose()).toBe(true);
  });
  it('异步校验开始就阻止重复提交，保存成功不再提示', async () => {
    const { guard, popup, form } = setup();
    const validation = Promise.withResolvers<{ valid: boolean }>();
    form.validate.mockReturnValueOnce(validation.promise);
    const write = vi.fn(async () => 'id');
    const saved = vi.fn();
    const pending = guard.submit(popup, write, saved);
    await guard.submit(popup, write, saved);
    expect(await guard.onBeforeClose()).toBe(false);
    expect(write).not.toHaveBeenCalled();
    validation.resolve({ valid: true });
    await pending;
    expect(form.validate).toHaveBeenCalledTimes(1);
    expect(write).toHaveBeenCalledTimes(1);
    expect(saved).toHaveBeenCalledExactlyOnceWith('id');
    expect(confirm).not.toHaveBeenCalled();
  });
  it('校验失败和写入失败可重试，关闭前仍保护输入', async () => {
    const { guard, popup, form, values } = setup();
    form.validate.mockResolvedValueOnce({ valid: false });
    const write = vi
      .fn()
      .mockRejectedValueOnce(new Error('failed'))
      .mockResolvedValueOnce('ok');
    const saved = vi.fn();
    await guard.submit(popup, write, saved);
    expect(write).not.toHaveBeenCalled();
    await guard.submit(popup, write, saved);
    expect(popup.unlock).toHaveBeenCalledTimes(2);
    expect(popup.close).not.toHaveBeenCalled();
    expect(saved).not.toHaveBeenCalled();
    confirm.mockRejectedValueOnce(new Error('cancel'));
    expect(await guard.onBeforeClose()).toBe(false);
    expect(values.name).toBe('李四');
    await guard.submit(popup, write, saved);
    expect(saved).toHaveBeenCalledExactlyOnceWith('ok');
  });
});
