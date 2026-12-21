import type { VbenFormSchema } from '@joeable/core/adapter/form';
import type { VxeTableGridOptions } from '@joeable/core/adapter/vxe-table';

import type { StockRow } from '#/api/stock/item/model';
import type { StockTab } from '#/views/stock/item/stock-item-tabs';

import { markRaw } from 'vue';

import { WarehouseSelect } from '#/components/basedata';
import { label } from '#/components/stock/stock-label';

const dictionaries: Record<string, string> = {
  qcStatus: 'QC_STATUS',
  stockStage: 'STOCK_STAGE',
  changeType: 'STOCK_CHANGE',
};

export function schema(tab: StockTab): VbenFormSchema[] {
  const filters = [
    'client',
    'owner',
    'sku',
    'batchNo',
    'palletNo',
    'wareBinCode',
    'locinJobNo',
    'locinOrderNo',
    'locnerCountNo',
  ];
  if (tab !== 'origins') filters.push('qcStatus', 'stockStage');
  if (tab === 'events') filters.push('changeType', 'bizNo');
  const form: VbenFormSchema[] = [
    {
      fieldName: 'warehouseId',
      label: label('warehouseId'),
      component: markRaw(WarehouseSelect),
      modelPropName: 'value',
      componentProps: { allowClear: true },
    },
  ];
  for (const fieldName of filters) {
    const dictCode = dictionaries[fieldName];
    form.push({
      fieldName,
      label: label(fieldName),
      component: dictCode ? 'JoeDictSelect' : 'Input',
      componentProps: dictCode
        ? { allowClear: true, dictCode }
        : { allowClear: true },
    });
  }
  return form;
}
const viewFields: Record<StockTab, string> = {
  summary:
    'skuName qcStatus stockQty availableQty receivingQty defectiveQty stockPiece moveUsedQty locoutUsedQty usedQty frozenQty warehouseName entrusterName shipperName',
  details:
    'skuName qcStatus stockStage wareBinCode stockQty availableQty stockPiece batchNo palletNo warehouseName entrusterName shipperName wareZoneName packName productionDate expiryDate moveUsedQty locoutUsedQty usedQty frozenQty stockNetWeight stockGrossWeight stockVolume stockArea receiveTime stockOriginId locinJobNo createName createTime updateName updateTime',
  origins:
    'skuName receiveTime locnerCountNo locinJobNo locinOrderNo actQty actPiece cancelled originalPalletNo batchNo warehouseName entrusterName shipperName wareBinCode packName productionDate expiryDate countryCode bonded recordCode customsEmsNo customsRecordNo hsCode stockOriginId locinJobActItemId createName createTime',
  events:
    'skuName changeType deltaQty beforeQty afterQty deltaUsedQty deltaFrozenQty wareBinCode eventTime createName bizNo stockStage qcStatus palletNo batchNo warehouseName entrusterName shipperName deltaPiece deltaGrossWeight deltaNetWeight deltaVolume deltaArea beforeUsedQty afterUsedQty beforeFrozenQty afterFrozenQty stockEventId stockOriginId locinJobNo locnerCountNo',
};
const unitFields: Record<string, string> = {
  Piece: 'pieceUnitName',
  Weight: 'weightUnit',
  Area: 'areaUnit',
  Volume: 'volumeUnit',
  Qty: 'qtyUnitName',
};
export function columns(
  tab: StockTab,
  narrow = false,
): NonNullable<VxeTableGridOptions<StockRow>['columns']> {
  const fields = viewFields[tab].split(' ');
  if (narrow) {
    const primary = {
      summary: 'stockQty',
      details: 'stockQty',
      events: 'deltaQty',
      origins: 'actQty',
    }[tab];
    fields.splice(fields.indexOf(primary), 1);
    fields.splice(1, 0, primary);
  }
  return fields.map((field) => {
    const dictCode = dictionaries[field];
    const unit = Object.entries(unitFields).find(([end]) =>
      field.endsWith(end),
    )?.[1];
    const date = field.endsWith('Time');
    let slot;
    if (dictCode) slot = 'dict';
    else if (unit) slot = 'amount';
    else if (date) slot = 'date';
    else if (['bonded', 'cancelled', 'skuName'].includes(field)) slot = field;

    let minWidth = 132;
    if (narrow && field === fields[0]) minWidth = 145;
    else if (narrow && field === fields[1]) minWidth = 106;
    else if (date) minWidth = 175;
    else if (field === 'skuName') minWidth = 196;
    else if (field.endsWith('No') || field.endsWith('Id')) minWidth = 200;
    else if (dictCode) minWidth = 112;
    return {
      field,
      title: label(
        tab === 'events' && field === 'createName' ? 'operator' : field,
      ),
      minWidth,
      align: unit ? 'right' : 'left',
      showOverflow: 'tooltip',
      params: { dictCode, unit },
      slots: slot ? { default: slot } : undefined,
    };
  });
}
