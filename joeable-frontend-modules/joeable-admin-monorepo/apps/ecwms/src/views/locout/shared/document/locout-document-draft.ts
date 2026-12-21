import type { Properties } from '#/api/basedata/sku/model';
import type { LocoutJobTaskItemRow } from '#/api/locout/job-task/model';
import type { LocoutJobDetail } from '#/api/locout/job/model';
import type {
  LocoutOrderDetail,
  LocoutOrderItemRow,
} from '#/api/locout/order/model';
import type { LocoutTotals } from '#/api/locout/shared/document/model';
import type {
  DocumentRow,
  DocumentType,
} from '#/views/locout/shared/document/locout-document';

export type Entry = Partial<LocoutJobTaskItemRow & LocoutOrderItemRow> & {
  itemExtJson: Properties;
};
export type Draft = Partial<
  Omit<LocoutJobDetail & LocoutOrderDetail, 'items' | 'locoutExtJson'>
> & { items: Entry[]; locoutExtJson: Properties };
const orderFields = [
  'warehouseId',
  'entrusterId',
  'locoutType',
  'bonded',
  'customerOrderNo',
  'sendingTime',
  'deliveringTime',
  'carrierId',
  'carrierContactName',
  'carrierContactPhone',
  'vehicleNo',
  'vehicleType',
  'expressCode',
  'expressNo',
  'expressSortingCode',
  'platformCode',
  'platformName',
  'platformOrderNo',
  'customsInvtNo',
  'consigneeId',
  'consigneeName',
  'consigneeContactName',
  'consigneeContactPhone',
  'postalCode',
  'consigneeRegionCode',
  'consigneeProvince',
  'consigneeCity',
  'consigneeDistrict',
  'consigneeAddress',
  'consigneeCountryCode',
  'remark',
  'returnReason',
] as const;
const jobFields = [
  'warehouseId',
  'entrusterId',
  'locoutType',
  'bonded',
  'customerOrderNo',
  'sendingTime',
  'deliveringTime',
  'carrierId',
  'carrierContactName',
  'carrierContactPhone',
  'vehicleNo',
  'vehicleType',
  'expressCode',
  'expressNo',
  'expressSortingCode',
  'platformCode',
  'platformName',
  'platformOrderNo',
  'customsInvtNo',
  'consigneeId',
  'consigneeName',
  'consigneeContactName',
  'consigneeContactPhone',
  'postalCode',
  'consigneeRegionCode',
  'consigneeProvince',
  'consigneeCity',
  'consigneeDistrict',
  'consigneeAddress',
  'consigneeCountryCode',
  'remark',
  'locoutOrderId',
  'jobMode',
  'handlingMode',
  'loadingTeamId',
  'forkliftTeamId',
  'craneProviderId',
  'tallyCompanyId',
  'palletQty',
] as const;
const itemFields = [
  'locoutOrderItemId',
  'shipperId',
  'supplierId',
  'skuId',
  'barcode',
  'batchNo',
  'palletNo',
  'productionDate',
  'expiryDate',
  'countryCode',
  'packId',
  'pieceUnit',
  'price',
  'currencyCode',
  'remark',
  'orderPiece',
  'orderQty',
  'orderVolume',
  'orderNetWeight',
  'orderGrossWeight',
  'qcStatus',
] as const;
const taskFields = [
  'locoutJobTaskItemId',
  'locoutOrderItemId',
  'shipperId',
  'supplierId',
  'skuId',
  'barcode',
  'batchNo',
  'palletNo',
  'productionDate',
  'expiryDate',
  'countryCode',
  'packId',
  'pieceUnit',
  'price',
  'currencyCode',
  'remark',
  'taskPiece',
  'taskQty',
  'taskVolume',
  'taskNetWeight',
  'taskGrossWeight',
  'qcStatus',
] as const;
export function numeric(input?: number | string) {
  const value = input?.toString();
  return value?.includes('.')
    ? value.replace(/0+$/, '').replace(/\.$/, '')
    : value;
}
export function byUnit(
  rows: LocoutTotals[] | undefined,
  key: keyof LocoutTotals,
) {
  return (
    rows?.map((r) => `${numeric(r[key]) ?? '—'} ${r.unit}`).join(' · ') || '—'
  );
}

