package com.joeableframework.admin.modules.basedata.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Getter
@Setter
@Schema(description = "系统文件分页查询")
public class SysFilePageQuery extends PageQuery {

    @Size(max = 500)
    @Schema(description = "原始文件名，模糊匹配")
    private String originalFileName;

    @Size(max = 30)
    @Schema(description = "文件扩展名，不含点")
    private String fileExt;

    @Size(max = 50)
    @Schema(description = "所属业务对象类型")
    private String objectType;

    @Size(max = 64)
    @Schema(description = "所属业务对象标识")
    private String objectId;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @Schema(description = "上传开始日期，含当天")
    private LocalDate startDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @Schema(description = "上传结束日期，含当天")
    private LocalDate endDate;
}
