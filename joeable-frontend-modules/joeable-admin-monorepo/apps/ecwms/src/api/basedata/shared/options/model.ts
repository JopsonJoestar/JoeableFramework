import type { PageQuery } from '@vben/types';

export type OptionSource =
  | 'country'
  | 'currency'
  | 'customer'
  | 'org'
  | 'pack'
  | 'sku'
  | 'unit'
  | 'vehicle'
  | 'ware-bin'
  | 'ware-zone'
  | 'warehouse';

export interface BaseOption {
  value: string;
  label: string;
  enabled: boolean;
  unitId?: string;
  unitCode?: string;
  unitType?: string;
  unitSymbol?: string;
  baseUnitId?: string;
  decimalPlaces?: number;
  conversionRate?: string;
  mainUnit?: string;
  innerUnit?: string;
  outerUnit?: string;
  palletUnit?: string;
  innerQty?: string;
  outerQty?: string;
  palletQty?: string;
}

export interface OptionFilters {
  baseOnly?: boolean;
  byId?: boolean;
  customerType?: string;
  entrusterId?: string;
  mainUnit?: string;
  sysOrgId?: string;
  unitType?: string;
  warehouseId?: string;
  wareZoneId?: string;
}

export interface OptionQuery extends OptionFilters, PageQuery {
  keyword?: string;
  value?: string;
}
