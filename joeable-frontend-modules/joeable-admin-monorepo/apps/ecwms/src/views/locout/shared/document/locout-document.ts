import type { LocoutJobDetail } from '#/api/locout/job/model';
import type { LocoutOrderDetail } from '#/api/locout/order/model';
export type DocumentType = 'job' | 'order';
export type DocumentRow = LocoutJobDetail | LocoutOrderDetail;
