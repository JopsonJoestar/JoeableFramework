import type { AuditResult, PageQuery } from '@vben/types';

export interface VehicleQuery extends PageQuery {
  vehicleNo?: string;
  vehicleType?: string;
  driverName?: string;
  driverPhone?: string;
  companyName?: string;
  enabled?: boolean;
  createStart?: string;
  createEnd?: string;
}

export interface VehicleRow extends AuditResult {
  vehicleId: string;
  version: number;
  vehicleNo: string;
  vehicleType: string;
  companyName?: string;
  driverName?: string;
  driverIdCard?: string;
  driverPhone?: string;
  vehicleWeight?: number | string;
  weightUnit?: string;
  enabled: boolean;
  remark?: string;
}

export type VehicleSave = Partial<Omit<VehicleRow, keyof AuditResult>>;
