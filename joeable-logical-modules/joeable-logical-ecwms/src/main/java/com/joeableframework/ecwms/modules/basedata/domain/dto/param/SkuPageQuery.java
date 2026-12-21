package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import com.joeableframework.ecwms.common.enums.ExpiryTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "商品分页查询")
public class SkuPageQuery extends PageQuery {

    @Schema(description = "委托人主键")
    @Size(max = 32)
    private String entrusterId;

    @Schema(description = "商品代码")
    @Size(max = 100)
    private String skuCode;

    @Schema(description = "客户商品代码")
    @Size(max = 100)
    private String customerSkuCode;

    @Schema(description = "商品名称")
    @Size(max = 255)
    private String skuName;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "默认原产国代码")
    @Size(max = 3)
    private String countryCode;

    @Schema(description = "品牌名称")
    @Size(max = 100)
    private String brandName;

    @Schema(description = "HS编码")
    @Size(max = 20)
    private String hsCode;

    @Schema(description = "商品计费分类标识")
    @Size(max = 30)
    private String skuCostType;

    @Schema(description = "有效期类型代码")
    private ExpiryTypeEnum expiryType;

    @Schema(description = "扫描条码")
    @Size(max = 100)
    private String barcode;

    @Schema(description = "商品查询属性 JSON 对象")
    private String skuExtJson;

    @Schema(description = "创建起始时间")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTimeStart;

    @Schema(description = "创建截止时间")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTimeEnd;
}
