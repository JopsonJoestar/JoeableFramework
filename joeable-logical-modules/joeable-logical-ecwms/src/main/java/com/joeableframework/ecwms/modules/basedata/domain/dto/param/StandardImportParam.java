package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "提交内置资料导入")
public class StandardImportParam {

    @NotEmpty
    @Size(max = 1000)
    @Schema(description = "本次选中的海关代码")
    private List<@NotNull @Pattern(regexp = "[0-9]{3}") String> codes;

    @NotNull
    @Pattern(regexp = "[0-9a-f]{64}")
    @Schema(description = "预览返回的比对版本")
    private String previewVersion;

    @NotNull
    @Schema(description = "允许覆盖有差异的标准字段")
    private Boolean overwrite;
}
