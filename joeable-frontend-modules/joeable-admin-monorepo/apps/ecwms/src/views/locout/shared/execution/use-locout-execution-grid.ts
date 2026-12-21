import type { VbenFormSchema } from '@joeable/core/adapter/form';
import type { VxeTableGridOptions } from '@joeable/core/adapter/vxe-table';

import type { PageQuery, PageResult } from '@vben/types';

import { computed, markRaw, ref, watch } from 'vue';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { usePageQuery } from '@joeable/core/hooks/use-page-query';
import { useTableActions } from '@joeable/core/hooks/use-table-actions';
import { $t } from '@joeable/core/locales';
import { message, Modal } from 'antdv-next';

import { WarehouseSelect } from '#/components/basedata';
import { pendingField } from '#/components/dashboard/pending-task-field';

export const label = (key: string) => $t(`locoutExecution.${key}`);
export const permit = (
  area: 'JobPick' | 'JobReview' | 'JobWave' | 'Load',
  action: string,
) => `Ecwms:Locout:${area}:${action}`;

export function ask(action: string, name: string, submit: () => Promise<void>) {
  Modal.confirm({
    title: $t('common.message.confirmAction', { action, name }),
    okText: action,
    async onOk() {
      await submit();
      message.success($t('common.message.saved'));
    },
  });
}

export function warehouseField(value?: string): VbenFormSchema {
  return {
    component: markRaw(WarehouseSelect),
    modelPropName: 'value',
    fieldName: 'warehouseId',
    label: label('warehouseId'),
    defaultValue: value,
    rules: 'required',
  };
}

export function col(field: string, minWidth = 128, slot?: string) {
  return {
    field,
    title: label(field),
    minWidth,
    slots: slot ? { default: slot } : undefined,
  };
}

export const actionsColumn = {
  field: 'actions',
  title: $t('common.field.operation'),
  width: 148,
  fixed: 'right' as const,
  slots: { default: 'actions' },
};

export function useLocoutExecutionGrid<
  T extends { warehouseId: string },
>(options: {
  title: string;
  keyField: string;
  query: (params: PageQuery, signal: AbortSignal) => Promise<PageResult<T>>;
  columns: VxeTableGridOptions<T>['columns'];
  initialWarehouse?: string;
  exceptionOnly?: boolean;
  fixedWarehouseId?: string;
  jobId?: string;
  dict?: string;
  select?: boolean;
  onSelectionChange?: () => void;
  height?: number;
}) {
  const { failed, loadingRows, gridClass, proxyConfig, appliedFilters } =
    usePageQuery(
      async (
        page,
        filters: { warehouseId?: string; keyword?: string; status?: number },
        signal,
      ) => {
        const warehouseId = options.fixedWarehouseId ?? filters.warehouseId;
        if (!warehouseId) return { items: [], total: 0 };
        const params = {
          ...filters,
          warehouseId,
          locoutJobId: options.jobId,
          page: page.currentPage,
          pageSize: page.pageSize,
        };
        return options.query(params, signal);
      },
    );
  const schema: VbenFormSchema[] = [];
  if (!options.fixedWarehouseId)
    schema.push(warehouseField(options.initialWarehouse));
  if (options.title === 'pickList' && !options.fixedWarehouseId)
    schema.push({
      ...pendingField(['EXCEPTION'], 'exceptionOnly'),
      defaultValue: options.exceptionOnly,
    });
  schema.push({
    fieldName: 'keyword',
    component: 'Input',
    label: label('keyword'),
    componentProps: { maxlength: 100, allowClear: true },
  });
  if (options.dict)
    schema.push({
      fieldName: 'status',
      label: label('status'),
      component: 'JoeDictSelect',
      componentProps: { dictCode: options.dict, allowClear: true },
    });
  const selected = ref(0);
  const { actionWidth, maxVisible } = useTableActions('compact');
  const columns = computed(() =>
    options.columns?.map((column) =>
      column === actionsColumn
        ? { ...column, width: actionWidth.value }
        : column,
    ),
  );
  const [Grid, grid] = useVbenVxeGrid<T>({
    gridClass,
    tableTitle: label(options.title),
    formOptions: { schema, showCollapseButton: false },
    gridOptions: {
      height: options.height ?? 'auto',
      columns: columns.value,
      rowConfig: { keyField: options.keyField, isHover: true },
      checkboxConfig: options.select ? { reserve: true } : undefined,
      cellConfig: { height: 52 },
      pagerConfig: {
        enabled: true,
        pagerCount: 5,
        pageSize: 20,
        pageSizes: [10, 20, 50, 100],
      },
      toolbarConfig: { custom: true },
      proxyConfig: proxyConfig((): Record<string, unknown> =>
        grid.formApi.getLatestSubmissionValues(),
      ),
    },
    gridEvents: {
      checkboxChange: recount,
      checkboxAll: recount,
    },
  });
  function selections(): T[] {
    return [
      ...grid.grid.getCheckboxReserveRecords(),
      ...grid.grid.getCheckboxRecords(),
    ];
  }
  function recount() {
    selected.value = selections().length;
    options.onSelectionChange?.();
  }
  watch(loadingRows, (v) => grid.setLoading(v));
  watch(columns, (value) => grid.setGridOptions({ columns: value }));
  async function warehouse() {
    if (options.fixedWarehouseId) return options.fixedWarehouseId;
    const { warehouseId } = await grid.formApi.getValues();
    if (loadingRows.value) return undefined;
    if (!warehouseId || !appliedFilters.value?.warehouseId) {
      message.warning(label('selectWarehouse'));
      return undefined;
    }
    if (failed.value || warehouseId !== appliedFilters.value.warehouseId) {
      message.warning($t('ecwms.queryWarehouse'));
      return undefined;
    }
    return appliedFilters.value.warehouseId;
  }
  async function refresh() {
    await grid.query();
  }
  return {
    Grid,
    grid,
    failed,
    loadingRows,
    appliedFilters,
    maxVisible,
    refresh,
    warehouse,
    selected,
    selections,
  };
}
