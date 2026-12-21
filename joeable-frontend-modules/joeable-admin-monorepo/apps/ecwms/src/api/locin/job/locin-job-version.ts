import type { LocinJobDetail } from './model';

export function jobVersion({ locinJobId, version }: LocinJobDetail) {
  return { locinJobId, version };
}
