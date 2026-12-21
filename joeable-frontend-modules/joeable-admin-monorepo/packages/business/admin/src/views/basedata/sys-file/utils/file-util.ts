import type { SysFileQuery } from '../../../../api/basedata/sys-file/model';

export function formatFileSize(bytes: null | number | undefined) {
  if (typeof bytes !== 'number' || bytes < 0) return '';
  const units = ['B', 'KiB', 'MiB', 'GiB', 'TiB', 'PiB'];
  let size = bytes;
  let index = 0;
  while (size >= 1024 && index < units.length - 1) {
    size /= 1024;
    index++;
  }
  return `${Number(size.toFixed(2))} ${units[index]}`;
}

export function previewType(ext: null | string) {
  switch (ext?.toLowerCase()) {
    case 'bmp':
    case 'gif':
    case 'jpeg':
    case 'jpg':
    case 'png':
    case 'webp': {
      return 'image';
    }
    case 'pdf': {
      return 'pdf';
    }
    case 'csv':
    case 'txt': {
      return 'text';
    }
    default: {
      return undefined;
    }
  }
}

export type FileFilters = Omit<
  SysFileQuery,
  'endDate' | 'page' | 'pageSize' | 'startDate'
> & {
  uploadDates?: string[];
};

export function buildFileQuery(
  page: { currentPage: number; pageSize: number },
  { uploadDates, ...filters }: FileFilters,
): SysFileQuery {
  return {
    ...filters,
    page: page.currentPage,
    pageSize: page.pageSize,
    startDate: uploadDates?.[0],
    endDate: uploadDates?.[1],
  };
}
