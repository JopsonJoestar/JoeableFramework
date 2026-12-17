# 应用架构与模块装配

ECWMS 由 [Website](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-website-modules/joeable-ecwms-website/pom.xml) 和前端工作区中的 `apps/ecwms` 组成。Website 引入 [Admin](../../admin/architecture/index.md)，在一个进程中提供管理接口和打包后的页面。

## 请求从哪里进入

![开发时浏览器经 Vite 代理访问 Website，部署后页面和接口同源。Admin 使用数据库、Redis 和私有文件存储。](./website.svg)

| 场景 | 页面和接口 | 参考 |
| --- | --- | --- |
| 开发页面 | Vite 提供页面，`/api` 代理请求转发到本机 Website | [前端开发](../development/index.md) |
| 测试交付包 | Maven 在打包阶段构建前端，应用从 JAR 提供静态资源和业务接口 | [打包与运行](../deployment/index.md) |
| 本机部署 | Docker Compose 编排 Website、MySQL 和 Redis | [Docker 部署](../deployment/docker.md) |

Vite 默认将 `/api` 转发到本机 Website，移除该前缀。部署后，Website 同时响应页面和业务请求。

## 应用边界

| 位置 | 职责 |
| --- | --- |
| Starter | 提供 HTTP 响应、认证主体、数据访问、日志采集和文件存储等通用能力 |
| Admin | 处理[登录与多身份](../../admin/system/sys-login.md)、权限、基础资料和日志查询 |
| Website | 选择运行配置，装配数据范围提供者、用户展示缓存和静态资源访问策略 |
| ECWMS 前端 | 获取[登录上下文](../../admin/system/sys-login.md#登录上下文)，生成菜单，处理授权变化与会话失效 |

## 调试顺序

先确认 [Website 配置](../configuration/index.md)指向预期的数据库和 Redis，再核对[首个管理员](../deployment/docker.md#首个管理员)。能登录但没有业务菜单时，检查[初始配置](../development/index.md#初始配置)。能看到菜单却打不开页面时，核对[组件路径和权限](../development/resources.md)。
