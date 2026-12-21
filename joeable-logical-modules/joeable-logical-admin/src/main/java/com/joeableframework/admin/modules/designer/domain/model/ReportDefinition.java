package com.joeableframework.admin.modules.designer.domain.model;

import tools.jackson.databind.annotation.JsonSerialize;
import com.joeableframework.admin.modules.designer.domain.enums.ReportDataTypeEnum;

import lombok.Data;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Data
public class ReportDefinition {
    private String sysReportId;
    private String reportCode;
    private String reportName;
    private String reportDesc;
    private String thumbnailFileId;
    private boolean disabled;
    private int schemaVersion = 1;
    private long version;
    private List<Sheet> sheets = new ArrayList<>();
    private List<Dataset> datasets = new ArrayList<>();
    private List<Link> links = new ArrayList<>();

    @Data public static class Sheet {
        private String sysReportSheetId;
        private String sheetName;
        private int rowCount = 40;
        private int columnCount = 12;
        private Map<Integer, Double> rowHeights = new LinkedHashMap<>();
        private Map<Integer, Double> columnWidths = new LinkedHashMap<>();
        private Map<Integer, Boolean> hiddenRows = new LinkedHashMap<>();
        private Map<Integer, Boolean> hiddenColumns = new LinkedHashMap<>();
        private Map<Integer, String> rowHiddenExpressions = new LinkedHashMap<>();
        private List<Cell> cells = new ArrayList<>();
        private List<Merge> merges = new ArrayList<>();
        private List<Region> regions = new ArrayList<>();
        private List<Layer> layers = new ArrayList<>();
        private PrintSettings print = new PrintSettings();
    }

    @Data public static class Cell {
        private String id;
        private int row;
        private int column;
        private Object value = "";
        @JsonSerialize(using = ReportParameterValueSerializer.class)
        private Object rawValue;
        private String expression;
        private Binding binding;
        private Style style = new Style();
        private List<Condition> conditions = new ArrayList<>();
        private boolean hidden;
        private String hiddenExpression;
        private Diagonal diagonal;
        private DynamicMerge dynamicMerge;
    }

    @Data public static class Diagonal {
        private String direction = "DOWN";
        private String first = "";
        private String second = "";
    }
    @Data public static class DynamicMerge {
        private String mode = "EQUAL";
        private String regionId;
    }

    @Data public static class Binding {
        private String datasetId;
        private String fieldId;
    }

    @Data public static class Style {
        private String fontFamily = "Noto Sans SC";
        private double fontSize = 10.5;
        private boolean bold;
        private boolean italic;
        private boolean underline;
        private String color = "#1f2937";
        private String background = "#ffffff";
        private String align = "left";
        private String verticalAlign = "middle";
        private boolean border = true;
        private Map<String, BorderLine> borders;
        private boolean wrap = true;
        private boolean strike;
        private String format;
    }

    @Data public static class BorderLine {
        private String style = "thin";
        private String color = "#9ca3af";
    }

    @Data public static class Condition {
        private String expression;
        private Style style = new Style();
    }

    @Data public static class Merge {
        private int startRow;
        private int endRow;
        private int startColumn;
        private int endColumn;
    }

    @Data public static class Region {
        private String id;
        private String type = "DETAIL";
        private String datasetId;
        private String parentId;
        private String relationId;
        private int startRow;
        private int endRow;
        private int startColumn;
        private int endColumn;
        private String direction = "ROWS";
        private int headerRows;
        private int footerRows;
        private String paddingMode = "NONE";
        private int paddingCount = 10;
        private boolean pageBreakPerGroup;
        private List<String> groupFieldIds = new ArrayList<>();
        private String rowFieldId;
        private String columnFieldId;
        private String valueFieldId;
        private String aggregate = "SUM";
    }

    @Data public static class Layer {
        private String imageFit = "CONTAIN";
        private String id;
        private String type = "TEXT";
        private int anchorRow;
        private int anchorColumn;
        private double offsetX;
        private double offsetY;
        private double width = 40;
        private double height = 20;
        private String text;
        private String expression;
        private String fileId;
        private String datasetId;
        private String categoryFieldId;
        private String valueFieldId;
        private String chartType = "bar";
        private String barcodeFormat = "QR_CODE";
        private int zIndex;
        private String image;
        private List<Map<String, Object>> chartData = new ArrayList<>();
    }

    @Data public static class PrintSettings {
        private String paper = "A4";
        private double width = 210;
        private double height = 297;
        private double marginTop = 10;
        private double marginRight = 10;
        private double marginBottom = 10;
        private double marginLeft = 10;
        private double scale = 1;
        private boolean fitWidth = true;
        private int repeatHeaderRows;
        private String header = "";
        private String footer = "{page}/{pages}";
        private String backgroundFileId;
        private boolean printBackgroundImage = true;
        private String rangeMode = "AUTO";
        private Merge range;
        private boolean centerHorizontally;
        private List<Integer> pageBreakBeforeRows = new ArrayList<>();
        private Merge fixedFooter;
    }

    @Data public static class Dataset {
        private String sysReportDatasetId;
        private String datasetCode;
        private String datasetName;
        private String providerCode;
        private Map<String, Object> config = new LinkedHashMap<>();
        private List<Field> fields = new ArrayList<>();
        private List<Param> params = new ArrayList<>();
    }

    @Data public static class Field {
        private String sysReportDatasetFieldId;
        private String fieldCode;
        private String fieldName;
        private String dataType = ReportDataTypeEnum.STRING.getCode();
        private Map<String, Object> format = new LinkedHashMap<>();
    }

    @Data public static class Param {
        private String sysReportDatasetParamId;
        private String paramCode;
        private String paramName;
        private String dataType = ReportDataTypeEnum.STRING.getCode();
        @JsonSerialize(using = ReportParameterValueSerializer.class)
        private Object defaultValue;
        private boolean required;
        private boolean queryVisible;
        private String controlType = "Input";
        private Map<String, Object> control = new LinkedHashMap<>();
    }

    @Data public static class Link {
        private String sysReportLinkId;
        private String sysReportSheetId;
        private String linkName;
        private String linkType;
        private String sourceKey;
        private Map<String, Object> config = new LinkedHashMap<>();
    }
}
