import type { LocinJobDetail, LocinOrderDetail } from '#/api/locin/job/model';

export type DocumentType = 'job' | 'order';
export type DocumentRow = LocinJobDetail | LocinOrderDetail;
export type Change = 'audit' | 'delete-by-id' | 'void' | 'withdraw';
