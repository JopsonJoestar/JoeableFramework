import type { Ref } from 'vue';

import type {
  ReportDefinition,
  ReportSheet,
} from '../../../../api/designer/sys-report/model';
import type {
  LayerOrder,
  ObjectItem,
  ObjectTarget,
} from '../engine/object-commands';

import { computed, ref, shallowRef, watch } from 'vue';

import { $t } from '@joeable/core/locales';
import { message, Modal } from 'antdv-next';

import {
  arrangeLabels,
  arrangeLayer,
  removeObject,
  sheetObjects,
} from '../engine/object-commands';

export function useObjectSelection(
  definition: Ref<ReportDefinition>,
  sheet: Ref<ReportSheet>,
  apply: () => void,
) {
  const target = shallowRef<ObjectTarget>();
  const page = ref<string>();
  const items = computed(() => sheetObjects(definition.value, sheet.value));
  const current = computed(() =>
    items.value.find(
      (i) => i.id === target.value?.id && i.kind === target.value.kind,
    ),
  );
  const selectedLayer = computed(() =>
    target.value?.kind === 'layers' ? target.value.id : undefined,
  );
  const layer = computed(() =>
    sheet.value.layers.find((l) => l.id === selectedLayer.value),
  );
  const order = computed(() =>
    sheet.value.layers.toSorted((a, b) => a.zIndex - b.zIndex),
  );
  const menu = shallowRef<{ item: ObjectItem; x: number; y: number }>();
  function select(item?: ObjectTarget) {
    page.value = undefined;
    target.value = item ? { id: item.id, kind: item.kind } : undefined;
  }
  watch(current, (item) => {
    if (!item && target.value) select();
  });
  function arrange(id: string, move: LayerOrder) {
    if (arrangeLayer(sheet.value, id, move)) apply();
  }
  function remove(item: ObjectItem) {
    const owner = sheet.value.sysReportSheetId;
    Modal.confirm({
      title: $t('designer.objectDeletePrompt', [item.label]),
      content: $t('designer.youCanUndoThisDeletion'),
      okText: $t('designer.remove'),
      cancelText: $t('designer.cancel'),
      onOk: () => {
        if (owner !== sheet.value.sysReportSheetId) return;
        try {
          removeObject(item, definition.value, sheet.value);
          if (target.value?.id === item.id) select();
          apply();
        } catch (error) {
          message.error(
            error instanceof Error
              ? error.message
              : $t('designer.referencedObject'),
          );
        }
      },
    });
  }
  function showMenu(event: MouseEvent, item: ObjectItem) {
    const rect = (event.currentTarget as HTMLElement).getBoundingClientRect();
    menu.value = {
      item,
      x: event.clientX || rect.left,
      y: event.clientY || rect.bottom,
    };
  }
  const menuItems = computed(() => [
    { key: 'edit', label: $t('designer.editProperties') },
    ...(menu.value?.item.kind === 'layers'
      ? Object.entries(arrangeLabels).map(([key, label]) => ({
          key,
          label,
          disabled:
            (key === 'front' || key === 'up'
              ? order.value.at(-1)
              : order.value[0]
            )?.id === menu.value?.item.id,
        }))
      : []),
    ...items.value
      .filter((o) => o.sourceId && o.sourceId === menu.value?.item.id)
      .map((o) => ({
        key: `interaction:${o.id}`,
        label: $t('designer.editInteraction', [o.label]),
      })),
    ...(menu.value && menu.value.item.kind !== 'links'
      ? [
          {
            key: 'REPORT_DRILL',
            label: $t('designer.drillDown'),
            separator: true,
          },
          { key: 'URL', label: $t('designer.externalUrl') },
        ]
      : []),
    {
      key: 'delete',
      label: $t('designer.remove'),
      danger: true,
      separator: true,
    },
  ]);
  return {
    items,
    current,
    selectedLayer,
    layer,
    order,
    page,
    target,
    menu,
    menuItems,
    select,
    remove,
    arrange,
    showMenu,
  };
}
