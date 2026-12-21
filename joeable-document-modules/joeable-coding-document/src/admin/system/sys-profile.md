# 个人中心

个人中心管理登录者本人的资料、密码和头像。客户端不传目标用户 ID，同一账号在不同身份下共用修改结果。

## 本人接口

服务端从 `SecurityUtil.requireLoginUser()` 取得用户，要求有效的 Bearer 会话，无需用户管理或文件管理权限。页面显示的组织和角色来自[登录上下文](./sys-login.md#登录上下文)。

| 请求 | 参数及成功结果 |
| --- | --- |
| `GET /system/profile/detail` | 返回 `sysUserCode`、`sysUserName`、`sysUserMobile`、`sysUserEmail`、`avatarFileId` |
| `POST /system/profile/update` | 提交用户名称、手机号、邮箱三个字段 |
| `POST /system/profile/change-pwd` | 提交 `oldPassword` 和 `newPassword` |
| `POST /system/profile/upload-avatar` | 以 `multipart/form-data` 提交 `file`，返回新头像文件 ID |
| `GET /system/profile/avatar` | 返回本人的私有图片流。没有可读取的头像时返回 `4004` |
| `POST /system/profile/reset-avatar` | 无参数，将 `avatar_file_id` 清空。重复调用仍成功 |

除成功的图片流外，沿用 HTTP 200 和 `R<T>`。未登录或会话失效返回 `4001`。写操作通过 `@SysLog` 记录操作结果，日志不含密码、认证凭证或图片内容。

## 编辑资料

`ProfileFacade` 读取当前用户，由 [ProfileConvert](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/system/convert/ProfileConvert.java) 直接将 `SysUser` 映射为 `ProfileDetail`。个人资料的五个返回字段由个人中心维护。

`sysUserName` 必填且最多 100 个字符。`sysUserMobile` 最多 30 个字符，`sysUserEmail` 最多 254 个字符并校验邮箱格式。两个联系方式传 `null` 可清空。更新只写入上述三项，用户代码、所属组织、角色和启用状态无法通过资料接口修改。版本冲突返回 `4103`，应重新读取后再编辑。

## 修改密码

页面核对两次新密码，服务端用登录认证管理器校验原密码。新密码须满足[账号写入规则](../rights/sys-user.md#写入规则)。原密码错误与登录失败共用[失败计数和锁定时间](./sys-login.md#登录失败与锁定)。

| 结果 | 对会话和账号的影响 |
| --- | --- |
| 原密码错误 | 在改密事务中调用 `recordPasswordFailure` 并提交计数，保留会话。返回 `4000`，`data.errors` 的字段为 `oldPassword` |
| 计数写入发生冲突 | 返回 `4103`，刷新后再操作 |
| 账号锁定 | 拒绝修改，返回 `4023` |
| 写入新密码 | 如有失败计数，调用 `clearPasswordFailures` 清零。清零冲突会回滚密码修改 |

提交前由 [AccountCredentialRevoker](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/rights/credential/AccountCredentialRevoker.java)撤销整个账号的会话及待确认票据，所有设备都需重新登录。Redis 不可用时返回 `5003` 并回滚数据库修改。

## 客户端头像处理

更换头像时选择不超过 5 MB 的 JPG、JPEG、PNG 或 WebP，通过 `@vben/common-ui` 的 `VCropper` 正方形裁剪。预览和上传共用同一份 256 × 256 PNG，确认时 [头像 API](https://github.com/JopsonJoestar/JoeableFramework/tree/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/core/src/api/system/profile) 用 `requestClient.upload` 提交裁剪结果，取消不会上传原图。

[登录状态](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/core/src/store/auth.ts)按登录上下文的 `avatarFileId` 复用当前图片。用 `requestClient.download` 携带 Bearer 令牌获取本人头像，顶栏、锁屏和个人中心共用内存中的 Object URL。更换、恢复默认或退出时释放旧地址。读取失败可在个人中心重试。不要把令牌拼进图片 URL，也不要持久化临时地址。

## 头像与文件

服务器接收裁剪完成的 PNG。上传过程在 `SERIALIZABLE` 事务中完成。先由 [AvatarImageProcessor](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/system/avatar/AvatarImageProcessor.java)检查文件大小、声明类型和 PNG 头中的尺寸，再解码、重新编码以去掉元数据和附加内容。通过校验后才读取当前用户。

| 失败位置 | 业务码 |
| --- | --- |
| 文件为空或超过 1 MiB | `4120`、`4013` |
| 无法识别图片或媒体类型不正确 | `4121` |
| 尺寸不等于 256 × 256 像素 | `4000` |
| 没有可用的 PNG 编码器 | `5106` |
| 存储失败、数据库锁竞争或关联版本冲突 | `5105`、`4109`、`4103` |

### 存储与事务回滚

1. 将标准化的 PNG 交给 [Admin 通用上传器](../basedata/sys-file.md#服务端接入)。XFile 在 `avatars/` 保存 256 × 256 头像和 72 × 72 PNG 缩略图。
2. [SysFileRecorder](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/basedata/facade/impl/SysFileRecorder.java)登记文件，Facade 在同一事务内更新用户的头像 ID。
3. 头像引用写入冲突会使同一事务中的登记回滚，通用上传器按[上传事务规则](../basedata/sys-file.md#服务端接入)清理刚写入的头像及缩略图。

### 读取和解除关联

个人中心与用户列表共用当前头像归属、目录和图片格式校验。个人中心按当前用户身份读取原头像，响应禁止缓存并设置 `X-Content-Type-Options: nosniff`。用户列表通过[按账号读取当前头像](../rights/sys-user.md#读取当前头像)展示其他人的头像。

更换或恢复默认头像只解除原引用，保留旧文件。通过[文件管理删除](../basedata/sys-file.md#删除与一致性)正在使用的头像会清空关联。本人在文件管理中删除自己的当前头像时，客户端立即释放本地图片并更新顶栏与个人中心。其他会话重新加载登录上下文后显示默认头像。
