package com.joeableframework.ecwms.modules.basedata.facade.support;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Sku;
import com.joeableframework.ecwms.modules.basedata.domain.entity.SkuBarcode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DuplicateKeyException;

import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BaseDataUniqueKeyTest {

    @Test
    void translatesOnlyTheBusinessKeyOfTheTargetTable() {
        var failure = new DuplicateKeyException("insert", new SQLException(
                "Duplicate entry 'value' for key 'b_sku_barcode.uk_entruster_barcode_deleted'", "23000", 1062));
        assertThatThrownBy(() -> BaseDataUniqueKey.unique(new SkuBarcode(), row -> {
            throw failure;
        })).isInstanceOf(BusinessException.class).hasMessage("同一委托人下的商品条码已存在");
        assertThatThrownBy(() -> BaseDataUniqueKey.unique(new Sku(), row -> {
            throw failure;
        })).isSameAs(failure);
    }

    @ParameterizedTest
    @ValueSource(strings = {"PRIMARY", "b_sku.uk_unknown"})
    void doesNotInterpretValuesAsKeys(String index) {
        var failure = new DuplicateKeyException("insert", new SQLException(
                "Duplicate entry 'for key 'uk_entruster_sku_code_deleted'' for key '" + index + "'", "23000", 1062));
        assertThatThrownBy(() -> BaseDataUniqueKey.unique(new Sku(), row -> {
            throw failure;
        })).isSameAs(failure);
    }
}
