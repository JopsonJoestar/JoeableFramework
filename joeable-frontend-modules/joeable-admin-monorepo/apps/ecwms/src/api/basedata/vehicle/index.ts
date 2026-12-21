import type { ValidationRequestConfig } from '@joeable/core/api/request';

import type { PageResult } from '@vben/types';

import type { VehicleQuery, VehicleRow, VehicleSave } from './model';

import { requestClient } from '@joeable/core/api/request';

const base = '/basedata/vehicle';

export function getVehiclePage(params: VehicleQuery, signal?: AbortSignal) {
  return requestClient.get<PageResult<VehicleRow>>(`${base}/page`, {
    params,
    signal,
  });
}

export function getVehicleById(vehicleId: string, signal?: AbortSignal) {
  return requestClient.get<VehicleRow>(`${base}/get-by-id`, {
    params: { vehicleId },
    signal,
  });
}

export function getVehicleIdentity(vehicleId: string) {
  return requestClient.get<string>(`${base}/identity`, {
    params: { vehicleId },
  });
}

export function saveVehicle(
  data: VehicleSave,
  config?: ValidationRequestConfig,
) {
  return requestClient.post<string>(
    `${base}/${data.vehicleId ? 'update-by-id' : 'create'}`,
    data,
    config,
  );
}

export function setVehicleEnabled(
  { vehicleId, version }: VehicleRow,
  enabled: boolean,
) {
  return requestClient.post<boolean>(`${base}/enabled`, {
    vehicleId,
    version,
    enabled,
  });
}

export function deleteVehicleById({ vehicleId, version }: VehicleRow) {
  return requestClient.post<null>(`${base}/delete-by-id`, {
    vehicleId,
    version,
  });
}
