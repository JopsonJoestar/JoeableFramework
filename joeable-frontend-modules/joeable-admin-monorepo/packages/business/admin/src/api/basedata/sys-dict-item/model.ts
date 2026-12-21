export interface SysDictItemRow {
  sysDictId: string;
  sysDictItemId: string;
  sysDictItemCode: string;
  sysDictItemName: string;
  sortNo: number;
  enabled: boolean;
  color: null | string;
  remark: null | string;
}

export type SysDictItemSave = Omit<
  SysDictItemRow,
  'enabled' | 'sysDictId' | 'sysDictItemId'
> & {
  sysDictId?: string;
  sysDictItemId?: string;
  enabled?: boolean;
};
