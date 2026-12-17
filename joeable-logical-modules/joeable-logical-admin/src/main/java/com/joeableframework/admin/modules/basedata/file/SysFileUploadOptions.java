package com.joeableframework.admin.modules.basedata.file;

import lombok.Builder;
import lombok.Singular;
import lombok.Value;

import java.util.Set;

/** 仅由服务端构造。扩展名不含点，空集合允许所有类型，缩略图边长为 0 时关闭生成。 */
@Value
@Builder
public class SysFileUploadOptions {

    public static final long MAX_BYTES = 100L * 1024 * 1024;
    public static final SysFileUploadOptions DEFAULT = builder().build();

    @Builder.Default
    String path = "files/";

    @Builder.Default
    Long maxBytes = MAX_BYTES;

    @Singular
    Set<String> allowedExtensions;

    @Builder.Default
    Integer thumbnailSize = 320;
}
