import type { SysResNode } from '../sys-res/model';
export interface SysRoleAuthTree {
  children: SysResNode[];
  grantedIds: string[];
  selectableIds: string[];
}
