# 文件管理与分片存储

登录后即可上传文件。业务表保存返回的 `sysFileId`，文件管理提供查询、预览、下载和删除。应用通过 [XFile](../../framework/backend/xfile/index.md)写入存储，通过文件记录器登记位置。文件 ID 是业务读取入口，物理文件的位置由登记信息决定。

## 上传文件

发送 `multipart/form-data` 请求，每次提交一个名为 `file` 的文件。成功响应的 `data` 包含以下字段。

| 字段 | 含义 |
| --- | --- |
| `sysFileId` | 写入业务表的文件主键 |
| `originalFileName`、`fileExt` | 原始文件名和扩展名，允许没有扩展名 |
| `fileSize`、`contentType` | 字节数和媒体类型 |
| `hasThumbnail` | 是否已生成缩略图 |

[ECWMS 上传函数](../../ecwms/development/index.md#上传文件)对接该接口。单个文件最大 100 MiB，不限定扩展名。文件名只包含名称，最多 500 个字符，扩展名最长 30 个字符。客户端不能指定存储路径、平台、创建人或业务对象。文件存放在私有目录 `files/` 下。

### 服务端接入

在需要直接处理文件的业务中注入 [SysFileUploader](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/basedata/file/SysFileUploader.java)。使用 `upload(file)` 接受通用规则，或用服务端选项收紧限制。下面的示例只接受不超过 2 MiB 的 PNG。

```java
var options = SysFileUploadOptions.builder()
        .path("images/")
        .maxBytes(2L * 1024 * 1024)
        .allowedExtension("png")
        .thumbnailSize(160)
        .build();
SysFileUploadResult result = sysFileUploader.upload(file, options);
```

扩展名比较忽略大小写。业务需要特定内容时，在入口校验实际格式，例如[头像](../system/sys-profile.md#头像与文件)。通用上传事务使用 `SERIALIZABLE`。若在已有事务中调用，外层也须使用此隔离级别，否则写文件前返回 `4105`。文件登记失败或外层事务回滚时，[回滚切面](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/basedata/file/SysFileUploadAspect.java)调用存储平台清理本次新文件及缩略图。提交结果未知时保留文件，按日志核查。

### 保存业务关联

前端先上传、后提交表单时，在保存业务的事务中调用 `sysFileFacade.validateReference(fileId, options)`。多个文件用 `validateReferences(fileIds, options)` 一次查询并锁定，使用通用规则时传 `SysFileUploadOptions.DEFAULT`。校验通过后写入业务表。已有关联的访问和解除由所属业务判断。取消表单或保存业务失败不会删除已提交的上传。

| 情况 | 业务码 |
| --- | --- |
| 文件为空、超过大小、扩展名不符合业务限制 | `4120`、`4013`、`4121` |
| 新关联文件缺失、已删除或非本人上传 | `4114` |
| 分片尚未完成 | `4123` |
| 写入冲突、数据库写入失败、存储失败 | `4109`、`5101`、`5105` |

## 文件接口

按[资源导入说明](../rights/sys-res.md#json-导入)导入网页后台的「基础资料」，再按角色授权。菜单、预览、下载和删除独立授权。

| 接口 | 权限码 | 行为 |
| --- | --- | --- |
| `POST /basedata/sys-file/upload` | 已登录 | 上传单个文件，返回文件 ID 和展示信息。 |
| `GET /basedata/sys-file/thumbnail` | `Admin:BaseData:SysFile:Preview` | 返回缩略图流，无缩略图返回 `4004`。 |
| `GET /basedata/sys-file/page` | `Admin:BaseData:SysFile:Page` | `page` 从 1 开始，`pageSize` 指定每页条数。按上传时间、文件 ID 倒序返回列表和总数。 |
| `GET /basedata/sys-file/preview` | `Admin:BaseData:SysFile:Preview` | 支持 JPG、JPEG、PNG、GIF、WebP、BMP、PDF、TXT 和 CSV。文本与 CSV 按纯文本返回，其他类型返回 `4121`。 |
| `GET /basedata/sys-file/download` | `Admin:BaseData:SysFile:Download` | 以原始文件名下载有效文件，无上传类型和大小限制。 |
| `POST /basedata/sys-file/delete-by-id` | `Admin:BaseData:SysFile:DeleteById` | 确认后删除原文件及缩略图，保留逻辑删除记录及业务日志。 |

分页可按 `originalFileName` 模糊查询，按 `fileExt`（不含点）、`objectType`、`objectId` 精确筛选。`startDate` 和 `endDate` 使用 `yyyy-MM-dd`，包含起止日期。列表只返回文件 ID 和展示字段。

内容和删除接口使用请求参数 `sysFileId`。当前角色为 `001` 时可管理全部有效文件，普通用户每次请求均按 `create_id` 匹配本人。创建人为空的文件仅超级管理员可见。未授权操作返回 `4003`，不存在、未完成或不属于当前用户的记录统一返回 `4004`。预览和下载成功返回文件流，传输前失败沿用统一 JSON 响应。传输中断后已提交的响应无法改写为 JSON。

查询时 `originalFileName`、`fileExt`、`objectType`、`objectId` 的最大长度依次为 500、30、50、64 个字符。

## 缩略图

服务端根据文件头识别 JPG、JPEG、PNG、GIF、BMP，无扩展名的图片也可生成缩略图。由 [XFile](../../framework/backend/xfile/index.md#生成缩略图)等比生成最长边 320 像素的缩略图，较小的图片保留尺寸。JPEG 输出 JPG，其余输出 PNG，动图使用静态缩略图。服务端可将边长设置为 0 关闭生成。超过 1600 万像素、格式不支持或无法解码时保留原文件，原始下载内容不受缩略图影响。

列表仅在有预览权限、`hasThumbnail` 为真且图片进入可视区域后请求缩略图。缩略图与用户头像共享 4 个并发名额。没有缩略图或读取失败时显示类型图标。原文件预览与缩略图分别取流，响应使用各自的媒体类型和字节数。

## 浏览器中的文件处理

[文件接口](https://github.com/JopsonJoestar/JoeableFramework/tree/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/api/basedata/sys-file)使用当前会话按文件 ID 获取内容。图片可缩放，PDF 使用浏览器内置阅读器，TXT 和 CSV 按 UTF-8 纯文本显示。Office、ZIP 等文件仅提供下载。预览关闭时释放临时地址。确认删除会移除原文件及其缩略图。确认框提示正在使用的头像将恢复默认。删除成功后按[头像引用规则](#删除与一致性)更新显示。

动态路由组件为 `/basedata/sys-file/index`，内部的 `components/` 不参与菜单选择。

## 分页展示上传人

分页仅查询 `sys_file` 的列表字段和创建人 ID，与预览、下载、删除共用文件状态及创建人范围条件。Facade 收集本页的 `createId`，调用 `listDisplayByIds` 去重并批量读取展示信息。无有效 ID 时跳过查询。下列映射复用 [rights 的名称转换](../rights/sys-rights.md#名称展示和查询)，将上传人姓名填入 `uploaderName`，响应不暴露 `createId`。

```java
@Mapper(uses = AdminQualifier.class)
public interface SysFileConvert {

    @Mapping(target = "hasThumbnail", expression = "java(record.getThFileName() != null)")
    @Mapping(target = "uploaderName", source = "createId", qualifiedBy = SysUserName.class)
    SysFileRow toRow(SysFile record, @Context AdminNameContext context);

    List<SysFileRow> toRows(List<SysFile> records, @Context AdminNameContext context);
}
```

其他 Convert 可用同样的 `@SysUserName` 处理创建人和修改人，先将两类 ID 合并后批量查询，再通过 `AdminNameContext.forUsers` 传入同一次转换。UUID 匹配忽略大小写，原始 ID 保持不变。停用用户仍显示姓名，空 ID、已删除或不存在的用户返回空名称。

## 文件记录

Admin 显式依赖 `joeable-starter-xfile`，在默认文件存储装配前通过 [SysFileRecorder](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/basedata/facade/impl/SysFileRecorder.java) 实现 XFile 的 `FileRecorder` 接口，保存文件和分片记录。使用 Website 配置的私有存储，不扫描磁盘补录文件。上传和分片操作由调用存储服务的业务模块发起。

[个人中心](../system/sys-profile.md#头像与文件)通过专用接口上传和读取本人头像。头像归属由 `sys_user.avatar_file_id` 维护，无需填写 `object_type` 或 `object_id`。更换或恢复默认头像后保留原文件，清理时仍须通过文件管理的权限和归属检查。

- 应用接入 `FileRecorder` 后，用 `sys_file` 保存 `FileInfo`。`sys_file_id` 对应 `FileInfo.id`，按 `file_url` 查找未删除的记录。恢复文件时使用原记录的 `platform`、`base_path`、`file_path` 和 `file_name`。 [XFile 文件存储](../../framework/backend/xfile/index.md)
- 元数据、附加属性和哈希信息以 JSON 保存，ACL 字段保存通用 ACL 字符串。文件和缩略图的大小均以字节记录。
- 通用上传保留空的 `object_type` 和 `object_id`。已登记这两个字段的文件可按业务对象筛选。下载前校验文件归属和访问权限。可下载的有效记录包括普通上传及已完成的手动分片上传。
- `sys_file` 和 `sys_file_part` 仅保留普通业务索引。`SysFileRecorder.save()` 在 `SERIALIZABLE` 事务中锁定检查有效 URL，仅查询主键。存在上传 ID 时才检查历史上传 ID。分片登记仍锁定上传记录和目标分片，校验状态后新增或更新。逻辑删除统一写入 `NULL`。
- `file_url` 和两张表的 `upload_id` 采用 `utf8mb4_bin` 比较，区分大小写。URL 在未删除记录中查重，应用按 URL 串行完成查重和写入。

## 普通上传与手动分片

| 场景 | 记录规则 |
| --- | --- |
| 普通上传 | 保存文件记录，`upload_id` 和 `upload_status` 留空 |
| 初始化手动分片 | 存储平台返回上传 ID 后，保存 `sys_file` 记录，`upload_status` 记为 `1` |
| 分片上传及重传 | 按 `upload_id` 和 `part_number` 保存分片。重传同一分片时更新该条记录的 `part_size`、`e_tag` 和 `hash_info` |
| 完成手动分片 | 合并成功后更新原 `sys_file` 记录，`upload_status` 记为 `2`，按 `upload_id` 逻辑删除分片 |
| 取消手动分片 | 取消成功后逻辑删除该次上传的分片和文件记录 |

### 为什么上传 ID 不能复用

[上游记录器](https://github.com/dromara/x-file-storage/blob/2.3.0/x-file-storage-core/src/main/java/org/dromara/x/file/storage/core/recorder/FileRecorder.java)清理分片时使用 `upload_id` 定位上传会话。为避免清理到另一份上传，同一 Website 在全部历史文件记录中检查上传 ID，包括已经完成和逻辑删除的记录。查重与登记串行执行至事务提交。

写入分片时先检查 `upload_status = 1`、存储平台与分片编号。上传状态或平台不匹配时返回 `4105`。同一会话的同一分片串行查重和写入。合并和取消由 XFile 处理，记录器负责文件记录和分片记录的更新。

### 重传后合并

LocalPlus 2.3.0 的平台清单可能保留同一编号的多条上传记录。业务接入手动分片时，先核对会话和分片完整性，按编号保留最后一次成功上传的分片，升序排列，再显式传入合并清单。

```java
FileInfo completed = storage.completeMultipartUpload(session)
        .setPartInfoList(latestParts)
        .complete();
```

例如第 1 片由 A 重传为 B，第 2 片为 C，合并清单只包含 B 和 C。通用 HTTP 上传入口只接收完整文件。

## 删除与一致性

删除前，事务锁定文件记录并重新检查调用人的访问范围。`object_type` 与 `object_id` 用于归属描述和筛选。头像目录下的文件另按账号的实际引用处理。

1. 按头像文件 ID 查出有效账号主键。更新时同时匹配主键、未删除状态和原头像文件 ID，清空仍有效的引用，写入修改人、修改时间并递增版本。多个账号仍引用该文件时一并处理。已更换头像的账号不会被覆盖。
2. 调用一次 `storage.delete(info)`。X File Storage 删除存储内容后调用 `SysFileRecorder.delete()`，由记录器处理文件记录。业务层不再单独删除 `sys_file`。
3. 头像关联和文件记录随同一数据库事务提交。前端仅在收到删除成功响应后同步本人头像。

| 阶段 | 行为 |
| --- | --- |
| 删除成功 | 文件和缩略图移除，文件记录逻辑删除。删除历史头像不影响新头像 |
| 存储删除失败 | 数据库事务回滚，接口返回 `5105` |
| 物理删除后记录写入或提交失败 | 数据库回滚无法恢复物理文件。按日志中的文件 ID 核对两端状态 |

删除结果通过 `@SysLog` 异步写入[操作日志](../logging/sys-log.md)。事务结束后，应用日志另记文件 ID、操作人和提交结果。

## 本地验收

使用目标 Website 已配置的数据库和文件存储。以 [ECWMS](../../ecwms/deployment/docker.md#部署后验收) 为例，复用本地 Docker 中的应用和上传卷。

先验证登录用户可上传普通图片、无扩展名文件和 100 MiB 文件，超出 1 字节返回 `4013`。对比原文件与下载内容，核对缩略图尺寸、媒体类型、权限和存储位置。

1. 用测试账号从[个人中心](../system/sys-profile.md#头像与文件)上传头像。记录文件 ID，在 `sys_file` 中核对创建人、存储平台和位置，检查存储内容和用户的头像引用。
2. 使用具备相应操作权限的上传人、其他普通用户和超级管理员分别查询同一文件，核对列表、预览和下载范围。将下载结果与存储中的原文件对照。
3. 更换头像后删除旧文件，确认新头像仍可读取。再从文件管理删除正在使用的头像，核对账号关联、版本、文件逻辑删除标记、存储内容及操作日志。
4. 并发更换和删除同一头像。重新读取账号和图片，验证成功保存的新头像未被清空。若更新报告版本冲突，刷新后再提交。

验收后保留其他文件、业务记录和日志。手动分片需通过实际接入该能力的业务入口验证。没有可用入口时，单独说明未覆盖的分片场景。
