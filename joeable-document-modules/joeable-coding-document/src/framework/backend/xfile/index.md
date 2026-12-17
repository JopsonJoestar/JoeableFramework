# 文件存储

先按访问方式选择文件存放位置。需要按用户或业务归属校验访问权限的文件放入私有存储。允许通过固定 URL 访问的静态资源放入公开目录。

## 引入依赖

继承 `joeable-starter-parent` 或导入 `joeable-dependencies` 后，添加以下依赖即可注入 `FileStorageService`。无需引入 Core、数据库或 Web 容器。

```xml
<dependency>
    <groupId>com.joeableframework</groupId>
    <artifactId>joeable-starter-xfile</artifactId>
</dependency>
```

## 私有存储

默认平台为 `joeable-local-plus`，文件保存在应用工作目录的 `./uploads/private/`，默认关闭 HTTP 直连。业务应用授权后，可使用 `FileInfo` 流式下载或删除文件。

```java
import org.dromara.x.file.storage.core.FileInfo;

FileInfo uploaded = fileStorageService.of(file)
        .setObjectType("order")
        .setObjectId(orderId)
        .upload();
if (uploaded != null) {
    fileStorageService.download(uploaded).outputStream(outputStream);
    // 删除附件时调用 fileStorageService.delete(uploaded)。
}
```

### 生成缩略图

X File Storage 2.3.0 在一次上传中保存原图和缩略图。先设置输出后缀，再使用 `thumbnail` 生成缩略图。对已校验尺寸的 PNG 可以这样处理。

```java
FileInfo image = fileStorageService.of(file)
        .setThumbnailSuffix(".min.png")
        .thumbnail(Math.min(width, 320), Math.min(height, 320))
        .upload();
if (image != null && image.getThFilename() != null) {
    fileStorageService.downloadTh(image).outputStream(outputStream);
}
```

尺寸取源图与目标边界的较小值，避免小图被放大。对可重复打开的表单文件，使用 `thumbnailOf(input, builder -> builder.size(w, h))` 传入独立输入流，避免在原始上传流上缓存图片供重读。读取缩略图时使用 `thContentType` 和 `thSize`。调用一次 `fileStorageService.delete(image)` 即可删除原文件和缩略图，并由记录器处理文件记录。

使用 Admin 时直接调用[通用上传器](../../../admin/basedata/sys-file.md#服务端接入)，统一应用大小、格式、存储目录及事务规则。

### 什么时候需要文件记录器

只按上传结果读写文件时，默认的 `DefaultFileRecorder` 可在没有数据源的环境中工作。跨请求按 URL 读取、下载或删除文件时，应用应提供 `FileRecorder` Bean，持久化上传、更新和删除回调中的文件信息。

| 场景 | 调用方式 |
| --- | --- |
| 已持有 `FileInfo` | 直接用 `download(uploaded)` 或 `delete(uploaded)` |
| 已登记 URL | 通过 `getFileInfoByUrl(url)` 找回文件信息，或使用 `download(url)`、`delete(url)` |

目录校验、同名文件覆盖策略和分片重传去重由业务层决定。可对照[上游记录器接口](https://github.com/dromara/x-file-storage/blob/2.3.0/x-file-storage-core/src/main/java/org/dromara/x/file/storage/core/recorder/FileRecorder.java)和 [Admin 分片记录](../../../admin/basedata/sys-file.md#普通上传与手动分片)实现。

## 配置存储平台

显式配置 `local-plus` 会替换整份默认平台列表。`storage-path` 指向实际文件所在的目录。例如，已有文件保存在工作目录的 `./uploads/private/xfile/` 时，应填写这个目录的绝对路径。下例将存储位置指定为 `/data/joeable/uploads/`。

```yaml
dromara:
  x-file-storage:
    default-platform: joeable-local-plus
    local-plus:
      - platform: joeable-local-plus
        enable-storage: true
        enable-access: false
        domain: xfile://joeable-local-plus/
        storage-path: /data/joeable/uploads/
```

读取历史文件时，根据业务记录中的原平台标识、基础路径、相对路径和存储文件名恢复 `FileInfo`。切换对象存储时加入对应 SDK，并按上游配置注册平台。多实例部署使用各实例都能访问的共享文件目录或对象存储。 [上游快速入门](https://github.com/dromara/x-file-storage/blob/2.3.0/docs/%E5%BF%AB%E9%80%9F%E5%85%A5%E9%97%A8.md)

## 自定义存储服务

应用提供 `FileStorageService` 时，默认服务和默认记录器一并退让。非 Web 应用缺少 Servlet 或 Spring Web 时，上游 SDK 可能提示对应上传适配器不可用。只使用文件、字节或流时可按需关闭未使用的适配器。

```yaml
dromara:
  x-file-storage:
    enable-http-servlet-request-file-wrapper: false
    enable-multipart-file-wrapper: false
```

## 公开文件映射

仅在 Servlet 应用具备 Spring MVC 时注册 `/uploads/**`，该路径只映射工作目录下的 `./uploads/public/`。自定义存储服务不影响这条映射。是否允许匿名访问由应用的安全规则决定。私有目录 `./uploads/private/` 不在映射范围内。

例如，请求 `/uploads/images/a.png` 对应 `./uploads/public/images/a.png`。将同名文件保存到私有存储不会使它通过这条 URL 公开。

## 验证存取结果

保存文件后，记录返回的平台标识、路径和存储文件名，用这些信息读取内容并核对大小。多实例应用还应在另一实例上验证读取。使用 Admin 时，参见[文件记录与分片状态](../../../admin/basedata/sys-file.md#文件记录)。

在仓库根目录执行 `mvn -B -pl :joeable-starter-xfile -am test` 验证默认装配、本地文件操作和公开目录映射。
