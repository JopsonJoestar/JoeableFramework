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
@SysDict(code = "STOCK_CHANGE", label = "库存变动类型")
public enum StockChangeEnum implements IBaseEnum<String> {

    RECEIVE("RECEIVE", "入库收货"),
    PUTAWAY("PUTAWAY", "入库上架"),
    RESERVE("RESERVE", "出库占用"),
    RELEASE("RELEASE", "释放占用"),
    PICK("PICK", "拣货转出"),
    STAGE("STAGE", "拣货转入复核区"),
    LOAD("LOAD", "装车出库"),
    ROLLBACK("ROLLBACK", "出库撤销回库"),
    LOCK("LOCK", "移仓占用"),
    UNLOCK("UNLOCK", "取消移仓占用"),
    REMOVE("REMOVE", "移仓转出"),
    PLACE("PLACE", "移仓转入"),
    FREEZE("FREEZE", "库存冻结"),
    UNFREEZE("UNFREEZE", "库存解冻"),
    GAIN("GAIN", "盘盈"),
    LOSS("LOSS", "盘亏");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static StockChangeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(StockChangeEnum.class, StockChangeEnum::getCode, code),
                "未知库存变动类型");
    }
}
