package com.joeableframework.core.domain.result;

import io.swagger.v3.oas.annotations.media.Schema;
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

    @Schema(description = "状态编码", example = "0")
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
        return fail(resultCode.getCode(), message);
    }

    public static <T> R<T> fail(int code, String message) {
        if (code == ResultCode.SUCCESS.getCode()) {
            throw new IllegalArgumentException("失败状态码不能为成功码 " + code);
        }
        return new R<T>().setCode(code).setMessage(message);
    }
}
