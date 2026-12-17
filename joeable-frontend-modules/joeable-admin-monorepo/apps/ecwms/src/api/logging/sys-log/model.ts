import type { PageQuery } from '@vben/types';

export interface SysLogQuery extends PageQuery {
  moduleName?: string;
  operationName?: string;
  success?: boolean;
  businessId?: string;
  traceId?: string;
  startTime?: string;
  endTime?: string;
}

export interface SysLogRow {
  sysLogId: string;
  moduleName: null | string;
  operationName: null | string;
  operatorId: null | string;
  operationTime: null | string;
  durationMs: null | number;
  success: boolean | null;
  operatorCode: null | string;
  operatorName: null | string;
}

export interface SysLogDetail extends SysLogRow {
  businessId: null | string;
  durationReport: null | string;
  httpMethod: null | string;
  routePattern: null | string;
  resultCode: null | number;
  httpStatusCode: null | number;
  exceptionType: null | string;
  traceId: null | string;
}
