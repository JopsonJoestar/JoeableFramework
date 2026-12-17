import type { PageQuery } from '@vben/types';

export interface SysFileUploadResult {
  sysFileId: string;
  originalFileName: string;
  fileExt: null | string;
  fileSize: number;
  contentType: null | string;
  hasThumbnail: boolean;
}

export interface SysFileUploadOptions {
  onProgress?: (percent: number) => void;
  signal?: AbortSignal;
}

export interface SysFileRow {
  hasThumbnail: boolean;
  sysFileId: string;
  originalFileName: null | string;
  fileExt: null | string;
  fileSize: null | number;
  objectType: null | string;
  objectId: null | string;
  uploaderName: null | string;
  createTime: null | string;
}

export interface SysFileQuery extends PageQuery {
  originalFileName?: string;
  fileExt?: string;
  objectType?: string;
  objectId?: string;
  startDate?: string;
  endDate?: string;
}
