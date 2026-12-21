import type {
  LocoutJobDetail,
  LocoutOrderDetail,
} from '#/api/locout/job/model';

export type DocumentType = 'job' | 'order';
export type DocumentRow = LocoutJobDetail | LocoutOrderDetail;
export type Change = 'audit' | 'delete-by-id' | 'void' | 'withdraw';
