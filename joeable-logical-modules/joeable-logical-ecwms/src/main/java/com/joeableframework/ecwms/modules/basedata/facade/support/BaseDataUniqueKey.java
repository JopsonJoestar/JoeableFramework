package com.joeableframework.ecwms.modules.basedata.facade.support;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Country;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Currency;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerBank;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerRelation;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerRole;
import com.joeableframework.ecwms.modules.basedata.domain.entity.ExtFieldConfig;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Pack;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Sku;
import com.joeableframework.ecwms.modules.basedata.domain.entity.SkuBarcode;
import com.joeableframework.ecwms.modules.basedata.domain.entity.SkuPack;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Unit;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Vehicle;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareZone;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WarehouseEntruster;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import org.springframework.dao.DuplicateKeyException;

import java.sql.SQLException;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/** 只翻译当前表已知的业务唯一键，让主键冲突及未知数据库错误交给统一异常处理。 */
public final class BaseDataUniqueKey {

    // 只读取 MySQL 1062 消息末尾的键名，避免把输入值中的文本误认成索引。
    private static final Pattern KEY = Pattern.compile("for key '(?:\\w+\\.)*(\\w+)'\\z");
    private static final Map<Class<? extends CrudEntity>, Map<String, String>> INDEXES = Map.ofEntries(
            Map.entry(Unit.class, Map.of("uk_unit_code", "海关单位代码已存在")),
            Map.entry(Country.class, Map.of("uk_country_code", "海关国别代码已存在")),
            Map.entry(Currency.class, Map.of("uk_currency_code", "海关币别代码已存在")),
            Map.entry(Customer.class, Map.of("uk_customer_code_deleted", "客户编码已存在")),
            Map.entry(CustomerRole.class, Map.of("uk_customer_role_deleted", "客户角色重复")),
            Map.entry(CustomerRelation.class, Map.of("uk_customer_relation_deleted", "合作关系重复")),
            Map.entry(CustomerBank.class, Map.of("uk_customer_account_deleted", "同币别银行账号重复")),
            Map.entry(Vehicle.class, Map.of("uk_vehicle_no_deleted", "车牌号码已存在")),
            Map.entry(Warehouse.class, Map.of("uk_warehouse_code_deleted", "仓库编码已存在")),
            Map.entry(WarehouseEntruster.class, Map.of("uk_warehouse_entruster_deleted", "仓库与委托人的服务关系已存在")),
            Map.entry(WareZone.class, Map.of("uk_warehouse_zone_code_deleted", "仓库内库区编码已存在")),
            Map.entry(WareBin.class, Map.of(
                    "uk_warehouse_bin_code_deleted", "仓库内库位编码已存在",
                    "uk_warehouse_bin_barcode_deleted", "仓库内库位条码已存在")),
            Map.entry(Pack.class, Map.of("uk_pack_name_deleted", "包装名称已存在")),
            Map.entry(Sku.class, Map.of("uk_entruster_sku_code_deleted", "同一委托人下的商品编码已存在")),
            Map.entry(SkuPack.class, Map.of("uk_sku_pack_deleted", "商品包装重复")),
            Map.entry(SkuBarcode.class, Map.of("uk_entruster_barcode_deleted", "同一委托人下的商品条码已存在")),
            Map.entry(ExtFieldConfig.class, Map.of("uk_ext_field", "同一委托人及作用域的字段键已占用")));

    private BaseDataUniqueKey() {
    }

    public static <T extends CrudEntity> boolean unique(T entity, Predicate<T> statement) {
        return unique(entity.getClass(), () -> statement.test(entity));
    }

    public static boolean unique(Class<? extends CrudEntity> type, BooleanSupplier statement) {
        try {
            return statement.getAsBoolean();
        } catch (DuplicateKeyException failure) {
            if (!(failure.getMostSpecificCause() instanceof SQLException sql)
                    || sql.getErrorCode() != 1062 || sql.getMessage() == null) {
                throw failure;
            }
            var match = KEY.matcher(sql.getMessage());
            String message = match.find() ? INDEXES.getOrDefault(type, Map.of()).get(match.group(1)) : null;
            if (message == null) {
                throw failure;
            }
            throw new BusinessException(ResultCode.DUPLICATE_RECORD, message);
        }
    }
}
