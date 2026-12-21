import type { AuditResult, PageQuery } from '@vben/types';

export interface WarehouseQuery extends PageQuery {
  sysOrgId?: string;
  warehouseCode?: string;
  warehouseName?: string;
  enabled?: boolean;
}

export interface WarehouseEntruster {
  warehouseEntrusterId?: string;
  entrusterId: string;
  enabled: boolean;
  remark?: string;
  version?: number;
  removed?: boolean;
  editable?: boolean;
  customerCode?: string;
  customerName?: string;
}

export interface WarehouseSave {
  warehouseCode: string;
  warehouseName: string;
  sysOrgId: string;
  recordCode?: string;
  customsEmsNo?: string;
  timeZone?: string;
  remark?: string;
  enabled?: boolean;
  entrusters?: WarehouseEntruster[];
  warehouseId?: string;
  version?: number;
}

export interface WarehouseRow extends AuditResult, WarehouseSave {
  sysOrgName?: string;
  warehouseId: string;
  version: number;
  enabled: boolean;
}
