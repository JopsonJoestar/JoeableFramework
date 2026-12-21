import type { ValidationRequestConfig } from '@joeable/core/api/request';

import type { PageQuery, PageResult } from '@vben/types';

import type {
  StandardImportResult,
  StandardKind,
  StandardPreview,
  StandardRow,
} from '#/api/basedata/shared/standard-data/model';

import { requestClient } from '@joeable/core/api/request';

export type StandardApi = ReturnType<typeof standardApi>;

export function standardApi(kind: StandardKind) {
  const base = `/basedata/${kind}`;
  const key = `${kind}Id` as const;
  return {
    preview(signal: AbortSignal) {
      return requestClient.get<StandardPreview>(`${base}/import-preview`, {
        signal,
      });
    },
    importSelected(data: {
      codes: string[];
      previewVersion: string;
      overwrite: boolean;
    }) {
      return requestClient.post<StandardImportResult>(`${base}/import`, data);
    },
    page(
      { period, ...params }: PageQuery & { period?: string[] },
      signal: AbortSignal,
    ) {
      return requestClient.get<PageResult<StandardRow>>(`${base}/page`, {
        params: {
          ...params,
          createdFrom: period?.[0] ? `${period[0]}T00:00:00` : undefined,
          createdTo: period?.[1] ? `${period[1]}T23:59:59.999` : undefined,
        },
        signal,
      });
    },
    detail(row: StandardRow) {
      return requestClient.get<StandardRow>(`${base}/get-by-id`, {
        params: { [key]: row[key] },
      });
    },
    save(
      values: Record<string, unknown>,
      row: StandardRow | undefined,
      config: ValidationRequestConfig,
    ) {
      const data = row
        ? {
            ...values,
            [key]: row[key],
            version: row.version,
          }
        : values;
      return requestClient.post<string>(
        `${base}/${row ? 'update-by-id' : 'create'}`,
        data,
        config,
      );
    },
    enabled(row: StandardRow, enabled: boolean) {
      return requestClient.post<boolean>(`${base}/enabled`, {
        [key]: row[key],
        version: row.version,
        enabled,
      });
    },
  };
}
