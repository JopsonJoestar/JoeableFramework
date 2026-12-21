import type { FormValues } from '@vben/common-ui';

import { confirm } from '@vben/common-ui';

import { $t } from '../locales';

interface EditorForm {
  readonly isMounted: boolean;
  getLatestSubmissionValues(): Partial<FormValues>;
  getValues(): Promise<FormValues>;
  validate(): Promise<{ valid: boolean }>;
}

interface EditorPopup {
  close(): Promise<void>;
  lock(): unknown;
  unlock(): unknown;
}

function unchanged(a: unknown, b: unknown) {
  // 可选输入清空后可能从 undefined 变为 ''。额外组织的顺序不影响授权。
  if (Array.isArray(a) && Array.isArray(b)) {
    const ids = new Set(a);
    return a.length === b.length && b.every((id) => ids.has(id));
  }
  return (a ?? '') === (b ?? '');
}

export function useEditorGuard(form: EditorForm) {
  let state: 'closing' | 'editing' | 'saved' | 'submitting' = 'editing';

  async function onBeforeClose() {
    if (state === 'saved') return true;
    if (state !== 'editing') return false;
    if (!form.isMounted) return true;
    state = 'closing';
    let close = false;
    try {
      // 编辑表单使用显式保存，Vben 在挂载时记录的初始值可用于判断是否改回原值。
      const initial = form.getLatestSubmissionValues();
      const current = await form.getValues();
      const keys = new Set([...Object.keys(initial), ...Object.keys(current)]);
      if ([...keys].some((key) => !unchanged(initial[key], current[key]))) {
        await confirm({
          title: $t('common.message.discardTitle'),
          content: $t('common.message.discardContent'),
          cancelText: $t('common.action.continueEditing'),
          confirmText: $t('common.action.discardChanges'),
          icon: 'warning',
        });
      }
      close = true;
      return true;
    } catch {
      return false;
    } finally {
      if (!close) state = 'editing';
    }
  }

  async function submit<T>(
    popup: EditorPopup,
    write: (values: FormValues) => Promise<T>,
    saved: (result: T) => void,
  ) {
    if (state !== 'editing') return;
    state = 'submitting';
    popup.lock();
    let result: T;
    try {
      const { valid } = await form.validate();
      if (!valid) return;
      result = await write(await form.getValues());
      state = 'saved';
    } catch {
      // 请求错误由请求层提示，取消确认及校验失败均保留表单。
      return;
    } finally {
      if (state !== 'saved') {
        state = 'editing';
        popup.unlock();
      }
    }
    await popup.close();
    saved(result);
  }

  return { onBeforeClose, submit };
}
