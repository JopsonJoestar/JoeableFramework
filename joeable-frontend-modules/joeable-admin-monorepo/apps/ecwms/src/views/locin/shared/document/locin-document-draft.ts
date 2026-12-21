import type { Properties } from '#/api/basedata/sku/model';
import type {
  LocinJobDetail,
  LocinJobTaskItemRow,
} from '#/api/locin/job/model';
import type {
  LocinOrderDetail,
  LocinOrderItemRow,
} from '#/api/locin/order/model';
import type { LocinTotals } from '#/api/locin/shared/document/model';
import type {
  DocumentRow,
  DocumentType,
} from '#/views/locin/shared/document/locin-document';

export type Entry = Partial<LocinJobTaskItemRow & LocinOrderItemRow> & {
  itemExtJson: Properties;
};
export type Draft = Partial<
  Omit<LocinJobDetail & LocinOrderDetail, 'items' | 'locinExtJson'>
> & { items: Entry[]; locinExtJson: Properties };
const orderFields = [
  'customerOrderNo',
  'locinType',
  'arrivingTime',
  'warehouseId',
  'bonded',
  'entrusterId',
  'supplierId',
  'supplierContactName',
  'supplierContactPhone',
  'billNo',
  'containerNo',
  'sealNo',
  'voyageNo',
  'palletQty',
  'vehicleNo',
  'vehicleType',
  'returnReason',
  'remark',
] as const;
const jobFields = [
  'locinOrderId',
  'customerOrderNo',
  'locinType',
  'arrivingTime',
  'warehouseId',
  'bonded',
  'entrusterId',
  'supplierId',
  'supplierContactName',
  'supplierContactPhone',
  'billNo',
  'containerNo',
  'sealNo',
  'voyageNo',
  'palletQty',
  'vehicleNo',
  'vehicleType',
  'carrierId',
  'carrierContactName',
  'carrierContactPhone',
  'jobMode',
  'handlingMode',
  'loadingTeamId',
  'forkliftTeamId',
  'craneProviderId',
  'tallyCompanyId',
  'arrivedTime',
  'remark',
] as const;
const itemFields = [
  'locinOrderItemId',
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
] as const;
const taskFields = [
  'locinJobTaskItemId',
  'locinOrderItemId',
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
] as const;
export function numeric(input?: number | string) {
  const value = input?.toString();
  return value?.includes('.')
    ? value.replace(/0+$/, '').replace(/\.$/, '')
    : value;
}
export function byUnit(
  rows: LocinTotals[] | undefined,
  key: keyof LocinTotals,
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
export function draft(
  type: DocumentType,
  row?: DocumentRow,
  copy = false,
): Draft {
  if (!row)
    return {
      bonded: false,
      locinType: 'CONSIGNMENT',
      locinExtJson: {},
      items: [],
    };
  const assign = type === 'job' && !('locinJobId' in row);
  const items: Entry[] = row.items.map((line) => {
    const item: Entry = { ...line, itemExtJson: { ...line.itemExtJson } };
    if (copy) delete item.locinOrderItemId;
    if (assign) {
      item.taskQty = item.availableQty;
      item.taskPiece = proportional(
        item.orderPiece,
        item.taskQty,
        item.orderQty,
      );
      item.taskVolume = proportional(
        item.orderVolume,
        item.taskQty,
        item.orderQty,
      );
      item.taskGrossWeight = proportional(
        item.orderGrossWeight,
        item.taskQty,
        item.orderQty,
      );
      item.taskNetWeight = proportional(
        item.orderNetWeight,
        item.taskQty,
        item.orderQty,
      );
    }
    return item;
  });
  const data: Draft = { ...row, items, locinExtJson: { ...row.locinExtJson } };
  if (copy) {
    delete data.locinOrderNo;
    delete data.locinOrderId;
    delete data.version;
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
      ? { locinJobId: data.locinJobId }
      : { locinOrderId: data.locinOrderId }),
    version: data.version,
    locinExtJson: data.locinExtJson,
    items: data.items.map((i) => ({
      ...pick(i, job ? taskFields : itemFields),
      itemExtJson: i.itemExtJson,
    })),
  };
}
