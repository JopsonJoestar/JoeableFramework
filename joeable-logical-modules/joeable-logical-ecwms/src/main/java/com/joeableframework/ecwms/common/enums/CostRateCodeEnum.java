package com.joeableframework.ecwms.common.enums;

import cn.hutool.core.lang.Assert;
import cn.hutool.core.util.EnumUtil;
import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.joeableframework.core.annotation.SysDict;
import com.joeableframework.core.enums.IBaseEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
@SysDict(code = "COST_RATE_CODE", label = "费率代码")
public enum CostRateCodeEnum implements IBaseEnum<String> {

    PUTAWAY("PUTAWAY", "上架入库费"),
    FREEZING("FREEZING", "日冻费"),
    INBOUND("INBOUND", "进货作业费"),
    SORTING("SORTING", "分拣费"),
    OUTBOUND("OUTBOUND", "出货作业费"),
    THROUGHPUT("THROUGHPUT", "进出费"),
    RENT("RENT", "仓租费"),
    PROCESSING("PROCESSING", "加工处理费"),
    LABELING("LABELING", "包装贴标费"),
    CARTON("CARTON", "外箱贴标费"),
    HANDLING("HANDLING", "装卸费"),
    ORDER("ORDER", "订单处理费"),
    UNLOADING("UNLOADING", "卸货费"),
    UNSTUFFING("UNSTUFFING", "卸柜操作费"),
    LOADING("LOADING", "装车操作费"),
    OPERATION("OPERATION", "操作费"),
    REFREEZING("REFREEZING", "复冻费"),
    STORAGE("STORAGE", "堆存费"),
    PICKING("PICKING", "下架出库费"),
    FORKLIFT("FORKLIFT", "叉车费"),
    LABOR("LABOR", "人工费"),
    COLLECTION("COLLECTION", "现场代收"),
    TRANSFER("TRANSFER", "货权转移费"),
    OVERTIME("OVERTIME", "加班费"),
    WIPING("WIPING", "擦包费"),
    STUFFING("STUFFING", "场装费"),
    OTHER("OTHER", "其他费用");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static CostRateCodeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(CostRateCodeEnum.class, CostRateCodeEnum::getCode, code),
                "未知费率代码");
    }
}
