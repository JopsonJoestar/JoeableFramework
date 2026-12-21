import type { ApiRequestConfig } from '@joeable/core/api/request';

import type { PageResult } from '@vben/types';

import type {
  SysFileQuery,
  SysFileRow,
  SysFileUploadOptions,
  SysFileUploadResult,
} from './model';

import { requestClient } from '@joeable/core/api/request';
import { $t } from '@joeable/core/locales';

const base = '/basedata/sys-file';

export const maxUploadBytes = 100 * 1024 * 1024;

export async function uploadSysFile(
  file: File,
  options: SysFileUploadOptions = {},
) {
  if (file.size === 0 || file.size > maxUploadBytes) {
    throw new RangeError($t('admin.sysFile.sizeHint'));
  }
  return requestClient.upload<SysFileUploadResult>(
    `${base}/upload`,
    { file },
    {
      signal: options.signal,
      timeout: 0,
      onUploadProgress({ loaded, total }) {
        if (total && !options.signal?.aborted) {
          options.onProgress?.(
            Math.min(100, Math.floor((loaded * 100) / total)),
          );
        }
      },
    },
  );
}

export function getSysFileThumbnail(sysFileId: string, signal?: AbortSignal) {
  const config = {
    params: { sysFileId },
    signal,
    silent: true,
  } satisfies ApiRequestConfig;
  return requestClient.download(`${base}/thumbnail`, config);
}

export function getSysFilePage(params: SysFileQuery, signal?: AbortSignal) {
  return requestClient.get<PageResult<SysFileRow>>(`${base}/page`, {
    params,
    signal,
  });
}

export function previewSysFile(sysFileId: string, signal?: AbortSignal) {
  return requestClient.download(`${base}/preview`, {
    params: { sysFileId },
    signal,
    timeout: 0,
  });
}

export function downloadSysFile(sysFileId: string) {
  return requestClient.download(`${base}/download`, {
    params: { sysFileId },
    timeout: 0,
  });
}

export function deleteSysFileById(sysFileId: string) {
  return requestClient.post<null>(`${base}/delete-by-id`, undefined, {
    params: { sysFileId },
  });
}
