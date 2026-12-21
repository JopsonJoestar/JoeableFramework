export interface ProfileUpdateParam {
  sysUserEmail: null | string;
  sysUserMobile: null | string;
  sysUserName: string;
}

export interface ProfileDetail extends ProfileUpdateParam {
  avatarFileId: null | string;
  sysUserCode: string;
}

export interface ProfileChangePwdParam {
  newPassword: string;
  oldPassword: string;
}
