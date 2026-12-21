package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

import java.util.List;

@Value
@Schema(description = "内置资料导入预览")
public class StandardImportPreview {

    @Schema(description = "内置数据版本")
    String version;

    @Schema(description = "参数核对日期")
    String verifiedOn;

    @Schema(description = "资料内容和现行记录的比对版本")
    String previewVersion;

    @Schema(description = "按海关代码排列的比对结果")
    List<StandardImportRow> items;
}
