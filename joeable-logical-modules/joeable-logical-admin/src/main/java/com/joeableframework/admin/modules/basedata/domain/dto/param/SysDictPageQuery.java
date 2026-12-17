package com.joeableframework.admin.modules.basedata.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "字典分页查询")
public class SysDictPageQuery extends PageQuery {

    @Size(max = 100)
    @Schema(description = "字典编码或名称")
    private String keyword;

    @Size(max = 100)
    @Schema(description = "字典编码")
    private String sysDictCode;

    @Size(max = 100)
    @Schema(description = "字典名称")
    private String sysDictName;

    @Schema(description = "是否内置")
    private Boolean fixed;

    @Schema(description = "是否启用")
    private Boolean enabled;
}
