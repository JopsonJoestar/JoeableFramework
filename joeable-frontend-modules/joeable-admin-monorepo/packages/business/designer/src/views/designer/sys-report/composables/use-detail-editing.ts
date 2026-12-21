import type { Ref } from 'vue';

import type {
  ReportDefinition,
  ReportSheet,
} from '../../../../api/designer/sys-report/model';
import type { DetailChange } from '../engine/detail-edit';
import type { GwSheet } from '../engine/gwsheet';

import { computed, ref, shallowRef, watch } from 'vue';

import { $t } from '@joeable/core/locales';
import { message, Modal } from 'antdv-next';

import { editableDetail } from '../engine/detail';
import { changeDetail } from '../engine/detail-edit';

export function useDetailEditing(options: {
  sheet: Ref<ReportSheet>;
  definition: Ref<ReportDefinition>;
  revision: Ref<number>;
  grid: () => GwSheet | undefined;
  commit: (value: ReportSheet) => void;
  run: (task: () => void) => Promise<void>;
  refresh: () => void;
}) {
  const { sheet, definition, revision, grid, commit, run, refresh } = options;
  const activeId = ref('');
  const geometry = shallowRef<DetailGeometry>();
  const detail = computed(() => {
    if (!activeId.value) return undefined;
    try {
      return editableDetail(definition.value, sheet.value, activeId.value);
    } catch {
      return undefined;
    }
  });
  function closeDetail() {
    activeId.value = '';
    geometry.value = undefined;
  }
  function beginDetail(id: string) {
    closeDetail();
    const region = sheet.value.regions.find((r) => r.id === id);
    if (!region || region.type !== 'DETAIL') return;
    try {
      editableDetail(definition.value, sheet.value, id);
      activeId.value = id;
      refresh();
    } catch (error) {
      grid()?.reveal(region);
      message.warning(
        error instanceof Error
          ? error.message
          : $t('designer.adjustInRegionProperties'),
      );
    }
  }
  watch(() => sheet.value.sysReportSheetId, closeDetail);
  watch(detail, (value) => {
    if (value) {
      refresh();
    } else {
      closeDetail();
    }
  });
  function applyDetail(action: DetailChange) {
    const id = activeId.value;
    const owner = sheet.value.sysReportSheetId;
    const version = revision.value;
    const execute = (approved = false) => {
      if (
        !id ||
        activeId.value !== id ||
        owner !== sheet.value.sysReportSheetId ||
        revision.value !== version
      )
        throw new Error($t('designer.detailsChangedTryAgain'));
      const result = changeDetail(definition.value, sheet.value, id, action);
      if (!result) {
        if (action.type === 'fit')
          message.info($t('designer.detailsAlreadyFitTheAvailableWidth'));
        return;
      }
      if (result.confirm && !approved) {
        Modal.confirm({
          title: (() => {
            if (action.type === 'remove') {
              return $t('designer.confirmFieldRemoval');
            }
            if (action.type === 'replace') {
              return $t('designer.confirmFieldReplacement');
            }
            return $t('designer.confirmColumnResize');
          })(),
          content: result.confirm,
          okText: $t('designer.confirmAdjustment'),
          cancelText: $t('designer.cancel'),
          onOk: () => run(() => execute(true)),
        });
        return;
      }
      commit(result.next);
      refresh();
    };
    void run(() => execute());
  }
  function measureDetail(left: number, top: number, rect: GwSheet['rect']) {
    const edit = detail.value;
    if (!edit) return;
    const { range, request } = edit;
    const start = range.startColumn + Number(request.serial);
    const first = rect(range.startRow, start);
    const end = rect(range.endRow, range.endColumn);
    const next: DetailGeometry = {
      top: top + first.top,
      bottom: top + end.top + end.height,
      origin: left,
      header: top,
      cols: request.fields.map((_, i) => {
        const box = rect(range.startRow, start + i);
        return { left: left + box.left, width: box.width };
      }),
    };
    if (JSON.stringify(geometry.value) !== JSON.stringify(next))
      geometry.value = next;
  }
  return {
    detail,
    geometry,
    beginDetail,
    closeDetail,
    applyDetail,
    measureDetail,
  };
}
export interface DetailGeometry {
  top: number;
  bottom: number;
  origin: number;
  header: number;
  cols: { left: number; width: number }[];
}