// 按六位小数整数计算，避免将主数量、件数和金额转为二进制浮点数。
const scale = 1_000_000n;
function scaled(input: number | string) {
  const [i, d = ''] = String(input).split('.');
  return BigInt((i || '0') + d.padEnd(6, '0').slice(0, 6));
}
function decimal(n: bigint) {
  return numeric(`${n / scale}.${String(n % scale).padStart(6, '0')}`) ?? '0';
}
export function proportional(
  value?: string,
  numerator?: string,
  denominator?: string,
) {
  if (!value || !numerator || !denominator || !scaled(denominator))
    return undefined;
  const d = scaled(denominator);
  return decimal((scaled(value) * scaled(numerator) + d / 2n) / d);
}
export function sumLines(items: Entry[], key: keyof Entry, unit: keyof Entry) {
  const groups = new Map<string, bigint>();
  for (const item of items) {
    const code = item[unit];
    const amount = item[key];
    if (
      (typeof amount === 'number' || typeof amount === 'string') &&
      typeof code === 'string' &&
      code
    ) {
      groups.set(code, (groups.get(code) ?? 0n) + scaled(amount));
    }
  }
  return (
    [...groups].map(([code, n]) => `${decimal(n)} ${code}`).join(' · ') || '—'
  );
}
// 下达全部余量时使用累计值的差额，避免最后一车重复舍入。
function remaining(total?: string, assigned?: string) {
  if (!total) return undefined;
  const remainder = scaled(total) - scaled(assigned ?? '0');
  return decimal(remainder > 0n ? remainder : 0n);
}
export function draft(
  type: DocumentType,
  row?: DocumentRow,
  copy = false,
): Draft {
  if (!row)
    return {
      bonded: false,
      locoutType: 'CONSIGNMENT',
      locoutExtJson: {},
      items: [],
    };
  const assign = type === 'job' && !('locoutJobId' in row);
  const items: Entry[] = row.items.map((line) => {
    const item: Entry = { ...line, itemExtJson: { ...line.itemExtJson } };
    if (copy) {
      delete item.locoutOrderItemId;
      delete item.locoutOrderId;
      delete item.locoutStatus;
      delete item.version;
    }
    if (assign) {
      item.taskQty = item.availableQty;
      item.taskPiece = remaining(item.orderPiece, item.taskPiece);
      item.taskVolume = remaining(item.orderVolume, item.taskVolume);
      item.taskNetWeight = remaining(item.orderNetWeight, item.taskNetWeight);
      item.taskGrossWeight = remaining(
        item.orderGrossWeight,
        item.taskGrossWeight,
      );
    }
    return item;
  });
  const data: Draft = {
    ...row,
    items,
    locoutExtJson: { ...row.locoutExtJson },
  };
  if (copy) {
    delete data.locoutOrderNo;
    delete data.locoutOrderId;
    delete data.version;
    delete data.locoutStatus;
    delete data.expressNo;
    delete data.platformOrderNo;
  }
  return data;
}
function pick<T extends object>(source: T, keys: readonly (keyof T)[]) {
  return Object.fromEntries(
    keys.map((k) => [k, source[k] === '' ? undefined : source[k]]),
  );
}
export function payload(type: DocumentType, data: Draft) {
  const job = type === 'job';
  return {
    ...pick(data, job ? jobFields : orderFields),
    ...(job
      ? { locoutJobId: data.locoutJobId }
      : { locoutOrderId: data.locoutOrderId }),
    version: data.version,
    locoutExtJson: data.locoutExtJson,
    items: data.items.map((i) => ({
      ...pick(i, job ? taskFields : itemFields),
      itemExtJson: i.itemExtJson,
    })),
  };
}
