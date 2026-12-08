package com.joeableframework.mybatisplus.util;

import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.schema.Table;

public final class MyBatisUtil {

    private MyBatisUtil() {
    }

    /** Returns the unquoted table name without its schema. */
    public static String getTableName(Table table) {
        return requireNamedTable(table).getUnquotedName();
    }

    /** Builds a column from a single trusted identifier and its parsed table. */
    public static Column buildColumn(Table table, String columnName) {
        if (columnName == null || columnName.isBlank()) {
            throw new IllegalArgumentException("Column name must not be blank");
        }
        return new Column(requireNamedTable(table), columnName);
    }

    private static Table requireNamedTable(Table table) {
        String name = table == null ? null : table.getName();
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Table name must not be blank");
        }
        return table;
    }
}
