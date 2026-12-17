package com.joeableframework.admin.modules.rights.hierarchy;

import com.joeableframework.admin.common.constant.AdminConstant;
import com.joeableframework.datascope.authorization.SysOrgCodePath;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/** 组织和角色共用的单根路径。调用方在创建事务中按同一父级提供最大编码和占用情况。 */
public final class HierarchyCodeAllocator {

    private HierarchyCodeAllocator() {
    }

    public static boolean isValid(@Nullable String code) {
        return SysOrgCodePath.isValid(code) && code.startsWith(AdminConstant.ROOT_CODE);
    }

    public static boolean isDirectChild(String parentCode, @Nullable String code) {
        return isValid(code) && code.startsWith(parentCode)
                && code.length() == parentCode.length() + SysOrgCodePath.SEGMENT_LENGTH;
    }

    /** 0 表示同级数据异常，超过最大序号表示号段已满。仅在历史最大号达到上限后读取未删除的同级编码。 */
    public static int nextSequence(String parentCode, @Nullable String maximum, Supplier<List<String>> activeCodes) {
        if (maximum == null) {
            return 1;
        }
        if (!isDirectChild(parentCode, maximum)) {
            return 0;
        }
        int last = Integer.parseInt(maximum, parentCode.length(), maximum.length(), 10);
        if (last < SysOrgCodePath.MAX_SEQUENCE) {
            return last + 1;
        }
        boolean[] occupied = new boolean[SysOrgCodePath.MAX_SEQUENCE + 1];
        for (String code : activeCodes.get()) {
            if (!isDirectChild(parentCode, code)) {
                return 0;
            }
            occupied[Integer.parseInt(code, parentCode.length(), code.length(), 10)] = true;
        }
        int next = 1;
        while (next <= SysOrgCodePath.MAX_SEQUENCE && occupied[next]) {
            next++;
        }
        return next;
    }

    public static String childCode(String parentCode, int sequence) {
        return parentCode + String.format(Locale.ROOT, "%0" + SysOrgCodePath.SEGMENT_LENGTH + "d", sequence);
    }
}
