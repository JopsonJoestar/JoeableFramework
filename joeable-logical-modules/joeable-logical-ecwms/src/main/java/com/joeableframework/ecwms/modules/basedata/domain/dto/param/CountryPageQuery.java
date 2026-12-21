package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "国别分页条件")
public class CountryPageQuery extends PageQuery {

    @Size(max = 3)
    @Schema(description = "海关国别代码")
    private String countryCode;

    @Size(max = 100)
    @Schema(description = "国别中文名称")
    private String countryName;

    @Size(max = 200)
    @Schema(description = "国别英文名称")
    private String countryNameEn;

    @Size(max = 100)
    @Schema(description = "助记码")
    private String helpCode;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Size(max = 3)
    @Schema(description = "ISO 字母或数字编码")
    private String iso;

    @Schema(description = "创建起始时间")
    private LocalDateTime createdFrom;

    @Schema(description = "创建截止时间")
    private LocalDateTime createdTo;
}
