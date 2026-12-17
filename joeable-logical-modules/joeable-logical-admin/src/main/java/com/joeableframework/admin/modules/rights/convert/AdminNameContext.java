package com.joeableframework.admin.modules.rights.convert;

import com.joeableframework.admin.modules.rights.domain.dto.result.SysUserDisplay;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.Comparator;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BiConsumer;
import java.util.function.Function;

/** 当前一次转换使用的展示数据。UUID 匹配忽略大小写，保留原始主键。 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class AdminNameContext {

    private final Map<String, SysUserDisplay> users;

    public static AdminNameContext forUsers(Collection<SysUserDisplay> users) {
        var byId = new TreeMap<String, SysUserDisplay>(String.CASE_INSENSITIVE_ORDER);
        users.forEach(user -> byId.put(user.getSysUserId(), user));
        return new AdminNameContext(byId);
    }

    /** 用当前树中实际返回的主键关联父节点和身份选项，不改写历史实体。 */
    public static <T> Map<String, String> resolveTreeIds(Collection<T> rows, Function<T, String> id,
                                                        Function<T, String> parentId, BiConsumer<T, String> setParentId) {
        var ids = new TreeMap<String, String>(Comparator.nullsFirst(String.CASE_INSENSITIVE_ORDER));
        for (T row : rows) {
            String key = id.apply(row);
            ids.put(key, key);
        }
        for (T row : rows) {
            String parent = parentId.apply(row);
            if (parent != null) {
                setParentId.accept(row, ids.getOrDefault(parent, parent));
            }
        }
        return ids;
    }

    @Nullable SysUserDisplay getUser(@Nullable String sysUserId) {
        return StringUtils.hasText(sysUserId) ? users.get(sysUserId) : null;
    }
}
