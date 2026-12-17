package com.joeableframework.admin.modules.rights.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

import java.util.List;

@Value
@Schema(description = "资源管理树")
public class SysResManageTree {

    @Schema(description = "首层资源使用的父级标识")
    String rootId;

    @Schema(description = "首层资源")
    List<SysResManageNode> children;
}
