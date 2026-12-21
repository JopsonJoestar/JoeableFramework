package com.joeableframework.admin.modules.designer.data;

import com.joeableframework.admin.modules.designer.domain.enums.ReportDataTypeEnum;

import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import com.joeableframework.core.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class LoginUserReportDataProvider implements ReportDataProvider {

    @Override public String code() { return "loginUser"; }
    @Override public String label() { return "登录用户"; }
    @Override public String permission() { return "Admin:Designer:SysReport:Preview"; }
    @Override public List<ReportDefinition.Field> fields() {
        return List.of(
                field("sysUserCode", "登录账号", ReportDataTypeEnum.STRING),
                field("sysUserName", "用户名称", ReportDataTypeEnum.STRING),
                field("sysOrgCode", "组织编码", ReportDataTypeEnum.STRING),
                field("sysOrgName", "组织名称", ReportDataTypeEnum.STRING),
                field("sysRoleCode", "角色编码", ReportDataTypeEnum.STRING),
                field("sysRoleName", "角色名称", ReportDataTypeEnum.STRING),
                field("currentTime", "当前时间", ReportDataTypeEnum.DATETIME));
    }
    @Override public Object query(Map<String, Object> parameters) {
        var loginUser = com.joeableframework.security.util.SecurityUtil.requireLoginUser();
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("sysUserCode", loginUser.getSysUserCode());
        row.put("sysUserName", loginUser.getSysUserName());
        row.put("sysOrgCode", loginUser.getSysOrgCode());
        row.put("sysOrgName", loginUser.getSysOrgName());
        row.put("sysRoleCode", loginUser.getSysRoleCode());
        row.put("sysRoleName", loginUser.getSysRoleName());
        row.put("currentTime", LocalDateTime.now());
        return List.of(row);
    }
    private static ReportDefinition.Field field(String code, String name, ReportDataTypeEnum type) {
        ReportDefinition.Field field = new ReportDefinition.Field();
        field.setFieldCode(code); field.setFieldName(name); field.setDataType(type.getCode());
        return field;
    }
}
