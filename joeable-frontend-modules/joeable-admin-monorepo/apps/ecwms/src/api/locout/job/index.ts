import type { LocoutAttachmentRow, LocoutJobDetail } from './model';

import { requestClient } from '@joeable/core/api/request';

export const jobPath = '/locout/job';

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
