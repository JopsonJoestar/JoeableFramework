package com.joeableframework.admin.modules.basedata.facade.support;

import cn.hutool.core.util.StrUtil;
import com.joeableframework.admin.common.validation.DictColorValidator;
import com.joeableframework.admin.modules.basedata.domain.SysDictDefinition;
import com.joeableframework.core.annotation.SysDict;
import com.joeableframework.core.enums.IBaseEnum;
import lombok.Getter;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.stereotype.Component;
import org.springframework.util.ClassUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

@Getter
@Component
public class SysDictEnumRegistry {

    private final Map<String, SysDictDefinition> definitions;
    private final List<String> conflicts;
    private final Set<String> conflictingCodes;

    public SysDictEnumRegistry() {
        var scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(SysDict.class, false));
        var found = new TreeMap<String, SysDictDefinition>();
        var errors = new ArrayList<String>();
        var invalid = new HashSet<String>();
        for (var candidate : scanner.findCandidateComponents("com.joeableframework")) {
            Class<?> type = ClassUtils.resolveClassName(candidate.getBeanClassName(), getClass().getClassLoader());
            SysDict dict = type.getAnnotation(SysDict.class);
            if (!type.isEnum() || !IBaseEnum.class.isAssignableFrom(type)
                    || StrUtil.isBlank(dict.code()) || dict.code().length() > 100
                    || StrUtil.isBlank(dict.label()) || dict.label().length() > 100) {
                invalid.add(dict.code());
                errors.add("无效的字典定义：" + dict.code());
                continue;
            }
            // 明细表按文本键判重，选项接口从枚举取得原始编码类型。
            var items = new LinkedHashMap<String, IBaseEnum<?>>();
            for (Object constant : type.getEnumConstants()) {
                var item = (IBaseEnum<?>) constant;
                Object code = item.getCode();
                String key = code instanceof Integer || code instanceof String ? code.toString() : null;
                if (StrUtil.isBlank(key) || key.length() > 100
                        || StrUtil.isBlank(item.getLabel()) || item.getLabel().length() > 100
                        || !DictColorValidator.isSupported(item.getColor())
                        || items.putIfAbsent(key, item) != null) {
                    invalid.add(dict.code());
                    errors.add(dict.code() + " 存在无效或重复的明细：" + code);
                }
            }
            var definition = new SysDictDefinition(dict.label(), Collections.unmodifiableMap(items));
            if (found.putIfAbsent(dict.code(), definition) != null) {
                invalid.add(dict.code());
                errors.add("重复的内置字典编码：" + dict.code());
            }
        }
        // 重复定义不能由类路径的扫描顺序决定生效项。
        invalid.forEach(found::remove);
        conflictingCodes = Set.copyOf(invalid);
        definitions = Collections.unmodifiableMap(found);
        conflicts = List.copyOf(errors);
    }
}
