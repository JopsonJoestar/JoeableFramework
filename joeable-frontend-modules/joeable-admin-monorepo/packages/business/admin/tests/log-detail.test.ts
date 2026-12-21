import { expect, it, vi } from 'vitest';

import { useLogDetail } from '../src/views/logging/shared/detail/use-log-detail';

const clipboard = vi.hoisted(() => ({
  copy: vi.fn(),
  success: vi.fn(),
  error: vi.fn(),
}));
vi.mock('@vueuse/core', () => ({
  useClipboard: () => ({ copy: clipboard.copy }),
}));
vi.mock('antdv-next', () => ({ message: clipboard }));
vi.mock('@joeable/core/locales', () => ({ $t: (key: string) => key }));

it('日志详情加载失败后可以重试，同时点击只请求一次', async () => {
  const get = vi
    .fn()
    .mockRejectedValueOnce(new Error('offline'))
    .mockResolvedValue({ traceId: 'trace' });
  const detail = useLogDetail(get);
  const pending = detail.load();
  expect(detail.loading.value).toBe(true);
  await Promise.all([pending, detail.load()]);
  expect(get).toHaveBeenCalledOnce();
  expect(detail.loading.value).toBe(false);
  expect(detail.log.value).toBeUndefined();
  await detail.load();
  expect(detail.log.value).toEqual({ traceId: 'trace' });
});

it('复制链路 ID 时区分成功和失败', async () => {
  const detail = useLogDetail(vi.fn());
  await detail.copyTraceId('trace');
  expect(clipboard.copy).toHaveBeenCalledWith('trace');
  expect(clipboard.success).toHaveBeenCalledWith('admin.sysLog.copied');
  clipboard.copy.mockRejectedValueOnce(new Error('unavailable'));
  await detail.copyTraceId('trace');
  expect(clipboard.error).toHaveBeenCalledWith('admin.sysLog.copyFailed');
});
