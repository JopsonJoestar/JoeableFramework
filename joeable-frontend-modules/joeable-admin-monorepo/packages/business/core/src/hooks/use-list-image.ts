import type { Ref } from 'vue';

import { ref, watchEffect } from 'vue';

import { useElementVisibility } from '@vueuse/core';

/** 加载器经 loadListImage 返回属于这一行的临时地址。登录上下文的头像由外部管理。 */
export function useListImage(
  element: Readonly<Ref<HTMLElement | null>>,
  fileId: () => null | string | undefined,
  load: (id: string, signal: AbortSignal) => Promise<string | undefined>,
) {
  const visible = useElementVisibility(element, { once: true });
  const picture = ref<string>();
  const failed = ref<string>();

  watchEffect((onCleanup) => {
    const id = fileId();
    failed.value = undefined;
    if (!id || !visible.value) return;
    const controller = new AbortController();
    onCleanup(() => {
      controller.abort();
      if (picture.value) URL.revokeObjectURL(picture.value);
      picture.value = undefined;
    });
    void load(id, controller.signal)
      .then((url) => {
        if (!url) return;
        if (controller.signal.aborted) URL.revokeObjectURL(url);
        else picture.value = url;
      })
      .catch(() => {
        // 列表读取失败时保留行内的默认图标或文字。
      });
  });

  return { picture, failed };
}
