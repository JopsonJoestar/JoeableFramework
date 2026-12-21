import type { LocinJobDetail } from '#/api/locin/job/model';
import type { LocinOrderDetail } from '#/api/locin/order/model';
export type DocumentType = 'job' | 'order';
export type DocumentRow = LocinJobDetail | LocinOrderDetail;
