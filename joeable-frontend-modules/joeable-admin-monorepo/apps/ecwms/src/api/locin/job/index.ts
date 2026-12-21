import type { LocinAttachmentRow, LocinJobDetail } from './model';

import { requestClient } from '@joeable/core/api/request';

import { documentApi } from '#/api/shared/document';

const jobPath = '/locin/job';
export const locinJobApi = documentApi<LocinJobDetail>(jobPath, 'locinJobId');

export function saveAttachments(
  job: LocinJobDetail,
  attachments: Pick<LocinAttachmentRow, 'attachmentType' | 'sysFileId'>[],
) {
  return requestClient.post<null>(`${jobPath}/attachments`, {
    locinJobId: job.locinJobId,
    version: job.version,
    attachments,
  });
}
export function attachment(locinJobId: string, locinJobAttachmentId: string) {
  return requestClient.download(`${jobPath}/attachment`, {
    params: { locinJobId, locinJobAttachmentId },
    timeout: 0,
  });
}
