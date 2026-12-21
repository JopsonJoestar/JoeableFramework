import type { PageQuery } from '@vben/types';

export const SysDictCode = {
  SYS_DICT_COLOR: 'SYS_DICT_COLOR',
  SYS_ORG_TYPE: 'SYS_ORG_TYPE',
  SYS_RES_TYPE: 'SYS_RES_TYPE',
  DATA_SCOPE: 'DATA_SCOPE',
  SYS_RES_IMPORT_ACTION: 'SYS_RES_IMPORT_ACTION',
} as const;

export interface SysDictRow {
  sysDictId: string;
  sysDictCode: string;
  sysDictName: string;
  enabled: boolean;
  fixed: boolean;
  sortNo: number;
  remark: null | string;
}

export interface SysDictQuery extends PageQuery {
  keyword?: string;
  sysDictCode?: string;
  sysDictName?: string;
  enabled?: boolean;
  fixed?: boolean;
}

export type SysDictSave = Omit<
  SysDictRow,
  'enabled' | 'fixed' | 'sysDictId'
> & {
  enabled?: boolean;
  sysDictId?: string;
};

export interface SysDictSyncResult {
  createdDicts: number;
  createdItems: number;
  skippedDicts: number;
  skippedItems: number;
  removed: string[];
  conflicts: string[];
}
