import type { JoeTableActionItem } from '@joeable/ui';

import { onMounted, ref } from 'vue';

import { confirm, useVbenDrawer } from '@vben/common-ui';

import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { message, Modal } from 'antdv-next';

export type EditorMode = 'create' | 'detail' | 'edit';
export interface EditorData<T> {
  mode: EditorMode;
  row?: T;
}
export const warehousePrefix = 'Ecwms:BaseData:Warehouse:';
export const zonePrefix = 'Ecwms:BaseData:WareZone:';
export const binPrefix = 'Ecwms:BaseData:WareBin:';

export function useLocationActions<Row extends { enabled: boolean }>(
  prefix: string,
  name: (row: Row) => string,
  open: (row: Row, mode: 'detail' | 'edit') => Promise<void>,
  remove: (row: Row) => Promise<unknown>,
  toggle: (row: Row) => Promise<unknown>,
  refresh: (row: Row) => void,
) {
  const { hasPermission } = useSysRights();
  function change(row: Row, action: 'delete' | 'disable' | 'enable') {
    const deleting = action === 'delete';
    Modal.confirm({
      title: $t('common.message.confirmAction', {
        name: name(row),
        action: $t(`common.action.${action}`),
      }),
      okType: deleting ? 'danger' : 'primary',
      async onOk() {
        await (deleting ? remove(row) : toggle(row));
        message.success(
          $t(deleting ? 'common.message.deleted' : `common.message.${action}`),
        );
        refresh(row);
      },
    });
  }
  return (row: Row, extra: JoeTableActionItem[] = []): JoeTableActionItem[] => {
    const toggleAction = row.enabled ? 'disable' : 'enable';
    return [
      {
        key: 'view',
        type: 'view',
        auth: `${prefix}GetById`,
        text: $t('common.action.detail'),
        onClick: () => open(row, 'detail'),
      },
      {
        key: 'edit',
        type: 'edit',
        auth: `${prefix}UpdateById`,
        ifShow: hasPermission(`${prefix}GetById`),
        text: $t('common.action.edit'),
        onClick: () => open(row, 'edit'),
      },
      ...extra,
      {
        key: toggleAction,
        type: toggleAction,
        auth: `${prefix}Enabled`,
        text: $t(`common.action.${toggleAction}`),
        onClick: () => change(row, toggleAction),
      },
      {
        key: 'delete',
        type: 'delete',
        auth: `${prefix}DeleteById`,
        text: $t('common.action.delete'),
        onClick: () => change(row, 'delete'),
      },
    ];
  };
}

// 服务关系和批量预览包含动态明细，关闭前比较完整草稿，保存失败时保持当前抽屉。
export function useLocationEditor(options: {
  mode: EditorMode;
  title: string;
  width?: string;
  snapshot: () => unknown;
  save: () => Promise<boolean>;
  closed: () => void;
  saved: (again: boolean) => void;
}) {
  const initial = JSON.stringify(options.snapshot());
  const busy = ref(false);
  const detail = options.mode === 'detail';
  let saved = false;
  const [Drawer, drawer] = useVbenDrawer({
    class: options.width ?? 'w-full sm:w-[820px] max-w-full',
    contentClass: '@container p-5',
    title: options.title,
    showConfirmButton: !detail,
    cancelText: detail ? $t('common.action.close') : undefined,
    confirmText: $t('common.action.save'),
    onClosed: options.closed,
    async onBeforeClose() {
      if (saved || detail) return true;
      if (busy.value) return false;
      if (JSON.stringify(options.snapshot()) === initial) return true;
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
    onConfirm: () => submit(false),
  });
  async function submit(again: boolean) {
    if (busy.value || detail) return;
    busy.value = true;
    drawer.lock();
    try {
      if (!(await options.save())) return;
      saved = true;
      message.success($t('common.message.saved'));
      options.saved(again);
      await drawer.close();
    } catch {
      // 请求层或表单已显示错误。
    } finally {
      if (!saved) {
        busy.value = false;
        drawer.unlock();
      }
    }
  }
  onMounted(() => drawer.open());
  return { Drawer, busy, submit };
}
