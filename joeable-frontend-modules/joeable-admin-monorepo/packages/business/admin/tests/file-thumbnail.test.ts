import { createApp, h, nextTick, ref } from 'vue';

import { expect, it, vi } from 'vitest';

import { getSysFileThumbnail } from '../src/api/basedata/sys-file';
import FileThumbnail from '../src/views/basedata/sys-file/components/sys-file-thumbnail.vue';

const { visible } = vi.hoisted(() => ({ visible: { value: false } }));
vi.mock('../src/api/basedata/sys-file', () => ({
  getSysFileThumbnail: vi.fn(),
}));
vi.mock('@vueuse/core', () => ({ useElementVisibility: () => visible }));

it('屏外及不可预览的行不读取缩略图，切换和卸载时释放图片', async () => {
  const id = ref<string>();
  const visibleRow = ref(false);
  const create = vi.spyOn(URL, 'createObjectURL').mockReturnValue('blob:thumb');
  const release = vi.spyOn(URL, 'revokeObjectURL').mockImplementation(() => {});
  const request = vi
    .mocked(getSysFileThumbnail)
    .mockResolvedValue(new Blob(['x'], { type: 'image/jpeg' }));
  const element = document.createElement('div');
  const app = createApp({
    render: () =>
      h(
        FileThumbnail,
        { fileId: id.value, key: String(visibleRow.value) },
        () => 'fallback',
      ),
  });
  try {
    app.mount(element);
    id.value = 'mine';
    await nextTick();
    expect(request).not.toHaveBeenCalled();
    id.value = undefined;
    visible.value = true;
    visibleRow.value = true;
    await nextTick();
    expect(request).not.toHaveBeenCalled();
    id.value = 'second';
    await vi.waitFor(() =>
      expect(element.querySelector('img')?.src).toBe('blob:thumb'),
    );
    expect(create).toHaveBeenCalledTimes(1);
    expect(request).toHaveBeenCalledTimes(1);
    id.value = undefined;
    await nextTick();
    expect(request.mock.calls[0]?.[1]?.aborted).toBe(true);
    expect(release).toHaveBeenCalledWith('blob:thumb');
    expect(element.textContent).toBe('fallback');
    id.value = 'third';
    await vi.waitFor(() => expect(create).toHaveBeenCalledTimes(2));
  } finally {
    app.unmount();
    expect(release).toHaveBeenCalledTimes(2);
    vi.restoreAllMocks();
  }
});
