# 数据模型与关联关系

一个账号可以承担多个岗位。Admin 用权限身份连接用户、组织和角色，用户每次登录选择其中一个身份。为同一个人增加岗位，只需增加一条身份关联。

## 账号、身份和资源

![一个账号可关联多个身份，每个身份选择一个组织和一个角色，可指定额外组织。角色通过授权关联多项资源。](./identity-model.svg)

图中连线表示业务关联。`sys_org` 在图中出现两次，分别表示身份所属组织和额外授权的组织。

| 对象 | 关联规则 |
| --- | --- |
| [账号](../rights/sys-user.md) | `sys_user` 保存登录凭证的散列、个人资料、状态和最近登录信息。没有身份的账号仍可被管理员查到 |
| [组织](../rights/sys-org.md)与[角色](../rights/sys-role.md) | 各自维护一棵层级树。组织表示工作归属，角色表示岗位及其可授出的功能 |
| [身份](../rights/sys-rights.md) | `sys_rights` 将三个主键关联到同一条记录，并保存基础数据范围。`sys_rights_extra` 按身份补充组织 |
| [资源](../rights/sys-res.md)与[授权](../rights/sys-role-auth.md) | `sys_res` 按应用组织目录、菜单和按钮。`sys_role_auth` 连接角色和资源，多名用户可通过角色共享授权 |

## 基础资料与审计

| 数据表 | 用途 |
| --- | --- |
| `sys_dict`、`sys_dict_item` | 一份字典包含多条明细。字典编码定位选项集合，明细编码在所属字典内唯一 |
| `sys_file`、`sys_file_part` | 文件记录保存存储位置和元数据，分片记录跟踪分片上传。用户以头像文件 ID 引用文件 |
| `sys_log` | 记录业务操作、耗时、结果和请求上下文 |
| `sys_login_log` | 记录认证和退出事件。验密失败时可能没有可确认的用户或身份 |

## 用户和文件查询

| 查询 | 索引列 | 用途 |
| --- | --- | --- |
| 用户列表 | `deleted, create_time, sys_user_id` | 按创建时间和主键倒序读取，创建时间相同时顺序稳定 |
| 头像引用 | `avatar_file_id, deleted` | 删除头像前查找仍在使用该文件的有效账号 |
| 全部文件 | `deleted, create_time, sys_file_id` | 超级管理员按时间倒序翻页 |
| 本人文件 | `create_id, deleted, create_time, sys_file_id` | 普通用户按上传人限定范围后翻页 |

文件查询还会过滤未完成的上传。创建人和删除状态上的等值条件决定可用的排序前缀。按名称模糊搜索、深分页和统计总数仍需单独查看执行计划。建表脚本只在新库初始化时生效。

## 唯一性和删除

[建表脚本](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/_database/joeable-admin-schema.sql)定义 13 张表。以下 10 个联合唯一索引均包含 `deleted`。未删除记录取 `0`，停用后仍占用编码。逻辑删除写入 SQL `NULL`，允许保留多条同名历史记录。

| 约束对象 | 除 `deleted` 外参与唯一性判断的列 |
| --- | --- |
| 账号、组织、角色 | 各表的 `sys_user_code`、`sys_org_code`、`sys_role_code` |
| 身份、额外组织 | 用户＋组织＋角色，身份＋组织 |
| 资源 | 应用＋路由名称，另有独立的权限码约束 |
| 角色授权 | 角色＋资源 |
| 字典、明细 | 字典编码，字典 ID＋明细编码 |

依赖关联主键判断归属。同名重建会产生新主键，不能沿用被删除账号的身份。涉及关联记录时，按各功能的事务规则清理。例如删除账号会同时删除其身份和额外组织，删除头像文件的处理方式见[头像与文件](../system/sys-profile.md#头像与文件)。
