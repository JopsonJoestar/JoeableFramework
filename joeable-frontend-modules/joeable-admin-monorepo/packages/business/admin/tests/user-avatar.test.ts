import { afterEach, expect, it, vi } from 'vitest';

import { getSysUserAvatar } from '../src/api/rights/sys-user';
import {
  avatarColor,
  loadUserAvatar,
} from '../src/views/rights/sys-user/utils/avatar-util';

vi.mock('../src/api/rights/sys-user', () => ({ getSysUserAvatar: vi.fn() }));

afterEach(() => {
  vi.restoreAllMocks();
  vi.mocked(getSysUserAvatar).mockReset();
});

it('同一账号配色可复现', () => {
  expect(avatarColor('user-1')).toBe(avatarColor('user-1'));
  expect(avatarColor('user-1')).not.toBe(avatarColor('user-2'));
});

it('只允许四个并发头像请求，取消排队的行后跳过该账号', async () => {
  const png = new Blob(['png'], { type: 'image/png' });
  const create = vi
    .spyOn(URL, 'createObjectURL')
    .mockReturnValue('blob:avatar');
  const finish: Array<() => void> = [];
  vi.mocked(getSysUserAvatar).mockImplementation(
    () => new Promise<Blob>((resolve) => finish.push(() => resolve(png))),
  );
  const requests = Array.from({ length: 6 }, () => new AbortController());
  const jobs = requests.map((controller, id) =>
    loadUserAvatar(String(id), controller.signal),
  );
  expect(getSysUserAvatar).toHaveBeenCalledTimes(4);
  requests[4]?.abort();
  requests[0]?.abort();
  finish.shift()?.();
  await vi.waitFor(() => expect(getSysUserAvatar).toHaveBeenCalledTimes(5));
  expect(vi.mocked(getSysUserAvatar).mock.calls.map(([id]) => id)).toEqual([
    '0',
    '1',
    '2',
    '3',
    '5',
  ]);
  for (const done of finish) done();
  const results = await Promise.all(jobs);
  expect(results[0]).toBeUndefined();
  expect(results[4]).toBeUndefined();
  expect(create).toHaveBeenCalledTimes(4);
});

it('空图片和非 PNG 内容不创建图片地址', async () => {
  const signal = new AbortController().signal;
  vi.mocked(getSysUserAvatar)
    .mockResolvedValueOnce(new Blob([], { type: 'image/png' }))
    .mockResolvedValueOnce(new Blob(['wrong'], { type: 'text/plain' }));
  await expect(loadUserAvatar('user', signal)).resolves.toBeUndefined();
  await expect(loadUserAvatar('user', signal)).resolves.toBeUndefined();
});
