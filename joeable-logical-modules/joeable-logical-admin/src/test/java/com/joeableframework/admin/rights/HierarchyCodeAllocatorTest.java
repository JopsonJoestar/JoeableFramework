package com.joeableframework.admin.rights;

import com.joeableframework.admin.common.constant.AdminConstant;
import com.joeableframework.admin.modules.rights.hierarchy.HierarchyCodeAllocator;
import com.joeableframework.datascope.authorization.SysOrgCodePath;
import com.joeableframework.security.constant.SecurityConstant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.fail;

class HierarchyCodeAllocatorTest {

    @Test
    void pathsHaveASingleRootAndAtMostSixteenSegments() {
        assertThat(AdminConstant.ROOT_CODE).isEqualTo(SecurityConstant.ADMINISTRATOR).isEqualTo("001");
        assertThat(HierarchyCodeAllocator.isValid("001")).isTrue();
        assertThat(HierarchyCodeAllocator.isValid("001".repeat(16))).isTrue();
        assertThat(HierarchyCodeAllocator.isValid("001".repeat(17))).isFalse();
        assertThat(HierarchyCodeAllocator.isDirectChild("001", "001002")).isTrue();
        assertThat(HierarchyCodeAllocator.isDirectChild("001", "001002003")).isFalse();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"000", "002", "002001", "001000", "001/01", "001%", "００１"})
    void rejectsInvalidPaths(String path) {
        assertThat(HierarchyCodeAllocator.isValid(path)).isFalse();
    }

    @ParameterizedTest
    @CsvSource({",001002001", "001002009,001002010", "001002998,001002999"})
    void appendsWithoutLoadingSiblings(String maximum, String expected) {
        int next = HierarchyCodeAllocator.nextSequence("001002", maximum, () -> fail("无需查询空号"));
        assertThat(HierarchyCodeAllocator.childCode("001002", next)).isEqualTo(expected);
    }

    @Test
    void checksTheEntireBatchBeforeReturningTheSmallestGap() {
        assertThat(HierarchyCodeAllocator.nextSequence("001", "001999",
                () -> List.of("001999", "001003", "001001"))).isEqualTo(2);
        for (String invalid : List.of("001000", "002999", "001001002", "001")) {
            assertThat(HierarchyCodeAllocator.nextSequence("001", invalid, () -> fail("非法最大编码"))).isZero();
            assertThat(HierarchyCodeAllocator.nextSequence("001", "001999", () -> List.of("001002", invalid))).isZero();
        }
        assertThat(HierarchyCodeAllocator.nextSequence("001", "001999", () -> IntStream.rangeClosed(1, 999)
                .mapToObj(i -> HierarchyCodeAllocator.childCode("001", i)).toList()))
                .isGreaterThan(SysOrgCodePath.MAX_SEQUENCE);
    }
}
