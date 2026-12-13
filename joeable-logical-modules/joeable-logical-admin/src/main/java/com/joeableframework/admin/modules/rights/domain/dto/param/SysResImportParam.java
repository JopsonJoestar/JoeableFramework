package com.joeableframework.admin.modules.rights.domain.dto.param;

import com.joeableframework.admin.common.enums.SysResTreeEnum;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

import java.util.List;

@Getter
@Setter
@Schema(description = "资源树导入配置")
public class SysResImportParam {

    @NotNull
    @Schema(description = "资源树编码")
    private SysResTreeEnum treeCode;

    @NotEmpty
    @ArraySchema(schema = @Schema(implementation = SysResImportNode.class))
    private List<JsonNode> children;
}
