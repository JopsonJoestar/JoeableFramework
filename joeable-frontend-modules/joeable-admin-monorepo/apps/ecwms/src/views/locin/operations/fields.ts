import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type { BaseOption } from '#/api/basedata/options/model';
import type { Amount } from '#/api/locin/operation/model';

import { markRaw, onMounted, ref } from 'vue';

import { confirm, useVbenDrawer } from '@vben/common-ui';

import { useVbenForm } from '@joeable/core/adapter/form';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { message } from 'antdv-next';

import { operationApi } from '#/api/locin/operation';
import { WareBinSelect } from '#/components/basedata';

export const title = (name: string) => $t(`operation.${name}`);
export const permit = (area: 'Act' | 'Plan' | 'Put', action: string) =>
  `Ecwms:Locin:Job${area}:${action}`;

export function numberField(
  fieldName: string,
  defaultValue?: Amount,
  precision = 6,
  required = false,
  onChange?: (value: Amount | null) => void,
) {
  return {
    component: 'InputNumber',
    fieldName,
    label: title(fieldName),
    defaultValue,
    componentProps: {
      min: 0,
      precision,
      stringMode: true,
      class: 'w-full',
      controls: false,
      onChange,
    },
    rules: required ? 'required' : undefined,
  } satisfies VbenFormSchema;
}

export function textField(fieldName: string, defaultValue?: string) {
  return {
    component: 'Input',
    fieldName,
    label: title(fieldName),
    defaultValue,
    componentProps: { maxlength: 50, allowClear: true },
  } satisfies VbenFormSchema;
}

export function binField(
  warehouseId: string,
  defaultValue?: string,
  onSelect?: (option: BaseOption) => void,
) {
  return {
    component: markRaw(WareBinSelect),
    fieldName: 'wareBinId',
    label: title('wareBinId'),
    modelPropName: 'value',
    componentProps: { warehouseId, allowClear: true, onSelect },
    defaultValue,
    rules: 'required',
  } satisfies VbenFormSchema;
}

export function useBinForm(
  locinJobId: string,
  warehouseId: string,
  label: string,
) {
  const { hasPermission } = useSysRights();
  const scanning = ref(false);
  const code = ref('');
  let scanned: undefined | { id: string; code: string };
  const schema: VbenFormSchema[] = [
    { ...binField(warehouseId), label: title(label) },
  ];
  if (hasPermission(permit('Act', 'ScanBin'))) {
    schema.unshift({
      ...textField('binBarcode'),
      componentProps: {
        maxlength: 100,
        allowClear: true,
        onPressEnter: (event: KeyboardEvent) => {
          event.preventDefault();
          void scan();
        },
      },
    });
  }
  const [BinForm, form] = useVbenForm({
    layout: 'horizontal',
    wrapperClass: 'grid-cols-1 @2xl:grid-cols-2',
    schema,
    handleValuesChange(v) {
      code.value = scanned && scanned.id === v.wareBinId ? scanned.code : '';
    },
  });
  async function scan() {
    if (scanning.value) return;
    scanning.value = true;
    try {
      const { binBarcode } = await form.getValues();
      if (!binBarcode) return;
      const target = await operationApi.scanBin(locinJobId, binBarcode);
      scanned = { id: target.wareBinId, code: target.wareBinCode };
      await form.setValues({ wareBinId: target.wareBinId, binBarcode: '' });
      code.value = target.wareBinCode;
    } catch {
      await form.setFieldValue('wareBinId', undefined);
      code.value = '';
    } finally {
      scanning.value = false;
    }
  }
  async function resolve() {
    if (scanning.value) return undefined;
    const { binBarcode } = await form.getValues();
    if (binBarcode) await scan();
    const { valid } = await form.validate();
    if (!valid) return undefined;
    const { wareBinId } = await form.getValues();
    return String(wareBinId);
  }
  return { BinForm, resolve, code };
}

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
        // 请求层会显示服务端返回的原因，保留本次扫码内容。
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
