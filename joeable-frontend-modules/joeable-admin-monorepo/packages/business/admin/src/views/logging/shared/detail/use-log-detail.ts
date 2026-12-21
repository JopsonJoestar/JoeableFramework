import { ref, shallowRef } from 'vue';

import { $t } from '@joeable/core/locales';
import { useClipboard } from '@vueuse/core';
import { message } from 'antdv-next';

export function useLogDetail<T>(fetchDetail: () => Promise<T>) {
  const { copy } = useClipboard({ legacy: true });
  const log = shallowRef<T>();
  const loading = ref(false);

  async function load() {
    if (loading.value) return;
    loading.value = true;
    try {
      log.value = await fetchDetail();
    } catch {
      log.value = undefined;
    } finally {
      loading.value = false;
    }
  }

  async function copyTraceId(value: string) {
    try {
      await copy(value);
      message.success($t('admin.sysLog.copied'));
    } catch {
      message.error($t('admin.sysLog.copyFailed'));
    }
  }

  return { log, loading, load, copyTraceId };
}
