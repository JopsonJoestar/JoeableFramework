package com.joeableframework.ecwms.common;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.baomidou.mybatisplus.core.handlers.MybatisEnumTypeHandler;
import com.joeableframework.core.annotation.SysDict;
import com.joeableframework.core.enums.IBaseEnum;
import com.joeableframework.ecwms.common.enums.CostDirectionEnum;
import com.joeableframework.ecwms.common.enums.GenderEnum;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.common.enums.UnitTypeEnum;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.util.ClassUtils;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EcwmsEnumTest {

    private static final Set<String> NUMERIC = Set.of("LOCIN_STATUS", "LOCOUT_STATUS", "LOCNER_MOVE_STATUS",
            "LOCNER_COUNT_STATUS", "LOCNER_FROZEN_STATUS", "COST_DIRECTION", "LOCOUT_ORDER_STATUS", "WAVE_STATUS",
            "COST_STATUS");
    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void everyDictionaryHasUniqueCodesAndRoundTripsWithItsDeclaredType() throws NoSuchFieldException {
        var scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(SysDict.class, false));
        var dictionaries = new HashSet<String>();
        int total = 0;
        for (var candidate : scanner.findCandidateComponents(UnitTypeEnum.class.getPackageName())) {
            Class<?> type = ClassUtils.resolveClassName(candidate.getBeanClassName(), getClass().getClassLoader());
            SysDict dict = type.getAnnotation(SysDict.class);
            assertThat(dictionaries.add(dict.code())).as(dict.code()).isTrue();
            assertThat(dict.label()).isNotBlank();
            assertThat(type.getDeclaredField("code").isAnnotationPresent(EnumValue.class)).as(type.getName()).isTrue();
            var codes = new HashSet<String>();
            for (Object value : type.getEnumConstants()) {
                var item = (IBaseEnum<?>) value;
                Object code = item.getCode();
                String name = ((Enum<?>) value).name();
                assertThat(name).matches("[A-Z]+");
                assertThat(item.getLabel()).isNotBlank();
                assertThat(item.getColor()).isNull();
                assertThat(codes.add(code.toString())).as("%s/%s", dict.code(), code).isTrue();
                if (NUMERIC.contains(dict.code())) {
                    assertThat(code).isInstanceOf(Integer.class);
                    assertThat((Integer) code).isBetween(-128, 127);
                } else {
                    assertThat(code).isInstanceOf(String.class);
                    if (type != GenderEnum.class) {
                        assertThat(code).isEqualTo(name);
                    }
                }
                String encoded = json.writeValueAsString(value);
                assertThat(encoded).isEqualTo(json.writeValueAsString(code));
                assertThat(json.readValue(encoded, type)).isSameAs(value);
                total++;
            }
        }
        assertThat(dictionaries).hasSize(51).containsAll(NUMERIC);
        assertThat(total).isEqualTo(317);
    }

    @Test
    void bindsOnlyExactCodesWithoutCoercionOrOrdinalFallback() {
        assertThat(LocoutStatusEnum.fromCode(-100)).isEqualTo(LocoutStatusEnum.VOID);
        assertThat(LocoutStatusEnum.fromCode(0)).isEqualTo(LocoutStatusEnum.DRAFT);
        assertThat(LocoutStatusEnum.fromCode(65)).isEqualTo(LocoutStatusEnum.LOADING);
        assertThat(LocoutStatusEnum.fromCode(70)).isEqualTo(LocoutStatusEnum.LOADED);
        assertThat(CostDirectionEnum.fromCode(1)).isEqualTo(CostDirectionEnum.INCOME);
        assertThat(CostDirectionEnum.fromCode(-1)).isEqualTo(CostDirectionEnum.EXPENSE);
        assertThat(GenderEnum.fromCode("1")).isEqualTo(GenderEnum.MALE);
        assertThat(UnitTypeEnum.fromCode("W")).isEqualTo(UnitTypeEnum.W);
        for (String invalid : List.of("\"70\"", "\"LOADED\"", "1", "71", "70.0", "true")) {
            assertThrows(JacksonException.class, () -> json.readValue(invalid, LocoutStatusEnum.class));
        }
        for (String invalid : List.of("\"w\"", "\" W\"", "\"W \"", "\"UNKNOWN\"", "0")) {
            assertThrows(JacksonException.class, () -> json.readValue(invalid, UnitTypeEnum.class));
        }
        assertThrows(JacksonException.class, () -> json.readValue("1", GenderEnum.class));
        assertThatIllegalArgumentException().isThrownBy(() -> CostDirectionEnum.fromCode("1"));
        assertThatIllegalArgumentException().isThrownBy(() -> LocoutStatusEnum.fromCode(null));
    }

    @Test
    void mybatisUsesNativeCodesInBothDirections() throws SQLException {
        var statement = mock(PreparedStatement.class);
        var result = mock(ResultSet.class);
        var status = new MybatisEnumTypeHandler<>(LocoutStatusEnum.class);
        var gender = new MybatisEnumTypeHandler<>(GenderEnum.class);
        status.setNonNullParameter(statement, 1, LocoutStatusEnum.LOADED, null);
        gender.setNonNullParameter(statement, 2, GenderEnum.MALE, null);
        verify(statement).setObject(1, 70);
        verify(statement).setObject(2, "1");
        when(result.getObject("status", Integer.class)).thenReturn(-100);
        when(result.getObject("gender", String.class)).thenReturn("1");
        assertThat(status.getNullableResult(result, "status")).isEqualTo(LocoutStatusEnum.VOID);
        assertThat(gender.getNullableResult(result, "gender")).isEqualTo(GenderEnum.MALE);
    }
}
