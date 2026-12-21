import type { LocoutAttachmentRow, LocoutJobDetail } from './model';

import { requestClient } from '@joeable/core/api/request';

import { documentApi } from '#/api/shared/document';

const jobPath = '/locout/job';
export const locoutJobApi = documentApi<LocoutJobDetail>(
  jobPath,
  'locoutJobId',
  (data) =>
    'locoutOrderId' in data && data.locoutOrderId
      ? 'create-from-order'
      : 'create',
);

export function saveAttachments(
  job: LocoutJobDetail,
  attachments: Pick<LocoutAttachmentRow, 'attachmentType' | 'sysFileId'>[],
) {
  return requestClient.post<null>(`${jobPath}/attachments`, {
    locoutJobId: job.locoutJobId,
    version: job.version,
    attachments,
  });
}
export function attachment(locoutJobId: string, locoutJobAttachmentId: string) {
  return requestClient.download(`${jobPath}/attachment`, {
    params: { locoutJobId, locoutJobAttachmentId },
    timeout: 0,
  });
}

export function batchAuditJobs(
  items: { locoutJobId: string; version: number }[],
) {
  return requestClient.post<null>(`${jobPath}/batch-audit`, { items });
}

export function batchCreateJobs(
  items: { locoutOrderId: string; version: number }[],
) {
  return requestClient.post<null>(`${jobPath}/batch-create`, { items });
}
