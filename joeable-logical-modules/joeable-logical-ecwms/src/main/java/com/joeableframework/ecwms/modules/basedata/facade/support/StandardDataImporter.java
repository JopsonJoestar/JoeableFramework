package com.joeableframework.ecwms.modules.basedata.facade.support;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.enums.ImportStatusEnum;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.StandardImportParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.UnitCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.StandardImportPreview;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.StandardImportResult;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.StandardImportRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Unit;
import com.joeableframework.ecwms.modules.basedata.service.IUnitService;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import com.joeableframework.mybatisplus.service.ICrudService;
import jakarta.validation.Validator;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 每次从随包发布的快照和当前记录生成比对结果。导入在所属 Facade 的事务内重新比对，
 * 只接受代码和预览版本，数据库主键、标准字段与引用关系都从服务端取得。
 */
@Component
@RequiredArgsConstructor
public class StandardDataImporter {

    private final JsonMapper jsonMapper;
    private final Validator validator;
    private final DataAccessScope dataAccessScope;
    private final IUnitService unitService;

    @Getter
    @Setter
    private static class Document {
        private String version;
        private String verifiedOn;
        private List<Map<String, String>> items;
    }

    public <T extends CrudEntity, P> Plan<T, P> compare(String kind, Class<P> paramType, List<T> records,
                                                 Function<T, String> codeOf, Function<T, String> idOf) {
        Document document;
        MessageDigest digest;
        try {
            byte[] data = new ClassPathResource("basedata/" + kind + ".json").getContentAsByteArray();
            digest = MessageDigest.getInstance("SHA-256");
            digest.update(data);
            document = jsonMapper.readValue(data, Document.class);
        } catch (IOException | NoSuchAlgorithmException ex) {
            throw new IllegalStateException("无法加载内置资料 " + kind, ex);
        }
        Map<String, T> existing = records.stream().collect(Collectors.toMap(codeOf, Function.identity()));
        Map<String, String> codesById = records.stream().collect(Collectors.toMap(idOf, codeOf));
        var unitNames = document.getItems().stream().filter(row -> row.containsKey("unitCode"))
                .collect(Collectors.toMap(row -> row.get("unitCode"), row -> row.get("unitName")));
        var baseIds = records.stream().filter(Unit.class::isInstance).map(Unit.class::cast)
                .map(Unit::getBaseUnitId).filter(Objects::nonNull).collect(Collectors.toSet());
        StringBuilder snapshot = new StringBuilder();
        Map<String, P> params = new LinkedHashMap<>();
        List<StandardImportRow> rows = new ArrayList<>();
        for (var fields : document.getItems()) {
            String code = fields.get(kind + "Code");
            boolean common = Boolean.parseBoolean(fields.remove("common"));
            var values = new HashMap<>(fields);
            String baseCode = values.remove("baseUnitCode");
            values.put("enabled", "true");
            values.put("sortNo", "0");
            P param = jsonMapper.convertValue(values, paramType);
            if (!validator.validate(param).isEmpty() || params.putIfAbsent(code, param) != null) {
                throw new IllegalStateException("内置资料错误或代码重复 " + kind + " " + code);
            }

            T current = existing.get(code);
            Map<String, String> before = new LinkedHashMap<>();
            List<String> changes = new ArrayList<>();
            if (current != null) {
                snapshot.append('|').append(code).append(':').append(idOf.apply(current)).append(':').append(current.getVersion());
                var actual = jsonMapper.convertValue(current, new TypeReference<Map<String, String>>() { });
                if (current instanceof Unit unit) {
                    // 数据库中保存的是 UUID。换算和精度比较均按业务值进行。
                    fields.putIfAbsent("baseUnitCode", "");
                    fields.putIfAbsent("conversionRate", "");
                    actual.put("baseUnitCode", codesById.getOrDefault(unit.getBaseUnitId(), ""));
                    BigDecimal rate = unit.getConversionRate();
                    actual.put("conversionRate", rate == null ? "" : rate.stripTrailingZeros().toPlainString());
                }
                fields.forEach((key, expected) -> {
                    String value = Objects.toString(actual.get(key), "");
                    before.put(key, value);
                    if (!expected.equals(value)) {
                        changes.add(key);
                    }
                });
            }
            boolean referenced = current instanceof Unit unit && changes.stream().anyMatch(UNIT_MEANING::contains)
                    && (baseIds.contains(unit.getUnitId()) || unitService.existsUsageByUnitCode(code));
            boolean invalidBase = baseCode != null && existing.get(baseCode) instanceof Unit base
                    && (!Boolean.TRUE.equals(base.getEnabled()) || base.getBaseUnitId() != null
                        || base.getConversionRate() == null || base.getConversionRate().compareTo(BigDecimal.ONE) != 0
                        || base.getUnitType() == null || !base.getUnitType().getCode().equals(fields.get("unitType"))
                        || !Objects.equals(unitNames.get(baseCode), base.getUnitName()));
            snapshot.append(referenced ? 'R' : '-').append(invalidBase ? 'B' : '-');
            rows.add(new StandardImportRow(code, common, fields, before, changes, referenced, invalidBase));
        }
        var preview = new StandardImportPreview(document.getVersion(), document.getVerifiedOn(),
                HexFormat.of().formatHex(digest.digest(snapshot.toString().getBytes(StandardCharsets.UTF_8))), rows);
        return new Plan<>(preview, existing, params);
    }

