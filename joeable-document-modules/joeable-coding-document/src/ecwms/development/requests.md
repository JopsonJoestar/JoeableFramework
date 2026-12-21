# 接口请求与异常处理

API 模块使用 `@joeable/core/api/request` 导出的 `requestClient`。路径从业务模块开始，开发环境自动添加 `/api`，生产页面通过同源地址访问 Website。

ECWMS 从 `src/services/warehouse-revision.ts` 注册仓储请求拦截器。仓储写入成功后更新统计版本，失败或原会话已失效时保持不变。公共请求层不判断仓储模块路径。

## 调用接口

以[用户 API](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/api/rights/sys-user/index.ts)为例，查询分页时读取分页对象，停用账号时读取保存后的状态。

```ts
import { getSysUserPage, setSysUserEnabled } from '../../../api/rights/sys-user';

const { items, total } = await getSysUserPage({ page: 1, pageSize: 20 });

async function disableUser(sysUserId: string) {
  const enabled = await setSysUserEnabled(sysUserId, false);
  return enabled;
}
```

[请求客户端](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/core/src/api/request.ts) 按 [Core 标准响应](../../framework/backend/core/index.md#标准响应) 处理 HTTP `200` 的结果。只有 `code = 0` 才返回 `data`。非零码会拒绝请求，默认显示 `message`。

因此，`setSysUserEnabled` 正常返回 `false` 表示停用成功。列表为空时仍应读取 `total`。删除等无返回数据的操作以请求是否成功完成为准。

## 请求头和会话

请求拦截器从语言环境或偏好设置读取 `Accept-Language`。除登录接口外，已登录请求还携带 `Authorization: Bearer <accessToken>`。

请求发出后如已切换会话，拦截器丢弃与当前令牌不一致的结果，避免上一个身份的响应写回页面。登录、身份选择和登出由各自流程处理，读取登录上下文失败时避免递归刷新。

## 按失败类型处理

| 情形 | 客户端处理 |
| --- | --- |
| `4000`、`4101` | 将 `data.errors` 交给 `onValidationError`。按字段绑定消息，其余错误去重后合并提示 |
| `4001` | 携带当前令牌的业务请求失去认证，清理登录状态。登录或身份选择失败由登录页提示 |
| `4003` | 合并并发的授权刷新，失去页面权限时返回工作台，不重放原请求 |
| `4124` | 资源导入由 `onImportValidationError` 展示冲突路径，失败后不刷新菜单 |
| `5104` | 字典同步由 `onDictSyncConflict` 处理配置冲突 |
| `5003` 或 HTTP `503` | 提示服务暂不可用并保留会话 |
| `5004` | 依赖服务调用超时，按接口返回的消息提示 |
| 其他失败 | 展示服务端消息或网络错误。重复、版本冲突和关联限制等写入失败不自动重试 |

## 下载文件

预览和下载使用文件流响应。请求指定 `blob` 时，业务失败仍可能收到 HTTP `200` 的 JSON。客户端根据内容类型解析 JSON，再进入统一的错误和会话处理。只有成功取得文件流后才创建临时访问地址。参见[文件接口](../../admin/basedata/sys-file.md#文件接口)。
