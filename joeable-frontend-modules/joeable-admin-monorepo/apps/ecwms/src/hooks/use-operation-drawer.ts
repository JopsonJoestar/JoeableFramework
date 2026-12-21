import { onMounted, ref } from 'vue';

import { confirm, useVbenDrawer } from '@vben/common-ui';

import { $t } from '@joeable/core/locales';
import { message } from 'antdv-next';

export function useOperationDrawer(options: {
  title: string;
  confirmText: string;
  changed: () => boolean;
  submit: () => Promise<boolean>;
  saved: () => void;
  closed: () => void;
}) {
  const busy = ref(false);
  let saved = false;
  const [Drawer, drawer] = useVbenDrawer({
    class: 'w-full sm:w-[1060px] max-w-full',
    contentClass: '@container p-5',
    title: options.title,
    confirmText: options.confirmText,
    onClosed: options.closed,
    async onBeforeClose() {
      if (saved) return true;
      if (busy.value) return false;
      if (!options.changed()) return true;
      try {
        await confirm({
          title: $t('common.message.discardTitle'),
          content: $t('common.message.discardContent'),
          cancelText: $t('common.action.continueEditing'),
          confirmText: $t('common.action.discardChanges'),
          icon: 'warning',
        });
        return true;
      } catch {
        return false;
      }
    },
    async onConfirm() {
      if (busy.value) return;
      busy.value = true;
      drawer.lock();
      try {
        if (!(await options.submit())) return;
        saved = true;
        message.success($t('common.message.saved'));
        options.saved();
        await drawer.close();
      } catch {
        // 请求层会显示服务端返回的原因，保留当前输入。
      } finally {
        if (!saved) {
          drawer.unlock();
          busy.value = false;
        }
      }
    },
  });
  onMounted(() => drawer.open());
  return { Drawer, busy };
}
