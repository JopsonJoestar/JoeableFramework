package com.joeableframework.admin.modules.designer.domain.model;

import lombok.Data;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

@Data
public class PageLayout {
    private String runId;
    private Map<String, String> fontVersions = new LinkedHashMap<>();
    private List<Page> pages = new ArrayList<>();

    @Data public static class Page {
        private String sheetId;
        private double width;
        private double height;
        private double scale = 1;
        private List<Item> items = new ArrayList<>();
    }

    @Data public static class Item {
        private String elementId;
        private Integer fragmentStartRow;
        private Integer fragmentEndRow;
        private double x;
        private double y;
        private double width;
        private double height;
        private List<String> lines = new ArrayList<>();
        private String image;
    }
}
