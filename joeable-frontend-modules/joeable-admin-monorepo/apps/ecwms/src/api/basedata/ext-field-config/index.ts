import type { PageResult } from '@vben/types';

import type {
  ExtFieldConfigQuery,
  ExtFieldConfigRow,
  ExtFieldConfigSave,
} from './model';

import { requestClient } from '@joeable/core/api/request';
const base = '/basedata/ext-field-config';

export function getExtFieldConfigPage(
  params: ExtFieldConfigQuery,
  signal: AbortSignal,
) {
  return requestClient.get<PageResult<ExtFieldConfigRow>>(`${base}/page`, {
    params,
    signal,
  });
}
export function getExtFieldConfigById(
  extFieldConfigId: string,
  signal?: AbortSignal,
) {
  return requestClient.get<ExtFieldConfigRow>(`${base}/get-by-id`, {
    params: { extFieldConfigId },
    signal,
  });
}
export function saveExtFieldConfig(data: ExtFieldConfigSave) {
  return requestClient.post<string>(
    `${base}/${data.extFieldConfigId ? 'update-by-id' : 'create'}`,
    data,
  );
}
export function setExtFieldConfigEnabled(
  { extFieldConfigId, version }: ExtFieldConfigRow,
  enabled: boolean,
) {
  return requestClient.post<boolean>(`${base}/enabled`, {
    extFieldConfigId,
    version,
    enabled,
  });
}
export function deleteExtFieldConfigById({
  extFieldConfigId,
  version,
}: ExtFieldConfigRow) {
  return requestClient.post<null>(`${base}/delete-by-id`, {
    extFieldConfigId,
    version,
  });
}
export function listExtFieldConfigs(
  entrusterId: string,
  extScope: string,
  signal?: AbortSignal,
) {
  return requestClient.get<ExtFieldConfigRow[]>(`${base}/list`, {
    params: { entrusterId, extScope },
    signal,
  });
}
