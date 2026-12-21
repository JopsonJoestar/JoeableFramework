import { computed, onScopeDispose, ref, shallowRef } from 'vue';
import { onBeforeRouteLeave } from 'vue-router';

import { confirm } from '@vben/common-ui';

import { $t } from '@joeable/core/locales';
import { message } from 'antdv-next';

export type EditorMode = 'create' | 'detail' | 'edit';
export interface CatalogList {
  remember(): void;
  refresh(reload?: boolean): Promise<void>;
}

// 切换目标或转入新增时，过期的详情请求不得覆盖用户正在编辑的内容。
export function useCatalogRecord<T>(
  read: (id: string, signal: AbortSignal) => Promise<T>,
  remember?: () => void,
) {
  const editor = shallowRef<{ mode: EditorMode; row?: T }>();
  let request: AbortController | undefined;
  onScopeDispose(() => request?.abort());
  async function open(id?: string, mode: EditorMode = 'create') {
    request?.abort();
    if (!id) {
      remember?.();
      editor.value = { mode: 'create' };
      return;
    }
    request = new AbortController();
    const { signal } = request;
    try {
      const row = await read(id, signal);
      if (signal.aborted) return;
      remember?.();
      editor.value = { mode, row };
    } catch {
      // 取消时静默结束，其他失败由统一请求层提示。
    }
  }
  return { editor, open };
}

export function useCatalogEditor<T extends object>(
  mode: EditorMode,
  initial: () => T,
) {
  const model = ref<T>(initial());
  const readonly = mode === 'detail';
  const original = JSON.stringify(model.value);
  const saving = ref(false);
  const dirty = computed(
    () => !readonly && original !== JSON.stringify(model.value),
  );
  let saved = false;
  let confirming = false;
  async function canClose() {
    if (saved) return true;
    if (saving.value || confirming) return false;
    if (!dirty.value) return true;
    confirming = true;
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
    } finally {
      confirming = false;
    }
  }
  onBeforeRouteLeave(canClose);
  async function submit(write: () => Promise<string>, success: () => void) {
    if (saving.value || readonly || saved || confirming) return;
    saving.value = true;
    try {
      await write();
    } catch {
      // 请求层已经提示失败，保留表单和离开确认。
      return;
    } finally {
      saving.value = false;
    }
    saved = true;
    message.success($t('common.message.saved'));
    success();
  }
  return { model, readonly, saving, submit, canClose };
}
