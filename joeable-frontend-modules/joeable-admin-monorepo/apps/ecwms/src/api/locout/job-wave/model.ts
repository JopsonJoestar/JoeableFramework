import type { ExecutionLineParam } from '../shared/execution/model';

export interface WaveJobRow {
  warehouseId: string;
  locoutJobId: string;
  locoutJobNo: string;
  locoutOrderNo?: string;
  entrusterId: string;
  entrusterName: string;
  locoutJobWaveId?: string;
  carrierId: string;
  carrierName?: string;
  bonded: boolean;
  platformCode: string;
  sendingTime: string;
  version: number;
}

export interface WavePreview {
  ruleName: string;
  jobs: string[];
  orderCount: number;
}

export interface WaveRow {
  warehouseId: string;
  locoutJobWaveId: string;
  locoutJobWaveNo: string;
  entrusterName: string;
  carrierName: string;
  bonded: boolean;
  waveStatus: number;
  startTime: string;
  finishTime: string;
  cancelReason: string;
  jobCount: number;
  createTime: string;
  version: number;
}

export interface WaveGroup {
  warehouseId: string;
  automatic: boolean;
  remark?: string;
  items: ExecutionLineParam[];
}
