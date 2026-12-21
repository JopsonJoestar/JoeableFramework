import type { PickRow } from '../job-pick/model';
import type { WaveGroup, WaveJobRow, WavePreview, WaveRow } from './model';

import { requestClient } from '@joeable/core/api/request';

import { page } from '../shared/execution/execution-page';

const wave = '/locout/job-wave';
export const wavePage = page<WaveRow>(`${wave}/page`);
export const waveCandidates = page<WaveJobRow>(`${wave}/candidates`);
export function wavePickItems(
  warehouseId: string,
  locoutJobWaveId: string,
  signal: AbortSignal,
) {
  return requestClient.get<PickRow[]>(`${wave}/pick-items`, {
    params: { warehouseId, locoutJobWaveId },
    signal,
  });
}

export function previewWave(data: WaveGroup) {
  return requestClient.post<WavePreview[]>(`${wave}/preview`, data);
}

export function createWave(data: WaveGroup) {
  return requestClient.post<string[]>(`${wave}/create`, data);
}

export function auditWave({
  warehouseId,
  locoutJobWaveId,
  version,
  waveStatus,
}: WaveRow) {
  return requestClient.post<null>(`${wave}/audit`, {
    warehouseId,
    locoutJobWaveId,
    version,
    audit: waveStatus === 0,
  });
}

export function cancelWave(
  { warehouseId, locoutJobWaveId, version }: WaveRow,
  reason: string,
) {
  return requestClient.post<null>(`${wave}/cancel`, {
    warehouseId,
    locoutJobWaveId,
    version,
    reason,
  });
}
