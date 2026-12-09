# 系统文件与分片业务规则

表结构见 [Admin 建表 SQL](../_database/joeable-admin-schema.sql)。

## 文件记录

- 应用接入 `FileRecorder` 后，用 `sys_file` 保存 `FileInfo`。`sys_file_id` 对应 `FileInfo.id`，按 `file_url` 查找未删除的记录。恢复文件时使用原记录的 `platform`、`base_path`、`file_path` 和 `file_name`。 [Core 文件存储](../../../joeable-starter-modules/_document/core.md#xfile-文件存储)
- 元数据、附加属性和哈希信息以 JSON 保存，ACL 字段保存通用 ACL 字符串。文件和缩略图的大小均以字节记录。
- 应用按 `object_type` 和 `object_id` 查询所属对象的附件。下载前校验文件归属和访问权限。可下载的有效记录包括普通上传及已完成的手动分片上传。
- `file_url` 和两张表的 `upload_id` 采用 `utf8mb4_bin` 比较，区分大小写。URL 在未删除记录中查重，应用按 URL 串行完成查重和写入。

## 普通上传与手动分片

| 场景 | 记录规则 |
| --- | --- |
| 普通上传 | 保存文件记录，`upload_id` 和 `upload_status` 留空 |
| 初始化手动分片 | 存储平台返回上传 ID 后，保存 `sys_file` 记录，`upload_status` 记为 `1` |
| 分片上传及重传 | 按 `upload_id` 和 `part_number` 保存分片。重传同一分片时更新该条记录的 `part_size`、`e_tag` 和 `hash_info` |
| 完成手动分片 | 合并成功后更新原 `sys_file` 记录，`upload_status` 记为 `2`，按 `upload_id` 逻辑删除分片 |
| 取消手动分片 | 取消成功后逻辑删除该次上传的分片和文件记录 |

- 上游清理分片的回调通过 `upload_id` 定位上传会话。同一 Website 内，应用按全部历史文件记录查重上传 ID，包含已完成和已逻辑删除的记录。查重和登记按上传 ID 串行完成，直至事务提交。 [X File Storage 文件记录接口](https://github.com/dromara/x-file-storage/blob/2.3.0/x-file-storage-core/src/main/java/org/dromara/x/file/storage/core/recorder/FileRecorder.java)
- 分片写入前校验所属上传记录处于 `upload_status = 1`，并校验分片编号。应用按上传会话和分片编号串行完成同一分片的查重与写入，直至事务提交。
