export type ResourceTreeCode = string;
export interface SysResTreeOption {
  code: ResourceTreeCode;
  label: string;
  website: boolean;
}
export const ResourceType = {
  FOLDER: 'FOLDER',
  MENU: 'MENU',
  BUTTON: 'BUTTON',
} as const;
export type ResourceTypeCode = (typeof ResourceType)[keyof typeof ResourceType];

export interface SysResRow {
  enabled: boolean;
  parentId: string;
  permission: null | string;
  routeName: null | string;
  routePath: null | string;
  sortNo: number;
  sysResId: string;
  sysResName: string;
  sysResType: ResourceTypeCode;
}

export interface SysResNode extends SysResRow {
  children: SysResNode[];
}

export interface SysResTree {
  children: SysResNode[];
  rootId: string;
}

export interface SysResDetail extends SysResRow {
  component: null | string;
  granted: boolean;
  remark: null | string;
  routeMeta: null | {
    hideInMenu?: boolean;
    icon?: string;
    keepAlive?: boolean;
  };
}

export interface SysResSave extends Omit<SysResDetail, 'granted' | 'sysResId'> {
  sysResId?: string;
  treeCode: ResourceTreeCode;
}

export interface ResourceImport {
  treeCode: ResourceTreeCode;
  children: unknown[];
}
export const ImportAction = {
  CREATE: 'CREATE',
  SKIP: 'SKIP',
  CONFLICT: 'CONFLICT',
} as const;
export type ImportActionCode = (typeof ImportAction)[keyof typeof ImportAction];

export interface ImportResult {
  created: number;
  skipped: number;
  conflicts: number;
  items: {
    path: string;
    sysResType: null | ResourceTypeCode;
    action: ImportActionCode;
    message: null | string;
  }[];
}
