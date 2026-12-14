package com.joeableframework.core.domain.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;

@Getter
@Setter
@NoArgsConstructor
@Accessors(chain = true)
@Schema(title = "统一响应结构体", description = "标准返回值对象")
public class R<T> implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Setter(AccessLevel.PRIVATE)
    @Schema(description = "业务状态码，0 表示成功，4xxx 或 5xxx 表示失败", example = "0")
    private Integer code;

    @Schema(description = "响应结果")
    private T data;

    @Schema(description = "响应描述", example = "调用成功")
    private String message;

    public static <T> R<T> ok(T data) {
        return new R<T>()
                .setCode(ResultCode.SUCCESS.getCode())
                .setData(data)
                .setMessage(ResultCode.SUCCESS.getMessage());
    }

    public static R<Void> ok() {
        return ok(null);
    }

    public static <T> R<T> fail(ResultCode resultCode) {
        return fail(resultCode, resultCode.getMessage());
    }

    public static <T> R<T> fail(ResultCode resultCode, String message) {
        return new R<T>().setCode(resultCode.requireFailure().getCode()).setMessage(message);
    }
}
