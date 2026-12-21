package com.joeableframework.admin.modules.designer.engine;

import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition.*;
import com.joeableframework.core.exception.BusinessException;
import java.math.RoundingMode;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.*;
import static com.joeableframework.admin.modules.designer.engine.ReportDefinitionValidator.require;

final class ReportFormatter {
    private ReportFormatter() {}
    private static final Set<String> BUILTIN_NUMBER_FORMATS = Set.of("0", "0.00", "#,##0.00", "0.00%", "'¥'#,##0.00", "'$'#,##0.00", "'€'#,##0.00", "0.00E0");
    public static String format(Object value, String pattern) {
        if (value == null) return "";
        if (pattern == null || pattern.isBlank()) return value instanceof BigDecimal number ? number.stripTrailingZeros().toPlainString() : value.toString();
        try {
            if ("CNY_UPPER".equals(pattern)) {
                if(value.toString().isEmpty())return "";
                require(!(value instanceof String)||value.toString().matches("-?\\d+(?:\\.\\d+)?"),"人民币金额大写要求有效数值");
                return moneyUpper(ReportExpressions.decimal(value));
            }
            if (pattern.startsWith("date:")) {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern.substring(5));
                String text = value.toString();
                if (text.matches("\\d{2}:\\d{2}(:\\d{2}(\\.\\d+)?)?")) return LocalTime.parse(text).format(formatter);
                return text.length() == 10 ? LocalDate.parse(text).atStartOfDay().format(formatter)
                        : LocalDateTime.parse(text.replace(' ', 'T')).format(formatter);
            }
            DecimalFormat formatter = BUILTIN_NUMBER_FORMATS.contains(pattern) || pattern.matches("(?:'[^']+')?(?:#,##)?0(?:\\.0{1,16})?%?")
                    ? new DecimalFormat(pattern, DecimalFormatSymbols.getInstance(Locale.US)) : new DecimalFormat(pattern);
            BigDecimal number;
            try { number = ReportExpressions.decimal(value); }
            catch (NumberFormatException ex) { return value.toString(); }
            return formatter.format(number);
        } catch (RuntimeException ex) { throw new ReportException("单元格格式与数据不匹配：" + pattern, ex); }
    }

    static String moneyUpper(BigDecimal value) {
        require(value.abs().compareTo(new BigDecimal("999999999999.99")) <= 0, "人民币金额大写超过 999999999999.99");
        long cents = value.abs().setScale(2, RoundingMode.HALF_EVEN).movePointRight(2).longValueExact();
        if (cents == 0) return "零元整";
        String digits = "零壹贰叁肆伍陆柒捌玖", whole = Long.toString(cents / 100);
        StringBuilder result = new StringBuilder(); boolean zero = false;
        String[] units = {"", "拾", "佰", "仟"};
        for (int i = 0; i < whole.length(); i++) {
            int digit = whole.charAt(i) - '0', position = whole.length() - i - 1;
            if (digit != 0) {
                if (zero && !result.isEmpty()) result.append('零');
                result.append(digits.charAt(digit)).append(units[position % 4]); zero = false;
            } else zero = true;
            if (position == 8 || position == 4) {
                if (!result.isEmpty() && result.charAt(result.length()-1) != '亿' && result.charAt(result.length()-1) != '万') result.append(position == 8 ? "亿" : "万");
                zero = false;
            }
        }
        if (result.isEmpty()) result.append('零');
        result.append('元'); int jiao = (int) (cents % 100 / 10), fen = (int) (cents % 10);
        if (jiao > 0) result.append(digits.charAt(jiao)).append('角');
        else if (fen > 0 && cents >= 100) result.append('零');
        if (fen > 0) result.append(digits.charAt(fen)).append('分');
        if (jiao == 0 && fen == 0) result.append('整');
        return (value.signum() < 0 ? "负" : "") + result;
    }

}
