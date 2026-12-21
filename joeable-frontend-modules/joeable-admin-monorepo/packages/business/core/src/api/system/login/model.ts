export const ResourceType = {
  FOLDER: 'FOLDER',
  MENU: 'MENU',
  BUTTON: 'BUTTON',
} as const;
export type ResourceTypeCode = (typeof ResourceType)[keyof typeof ResourceType];

export interface SysRightsDetail {
  sysOrgCode: string;
  sysOrgId: string;
  sysOrgName: string;
  sysRightsId: string;
  sysRoleCode: string;
  sysRoleId: string;
  sysRoleName: string;
  sysUserCode: string;
  sysUserId: string;
  sysUserName: string;
}

export interface SysResMenu {
  children: SysResMenu[];
  component: null | string;
  routeMeta: null | {
    hideInMenu?: boolean;
    icon?: string;
    keepAlive?: boolean;
  };
  routeName: null | string;
  routePath: null | string;
  sysResId: string;
  sysResName: string;
  sysResType: Exclude<ResourceTypeCode, typeof ResourceType.BUTTON>;
}

export interface LoginContextResult {
  avatarFileId: null | string;
  currentRights: SysRightsDetail;
  menus: SysResMenu[];
  permissions: string[];
}

export type LoginParam =
  | { loginTicket: string; sysRightsId: string }
  | { sysUserCode: string; sysUserPwd: string };

export type LoginResult =
  | { accessToken: string; expiresIn: number; status: 'AUTHENTICATED' }
  | {
      loginTicket: string;
      rightsOptions: SysRightsDetail[];
      status: 'SELECT_RIGHTS';
    };
