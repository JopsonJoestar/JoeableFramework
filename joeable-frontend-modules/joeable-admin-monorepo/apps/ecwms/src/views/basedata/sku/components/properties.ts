import type { VbenFormSchema } from '@joeable/core/adapter/form';

import type { ExtFieldConfigRow } from '#/api/basedata/ext-field-config/model';
import type { Properties, SkuQuery } from '#/api/basedata/sku/model';

import { ref, shallowRef, watch } from 'vue';

import { $t } from '@joeable/core/locales';

import { listExtFieldConfigs } from '#/api/basedata/ext-field-config';

export function useProductFields(entruster: () => string | undefined) {
  const configs = shallowRef<ExtFieldConfigRow[]>([]);
  const loading = ref(false);
  const failed = ref(false);
  const revision = ref(0);
  watch(
    [entruster, revision],
    async ([id], _, cleanup) => {
      const controller = new AbortController();
      cleanup(() => controller.abort());
      configs.value = [];
      failed.value = false;
      loading.value = !!id;
      if (!id) return;
      try {
        const result = await listExtFieldConfigs(
          id,
          'PRODUCT',
          controller.signal,
        );
        if (!controller.signal.aborted) configs.value = result;
      } catch {
        if (!controller.signal.aborted) failed.value = true;
      } finally {
        if (!controller.signal.aborted) loading.value = false;
      }
    },
    { immediate: true },
  );
  return {
    configs,
    loading,
    failed,
    retry() {
      revision.value++;
    },
  };
}
export function propertyLabel(
  config: ExtFieldConfigRow,
  value: Properties[string] | undefined,
) {
  if (value === null || value === undefined) return '—';
  if (typeof value === 'boolean')
    return $t(value ? 'common.status.yes' : 'common.status.no');
  return (
    config.options?.find((option) => option.code === value)?.label ??
    String(value)
  );
}
export function queryField(config: ExtFieldConfigRow): VbenFormSchema {
  const fieldName = `attribute_${config.extFieldConfigId}`;
  const label = config.displayName;
  const common = { fieldName, label };
  switch (config.controlType) {
    case 'RADIO':
    case 'SELECT': {
      return {
        ...common,
        component: 'Select',
        componentProps: {
          allowClear: true,
          options: config.options.map((o) => ({
            value: o.code,
            label: o.label,
          })),
        },
      };
    }
    case 'SWITCH': {
      return {
        ...common,
        component: 'Select',
        componentProps: {
          allowClear: true,
          options: [
            { label: $t('common.status.yes'), value: 1 },
            { label: $t('common.status.no'), value: 0 },
          ],
        },
      };
    }
    case 'NUMBER': {
      return {
        ...common,
        component: 'InputNumber',
        componentProps: {
          precision: config.dataType === 'INTEGER' ? 0 : undefined,
        },
      };
    }
    case 'DATE':
    case 'DATETIME': {
      const time = config.controlType === 'DATETIME';
      return {
        ...common,
        component: 'DatePicker',
        componentProps: {
          allowClear: true,
          showTime: time,
          valueFormat: time ? 'YYYY-MM-DD HH:mm:ss' : 'YYYY-MM-DD',
        },
      };
    }
    default: {
      return {
        ...common,
        component: 'Input',
        componentProps: { allowClear: true },
      };
    }
  }
}
export interface ProductQuery extends SkuQuery {
  created?: string[];
}
export function productFilters(
  values: ProductQuery,
  configs: ExtFieldConfigRow[],
) {
  const { created, page, pageSize } = values;
  const params: SkuQuery = {
    page,
    pageSize,
    ...Object.fromEntries(
      Object.entries(values).filter(
        ([key]) => key !== 'created' && !key.startsWith('attribute_'),
      ),
    ),
  };
  if (created?.length === 2) {
    params.createTimeStart = `${created[0]} 00:00:00`;
    params.createTimeEnd = `${created[1]} 23:59:59`;
  }
  const attributes: Properties = {};
  for (const config of configs) {
    if (!config.queryVisible || config.entrusterId !== values.entrusterId)
      continue;
    const value: unknown = Reflect.get(
      values,
      `attribute_${config.extFieldConfigId}`,
    );
    if (value === '') continue;
    if (typeof value === 'number' || typeof value === 'string') {
      attributes[config.fieldName] =
        config.dataType === 'BOOLEAN' ? value === 1 : value;
    }
  }
  if (Object.keys(attributes).length > 0)
    params.skuExtJson = JSON.stringify(attributes);
  return params;
}