    private static final List<String> UNIT_MEANING = List.of("unitName", "unitType", "unitSymbol", "baseUnitCode", "conversionRate");

    @RequiredArgsConstructor
    public final class Plan<T extends CrudEntity, P> {
        @Getter
        private final StandardImportPreview preview;
        private final Map<String, T> existing;
        private final Map<String, P> params;

        public StandardImportResult apply(StandardImportParam input, String updatePermission, ICrudService<T> service,
                                   Function<P, T> create, BiConsumer<P, T> merge) {
            if (input.getOverwrite() && !dataAccessScope.hasPermission(updatePermission)) {
                throw new BusinessException(ResultCode.FORBIDDEN);
            }
            if (!preview.getPreviewVersion().equals(input.getPreviewVersion())) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT, "资料已变化，请重新预览");
            }
            var selected = new HashSet<>(input.getCodes());
            if (selected.size() != input.getCodes().size() || !params.keySet().containsAll(selected)) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "存在重复或未知的内置代码");
            }
            for (var row : preview.getItems()) {
                String base = row.getStandard().get("baseUnitCode");
                if (selected.contains(row.getCode()) && base != null && !base.isEmpty() && !existing.containsKey(base)) {
                    if (!params.containsKey(base)) {
                        throw new IllegalStateException("内置资料缺少基准单位 " + base);
                    }
                    selected.add(base);
                }
            }
            var result = new StandardImportResult(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
            var ordered = preview.getItems().stream().filter(row -> selected.contains(row.getCode()))
                    .sorted(Comparator.comparing(row -> !row.getStandard().getOrDefault("baseUnitCode", "").isEmpty()))
                    .toList();
            for (var row : ordered) {
                String code = row.getCode();
                switch (importRow(row, input.getOverwrite(), service, create, merge)) {
                    case CREATE -> result.getCreated().add(code);
                    case UPDATE -> result.getUpdated().add(code);
                    case SKIP -> result.getSkipped().add(code);
                    case RESTRICTED -> result.getRestricted().add(code);
                }
            }
            return result;
        }

        private ImportStatusEnum importRow(StandardImportRow row, boolean overwrite, ICrudService<T> service,
                                           Function<P, T> create, BiConsumer<P, T> merge) {
            if (row.getReferenced() || row.getInvalidBase()) {
                return ImportStatusEnum.RESTRICTED;
            }
            String code = row.getCode();
            T current = existing.get(code);
            if (current != null && (!overwrite || row.getChanges().isEmpty())) {
                return ImportStatusEnum.SKIP;
            }
            P param = params.get(code);
            if (param instanceof UnitCreateParam unit) {
                String base = row.getStandard().get("baseUnitCode");
                if (base != null && !base.isEmpty()) {
                    unit.setBaseUnitId(((Unit) existing.get(base)).getUnitId());
                }
            }
            if (current == null) {
                T entity = create.apply(param);
                if (!BaseDataUniqueKey.unique(entity, service::save)) {
                    throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
                }
                existing.put(code, entity);
                return ImportStatusEnum.CREATE;
            }
            merge.accept(param, current);
            if (!service.updateById(current)) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
            return ImportStatusEnum.UPDATE;
        }
    }
}
