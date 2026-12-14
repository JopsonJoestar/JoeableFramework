package com.joeableframework.admin.modules.basedata.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "批量查询字典选项")
public class SysDictOptionsParam {

    @NotEmpty
    @Schema(description = "字典编码列表")
    private List<@NotBlank @Size(max = 100) String> dictCodes;
}
