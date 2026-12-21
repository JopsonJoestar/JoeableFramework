package com.joeableframework.admin.modules.designer.dto.record;

import java.util.Map;

public record Manifest(int version, String definitionHash, Map<String,String> assets, Map<String,String> drillTargets, Map<String,String> drillSheets) {}
