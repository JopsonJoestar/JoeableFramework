import type { Ref } from 'vue';

import type {
  Merge,
  ReportDefinition,
  ReportSheet,
} from '../../../../api/designer/sys-report/model';
import type {
  InsertKind,
  ObjectDraft,
  ObjectTarget,
} from '../engine/object-commands';

import { computed, nextTick, onBeforeUnmount, ref } from 'vue';

import { $t } from '@joeable/core/locales';
import { message } from 'antdv-next';

import {
  draftTitle,
  insertObject,
  newObject,
  objectTarget,
} from '../engine/object-commands';

export function useObjectCreation(options: {
  definition: Ref<ReportDefinition>;
  sheet: Ref<ReportSheet>;
  selection: Ref<Merge>;
  dataset: Ref<string | undefined>;
  validate: () => Promise<boolean>;
  apply: (target: ObjectTarget) => void;
}) {
  const draft = ref<ObjectDraft>();
  const deciding = ref(false);
  const submitting = ref(false);
  const title = computed(() => (draft.value ? draftTitle(draft.value) : ''));
  let owner = '';
  let resolve: ((ok: boolean) => void) | undefined;
  function begin(type: InsertKind, sourceId?: string) {
    if (draft.value) return;
    owner = options.sheet.value.sysReportSheetId;
    draft.value = newObject(
      type,
      options.sheet.value,
      options.selection.value,
      options.dataset.value,
      sourceId,
    );
  }
  function cancel() {
    draft.value = undefined;
  }
  async function submit() {
    const item = draft.value;
    if (submitting.value || !item) return false;
    submitting.value = true;
    try {
      if (
        !(await options.validate()) ||
        draft.value !== item ||
        options.sheet.value.sysReportSheetId !== owner
      )
        return false;
      insertObject(item, options.definition.value, options.sheet.value);
      draft.value = undefined;
      options.apply(objectTarget(item));
      await nextTick();
      return true;
    } catch (error) {
      message.error(
        error instanceof Error ? error.message : $t('designer.insertFailed'),
      );
      return false;
    } finally {
      submitting.value = false;
    }
  }
  function guard() {
    if (!draft.value) return Promise.resolve(true);
    if (resolve || submitting.value) return Promise.resolve(false);
    deciding.value = true;
    return new Promise<boolean>((done) => {
      resolve = done;
    });
  }
  async function decide(action: 'cancel' | 'discard' | 'finish') {
    if (!resolve || submitting.value) return;
    const done = resolve;
    resolve = undefined;
    deciding.value = false;
    if (action === 'discard') cancel();
    const result = action === 'finish' ? await submit() : action === 'discard';
    await nextTick();
    done(result);
  }
  onBeforeUnmount(() => {
    cancel();
    resolve?.(false);
  });
  return {
    draft,
    title,
    deciding,
    submitting,
    begin,
    cancel,
    submit,
    guard,
    decide,
  };
}
