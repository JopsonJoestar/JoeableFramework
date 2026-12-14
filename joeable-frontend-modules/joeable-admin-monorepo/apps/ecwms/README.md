# ECWMS 权限管理

本机可通过 [Docker 一键启动](../../../../joeable-website-modules/joeable-ecwms-website/_docker/README.md#构建与启动)访问 [ECWMS](http://localhost:18081/)。脚本在空库中预置本地管理员。正式环境按 [Website 运行说明](../../../../joeable-website-modules/joeable-ecwms-website/_document/run.md)部署包含前端的 JAR，并准备[首个管理员](../../../../joeable-website-modules/joeable-ecwms-website/_docker/README.md#首个管理员)。

仅在开发前端时按[前端工作区说明](../../README.md)启动 Vite。开发使用 `/api` 代理，生产由 Website 在同一端口提供页面和接口。

## 初始配置

1. 使用 `ADMINISTRATOR` 身份登录，进入「超管运维 → 资源管理」。该入口是静态路由，空资源表也可以使用。
2. 选择「网页后台 → 导入 JSON → 内置配置 → 权限管理」，点击「导入」查看结果。关闭成功结果后刷新资源树和菜单。无需运行菜单初始化 SQL。
3. 在「权限管理」中维护组织、角色和用户。通过角色的「资源授权」分别勾选页面和操作，通过用户的「权限身份」配置组织、角色和数据范围。普通角色只看到获授的页面。
4. 操作权限在下一次请求生效。其他已登录用户可整页刷新菜单，收到权限不足响应时应用也会重新加载授权。

菜单和按钮独立授权。需要在页面修改资料时，同时勾选「查看」和「修改」。维护用户身份需先勾选「权限身份」，再勾选所需的身份操作。分配角色资源需同时勾选「查看授权」和「保存授权」。

组织、角色和用户页面通过 [`useSysRights()`](src/hooks/use-sys-rights.ts) 读取当前登录身份、判断管理员角色和检查操作权限。后端负责接口鉴权。

## 前端业务目录

[权限页面](src/views/rights/)与[权限接口](src/api/rights/)按业务对象分目录。对象目录下的组件和工具按职责命名，例如 `components/editor.vue`、`components/import-modal.vue` 和 `utils/tree-util.ts`。组织、资源、角色、用户的菜单入口保留为各自的 `index.vue`。用户管理打开[权限身份抽屉](src/views/rights/sys-rights/components/drawer.vue)，角色管理打开[角色授权抽屉](src/views/rights/sys-role-auth/components/drawer.vue)。这两个抽屉没有独立的菜单入口。

权限管理和基础资料的接口方法使用动词和业务对象命名，例如 `getSysUserPage`、`saveSysRoleAuth` 和 `listSysDictItems`。资源树筛选和授权分组分别由[资源树工具](src/views/rights/sys-res/utils/tree-util.ts)和[角色授权工具](src/views/rights/sys-role-auth/utils/tree-util.ts)处理。组织和角色共用 [`buildTreeNodes()`](src/utils/tree-util.ts) 构建树节点。

## 数据字典

先准备 [Admin 字典表](../../../../joeable-logical-modules/joeable-logical-admin/_document/sys-dict.md#初始化)。管理员可在「超管运维 → 字典管理」同步枚举、维护显示配置和手工字典。尚未同步时，组织类型、资源类型、数据范围和导入处理方式使用后端枚举的默认显示值。中英文界面共用维护后的名称。

应用在 [bootstrap.ts](src/bootstrap.ts) 调用 [`createSysDictSource(getSysDictOptions)`](src/services/sys-dict-source.ts) 创建字典数据源，并通过 `joeDictKey` 注入。同一轮渲染按需合并请求，在当前登录会话内复用结果。字典维护后刷新对应选项，切换身份和登出时清空缓存。其他会话可刷新页面获取新值。

```vue
<script setup lang="ts">
import { ref } from 'vue';
import { JoeDictSelect, JoeDictTag, useJoeDict } from '@joeable/ui';
import { SysDictCode } from '#/api/basedata/sys-dict/model';

const type = ref<string>();
const orgTypes = useJoeDict(SysDictCode.SYS_ORG_TYPE);
</script>

<template>
  <JoeDictSelect
    v-model="type"
    :dict-code="SysDictCode.SYS_ORG_TYPE"
    allow-clear
  />
  <JoeDictTag :dict-code="SysDictCode.SYS_ORG_TYPE" :code="type" />
  <span>{{ orgTypes.getLabel(type) }}</span>
</template>
```

- [公共组件](../../packages/effects/joeable/) 基于 `@vben-core/shadcn-ui`。其他应用可通过 `joeDictKey` 提供自己的 `JoeDictSource`。手工字典可直接传入编码，如 `dict-code="TRANSPORT_TYPE"`。
- `JoeDictTag` 可传 `text` 仅显示文本，缺失编码回显原值，空值默认显示「—」。`useJoeDict` 同时提供 `items`、`options`、`loading`、`getItem`、`getColor` 和 `refresh()`。
- `JoeDictSelect` 使用 `modelValue`，单选清空返回 `undefined`，多选传入 `multiple` 并绑定字符串数组，清空返回 `[]`。停用项仅供回显。使用 `allowedCodes` 和 `disabledCodes` 限制业务选项。
- Vben Form 使用 `component: 'JoeDictSelect'` 并在 `componentProps` 指定 `dictCode`。单选必填可用 `selectRequired`，多选必填使用能识别空数组的 `required`。保留编码常量用于业务判断，不按显示文本判断权限。

## 接口响应

前后端须同步升级。旧版 `4001` 表示依赖超时，新版表示登录失效，依赖超时改用 `5004`。[请求客户端](src/api/request.ts) 按 [Core 标准响应](../../../../joeable-starter-modules/_document/core.md#标准响应) 处理 HTTP `200` 的结果。只有 `code = 0` 才返回 `data`。非零码会拒绝请求，默认显示 `message`。

- `4000`、`4101` 使用 `data.errors` 展示字段错误，未绑定的错误合并提示。
- 携带当前令牌的业务请求遇到 `4001` 清理会话，遇到 `4003` 合并并发的授权刷新，不重放原请求。登录和身份确认失败由登录页处理。
- 资源导入遇到 `4124` 且有有效冲突明细时，在弹窗显示结果，关闭后不刷新菜单。`4009`、`4102`、`4103`、`4104` 等其他失败只显示服务端提示，不自动重放请求。
- `5003` 提示服务暂不可用并保留会话。网络、超时及网关错误按实际请求失败处理。

## 扩展资源

资源管理和角色授权通过 [`useSysResTrees()`](src/hooks/use-sys-res-trees.ts) 分别从[资源树选项接口](../../../../joeable-logical-modules/joeable-logical-admin/_document/sys-role-auth.md#授权抽屉)加载选项。资源管理优先选中网址中 `treeCode` 指定的有效资源树。两个页面默认选择网页后台，若没有网页后台则选择首项。未配置翻译的选项显示服务端名称。

JSON 的 `treeCode` 必须与选项编码一致。网页后台使用 `SYS_RES_WEB_TREE`，手持终端使用 `SYS_RES_PDA_TREE`。

在 [src/resources/](src/resources/) 下按业务模块维护 JSON，参照 [rights.json](src/resources/rights.json)。内置配置由构建工具自动发现。管理员也可直接选择与当前资源树匹配的本地 JSON。网页菜单组件路径相对 `src/views`，以 `/` 开头并省略 `.vue`，抽屉和弹窗放在所属业务对象的 `components/` 目录。

导入只补充缺失资源。遇到冲突时整批取消，请按结果中的资源路径和原因修正配置。连接中断时先刷新资源树核对结果。更新已有资源请使用资源管理的修改功能。详见[导入规则](../../../../joeable-logical-modules/joeable-logical-admin/_document/sys-res.md#json-导入)及[逐级授权](../../../../joeable-logical-modules/joeable-logical-admin/_document/sys-role-auth.md)。
