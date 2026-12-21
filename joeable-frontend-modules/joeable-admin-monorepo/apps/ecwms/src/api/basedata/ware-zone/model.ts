import type { AuditResult, PageQuery } from '@vben/types';

export interface WareZoneQuery extends PageQuery {
  warehouseId: string;
  keyword?: string;
  wareZoneCode?: string;
  wareZoneName?: string;
  enabled?: boolean;
}

export interface WareZoneSave {
  warehouseId: string;
  wareZoneCode: string;
  wareZoneName: string;
  wareZoneMode: string;
  wareZoneType: string;
  remark?: string;
  enabled?: boolean;
  wareZoneId?: string;
  version?: number;
}

export interface WareZoneRow extends AuditResult, WareZoneSave {
  wareZoneId: string;
  version: number;
  enabled: boolean;
}
