import { createApp, nextTick } from 'vue';

import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import config from '../src/resources/rights.json';
import ImportDialog from '../src/views/rights/sys-res/import-dialog.vue';

const post = vi.hoisted(() => vi.fn());
vi.mock('#/api/request', () => ({ requestClient: { post } }));
vi.mock('#/locales', () => ({ $t: (key: string) => key }));
vi.mock('antdv-next', () => ({
  Alert: 'aside',
  Segmented: 'div',
  Select: 'div',
  Tag: 'span',
}));

let dialog: { onClosed: () => void; onConfirm: () => Promise<void> };
vi.mock('@vben/common-ui', () => ({
  useVbenModal(options: typeof dialog) {
    dialog = options;
    const state = { submitting: false };
    return [
      'section',
      {
        store: { state },
        open: vi.fn(),
        setState: vi.fn(),
        lock() {
          state.submitting = true;
        },
        unlock() {
          state.submitting = false;
        },
      },
    ];
  },
}));

describe('资源 JSON 导入', () => {
  const container = document.createElement('div');
  const saved = vi.fn();
  let app: ReturnType<typeof createApp>;

  beforeEach(() => {
    vi.clearAllMocks();
    app = createApp(ImportDialog, {
      treeCode: config.treeCode,
      treeLabel: '网页后台',
      onSaved: saved,
    });
    app.mount(container);
  });
  afterEach(() => app.unmount());

  it('选择内置配置不发请求，重复确认只提交一次，关闭结果后才刷新', async () => {
    await nextTick();
    expect(post).not.toHaveBeenCalled();
    post.mockResolvedValueOnce({
      code: 0,
      data: { created: 0, skipped: 27, conflicts: 0, items: [] },
    });
    await Promise.all([dialog.onConfirm(), dialog.onConfirm()]);
    await nextTick();
    expect(post).toHaveBeenCalledExactlyOnceWith(
      '/rights/sys-res/import',
      config,
      {
        responseReturn: 'body',
      },
    );
    expect(container.textContent).toContain('rights.SKIP 27');
    expect(saved).not.toHaveBeenCalled();
    dialog.onClosed();
    expect(saved).toHaveBeenCalledOnce();
  });

  it('展示冲突路径和原因，关闭后不刷新', async () => {
    post.mockResolvedValueOnce({
      code: 3002,
      data: {
        created: 0,
        skipped: 0,
        conflicts: 1,
        items: [
          {
            path: '目录 / 用户',
            action: 'CONFLICT',
            message: '文件中路由名称重复',
          },
        ],
      },
    });
    await dialog.onConfirm();
    await nextTick();
    expect(container.textContent).toContain('目录 / 用户');
    expect(container.textContent).toContain('文件中路由名称重复');
    dialog.onClosed();
    expect(saved).not.toHaveBeenCalled();
  });

  it('网络中断时提示结果未确认，不自动重试', async () => {
    post.mockRejectedValueOnce(new Error('Network Error'));
    await dialog.onConfirm();
    await nextTick();
    expect(container.querySelector('aside')?.title).toBe(
      'rights.importUnconfirmed',
    );
    expect(post).toHaveBeenCalledOnce();
    dialog.onClosed();
    expect(saved).not.toHaveBeenCalled();
  });
});
