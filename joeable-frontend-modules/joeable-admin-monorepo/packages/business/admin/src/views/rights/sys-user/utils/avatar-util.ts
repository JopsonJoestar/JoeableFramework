import { loadListImage } from '@joeable/core/utils/list-image';

import { getSysUserAvatar } from '../../../../api/rights/sys-user';

export function loadUserAvatar(id: string, signal: AbortSignal) {
  return loadListImage(
    (abortSignal) => getSysUserAvatar(id, abortSignal),
    signal,
  );
}

export function avatarColor(id: string) {
  let hash = 0;
  for (const letter of id) {
    hash = (hash * 31 + (letter.codePointAt(0) ?? 0)) % 360;
  }
  return `hsl(${hash} 52% 38%)`;
}
