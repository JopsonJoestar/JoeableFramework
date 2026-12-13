package com.joeableframework.admin.modules.rights.handler;

import com.joeableframework.admin.common.enums.SysResTreeEnum;
import com.joeableframework.admin.modules.rights.controller.SysUserController;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.beans.PropertyEditorSupport;

@RestControllerAdvice(basePackageClasses = SysUserController.class)
public class RightsExceptionHandler {

    // 限定查询参数按编码绑定，避免 MVC 转换失败时回退到 Java 枚举名称。
    @InitBinder("treeCode")
    public void bindTreeCode(WebDataBinder binder) {
        binder.registerCustomEditor(SysResTreeEnum.class, new PropertyEditorSupport() {
            @Override
            public void setAsText(String text) {
                setValue(SysResTreeEnum.fromCode(text));
            }
        });
    }

    @ExceptionHandler(PessimisticLockingFailureException.class)
    public R<Void> handleWriteConflict() {
        return R.fail(ResultCode.RESOURCE_CONFLICT, "数据正在被其他用户修改，请刷新后重试");
    }
}
