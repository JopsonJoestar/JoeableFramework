import type { AuditResult, PageQuery } from '@vben/types';

export type FieldType =
  | 'BOOLEAN'
  | 'DATE'
  | 'DATETIME'
  | 'DECIMAL'
  | 'INTEGER'
  | 'STRING';
export type FieldControl =
  | 'DATE'
  | 'DATETIME'
  | 'INPUT'
  | 'NUMBER'
  | 'RADIO'
  | 'SELECT'
  | 'SWITCH'
  | 'TEXTAREA';
export interface ExtFieldOption {
  code: string;
  label: string;
}

export interface ExtFieldConfigSave {
  extFieldConfigId?: string;
  version?: number;
  entrusterId?: string;
  extScope: string;
  fieldName: string;
  displayName: string;
  dataType: FieldType;
  controlType: FieldControl;
  required: boolean;
  formVisible: boolean;
  detailVisible: boolean;
  queryVisible: boolean;
  listVisible: boolean;
  sortNo: null | number;
  remark?: string;
  options: ExtFieldOption[];
}

export interface ExtFieldConfigRow extends AuditResult, ExtFieldConfigSave {
  extFieldConfigId: string;
  version: number;
  enabled: boolean;
  entrusterId: string;
  entrusterName?: string;
  locked: boolean;
}

export interface ExtFieldConfigQuery extends PageQuery {
  entrusterId?: string;
  extScope?: string;
  fieldName?: string;
  displayName?: string;
  dataType?: string;
  locked?: boolean;
  enabled?: boolean;
}
