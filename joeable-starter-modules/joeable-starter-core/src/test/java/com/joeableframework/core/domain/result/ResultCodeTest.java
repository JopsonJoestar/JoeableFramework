package com.joeableframework.core.domain.result;

import com.joeableframework.core.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResultCodeTest {

    @Test
    void frameworkCodesAreUniqueSortedAndInFrameworkRanges() {
        ResultCode[] codes = ResultCode.values();
        assertEquals(74, codes.length);
        assertEquals(ResultCode.SUCCESS, codes[0]);
        assertEquals(0, R.ok().getCode());
        for (int i = 1; i < codes.length; i++) {
            int code = codes[i].getCode();
            assertTrue(code > codes[i - 1].getCode(), codes[i].name());
            assertTrue(code >= 4000 && code <= 4199 || code >= 5000 && code <= 5199, codes[i].name());
        }
    }

    @ParameterizedTest
    @CsvSource(textBlock = """
            0, SUCCESS, 调用成功
            4000, INVALID_ARGUMENT, 请求参数无效
            4001, UNAUTHENTICATED, 未登录或登录已失效
            4002, PAYMENT_REQUIRED, 需要支付
            4003, FORBIDDEN, 权限不足
            4004, RESOURCE_NOT_FOUND, 资源不存在
            4005, METHOD_NOT_ALLOWED, 请求方法不支持
            4006, NOT_ACCEPTABLE, 不支持请求的响应格式
            4007, PROXY_AUTHENTICATION_REQUIRED, 需要代理认证
            4008, REQUEST_TIMEOUT, 请求超时
            4009, RESOURCE_CONFLICT, 资源状态冲突
            4010, RESOURCE_GONE, 资源已失效
            4011, LENGTH_REQUIRED, 缺少请求内容长度
            4012, PRECONDITION_FAILED, 请求前置条件不满足
            4013, CONTENT_TOO_LARGE, 请求内容过大
            4014, URI_TOO_LONG, 请求地址过长
            4015, UNSUPPORTED_MEDIA_TYPE, 请求内容类型不支持
            4016, RANGE_NOT_SATISFIABLE, 请求范围无效
            4017, EXPECTATION_FAILED, 无法满足请求预期
            4021, MISDIRECTED_REQUEST, 请求发送至错误的服务器
            4022, BUSINESS_RULE_VIOLATION, 当前操作不符合业务规则
            4023, RESOURCE_LOCKED, 资源已锁定
            4024, FAILED_DEPENDENCY, 前置操作失败
            4025, TOO_EARLY, 请求提交过早
            4026, UPGRADE_REQUIRED, 需要升级通信协议
            4028, PRECONDITION_REQUIRED, 缺少请求前置条件
            4029, TOO_MANY_REQUESTS, 请求过于频繁，请稍后重试
            4031, REQUEST_HEADER_FIELDS_TOO_LARGE, 请求头过大
            4051, UNAVAILABLE_FOR_LEGAL_REASONS, 因法律原因无法提供该资源
            4101, REQUIRED_ARGUMENT_MISSING, 缺少必填参数
            4102, DUPLICATE_RECORD, 记录已存在
            4103, VERSION_CONFLICT, 数据已变化，请刷新后重试
            4104, RELATED_DATA_EXISTS, 存在关联数据，无法执行当前操作
            4105, INVALID_RESOURCE_STATE, 当前数据状态不允许此操作
            4106, RESOURCE_DISABLED, 资源已停用
            4107, RESOURCE_PROTECTED, 受保护的资源不允许此操作
            4108, DUPLICATE_SUBMISSION, 请勿重复提交
            4109, CONCURRENT_MODIFICATION, 数据正在被其他请求修改，请稍后重试
            4110, INVALID_HIERARCHY, 层级关系不合法
            4111, HIERARCHY_CYCLE, 层级关系不能形成循环
            4112, HIERARCHY_DEPTH_EXCEEDED, 层级深度已达上限
            4113, SEQUENCE_EXHAUSTED, 可用编号已耗尽
            4114, INVALID_REFERENCE, 关联数据无效
            4115, DUPLICATE_ITEM, 提交的数据存在重复项
            4116, IMMUTABLE_FIELD, 指定字段创建后不可修改
            4120, EMPTY_FILE, 文件内容为空
            4121, UNSUPPORTED_FILE_TYPE, 不支持该文件类型
            4122, FILE_CHECKSUM_MISMATCH, 文件完整性校验失败
            4123, UPLOAD_INCOMPLETE, 文件尚未上传完成
            4124, IMPORT_VALIDATION_FAILED, 导入数据校验失败
            4130, BATCH_SIZE_EXCEEDED, 批量操作数量超过限制
            4131, TASK_IN_PROGRESS, 任务正在执行中
            4132, TASK_NOT_READY, 任务尚未就绪
            4133, TASK_CANCELLED, 任务已取消
            5000, INTERNAL_ERROR, 系统处理失败
            5001, NOT_IMPLEMENTED, 暂不支持该功能
            5002, DEPENDENCY_ERROR, 依赖服务调用失败
            5003, SERVICE_UNAVAILABLE, 服务暂不可用
            5004, DEPENDENCY_TIMEOUT, 依赖服务调用超时
            5005, HTTP_VERSION_NOT_SUPPORTED, 不支持该 HTTP 版本
            5006, VARIANT_ALSO_NEGOTIATES, 服务器内容协商配置错误
            5007, INSUFFICIENT_STORAGE, 存储空间不足
            5008, LOOP_DETECTED, 检测到循环依赖
            5011, NETWORK_AUTHENTICATION_REQUIRED, 需要网络认证
            5101, DATA_WRITE_FAILED, 数据写入失败
            5102, DATA_READ_FAILED, 数据读取失败
            5103, DATA_INCONSISTENT, 数据一致性异常
            5104, CONFIGURATION_ERROR, 系统配置异常
            5105, FILE_STORAGE_ERROR, 文件存储失败
            5106, FILE_PROCESSING_FAILED, 文件处理失败
            5107, TASK_SUBMISSION_FAILED, 任务提交失败
            5108, TASK_EXECUTION_FAILED, 任务执行失败
            5109, INVALID_DEPENDENCY_RESPONSE, 依赖服务返回数据异常
            5199, UNKNOWN_ERROR, 系统异常，请稍后重试
            """)
    void matchesWireContract(int code, ResultCode resultCode, String message) {
        assertEquals(code, resultCode.getCode());
        assertEquals(message, resultCode.getMessage());
    }

    @ParameterizedTest
    @EnumSource(value = ResultCode.class, names = "SUCCESS", mode = EnumSource.Mode.EXCLUDE)
    void keepsNumericJsonAndBusinessExceptionCode(ResultCode resultCode) {
        var failure = R.<String>fail(resultCode).setData("detail");
        assertEquals(resultCode.getMessage(), failure.getMessage());
        assertEquals("提示", R.fail(resultCode, "提示").getMessage());
        var exception = new BusinessException(resultCode, "提示");
        assertSame(resultCode, exception.getResultCode());
        assertEquals(resultCode.getCode(), exception.getCode());
        assertEquals("提示", exception.getMessage());
        assertEquals(resultCode.getMessage(), new BusinessException(resultCode).getMessage());

        var mapper = JsonMapper.builder().build();
        var json = mapper.writeValueAsString(failure);
        assertTrue(mapper.readTree(json).path("code").isIntegralNumber());
        R<String> restored = mapper.readValue(json, new TypeReference<>() {});
        assertEquals(resultCode.getCode(), restored.getCode());
        assertEquals("detail", restored.getData());
        assertEquals(resultCode.getMessage(), restored.getMessage());
    }

    @Test
    void rejectsSuccessAtEveryFailureEntry() {
        assertThrows(IllegalArgumentException.class, () -> R.fail(ResultCode.SUCCESS));
        assertThrows(IllegalArgumentException.class, () -> R.fail(ResultCode.SUCCESS, "提示"));
        assertThrows(IllegalArgumentException.class, () -> new BusinessException(ResultCode.SUCCESS));
        assertThrows(IllegalArgumentException.class, () -> new BusinessException(ResultCode.SUCCESS, "提示"));
    }
}
