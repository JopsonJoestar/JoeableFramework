package com.joeableframework.core.domain.result;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.util.Assert;

/**
 * 框架标准响应使用 HTTP 200，仅 0 表示成功。失败码的千位 4 表示请求或业务条件问题，5 表示系统或依赖问题。
 * 百位 0 对应 HTTP 语义，其他百位由 Core 统一定义。业务模块通过 message 补充具体原因。
 */
@Getter
@RequiredArgsConstructor
public enum ResultCode {

    // 成功
    SUCCESS(0, "调用成功"),

    // 请求错误（HTTP 4xx）
    INVALID_ARGUMENT(4000, "请求参数无效"),
    UNAUTHENTICATED(4001, "未登录或登录已失效"),
    PAYMENT_REQUIRED(4002, "需要支付"),
    FORBIDDEN(4003, "权限不足"),
    RESOURCE_NOT_FOUND(4004, "资源不存在"),
    METHOD_NOT_ALLOWED(4005, "请求方法不支持"),
    NOT_ACCEPTABLE(4006, "不支持请求的响应格式"),
    PROXY_AUTHENTICATION_REQUIRED(4007, "需要代理认证"),
    REQUEST_TIMEOUT(4008, "请求超时"),
    RESOURCE_CONFLICT(4009, "资源状态冲突"),
    RESOURCE_GONE(4010, "资源已失效"),
    LENGTH_REQUIRED(4011, "缺少请求内容长度"),
    PRECONDITION_FAILED(4012, "请求前置条件不满足"),
    CONTENT_TOO_LARGE(4013, "请求内容过大"),
    URI_TOO_LONG(4014, "请求地址过长"),
    UNSUPPORTED_MEDIA_TYPE(4015, "请求内容类型不支持"),
    RANGE_NOT_SATISFIABLE(4016, "请求范围无效"),
    EXPECTATION_FAILED(4017, "无法满足请求预期"),
    MISDIRECTED_REQUEST(4021, "请求发送至错误的服务器"),
    BUSINESS_RULE_VIOLATION(4022, "当前操作不符合业务规则"),
    RESOURCE_LOCKED(4023, "资源已锁定"),
    FAILED_DEPENDENCY(4024, "前置操作失败"),
    TOO_EARLY(4025, "请求提交过早"),
    UPGRADE_REQUIRED(4026, "需要升级通信协议"),
    PRECONDITION_REQUIRED(4028, "缺少请求前置条件"),
    TOO_MANY_REQUESTS(4029, "请求过于频繁，请稍后重试"),
    REQUEST_HEADER_FIELDS_TOO_LARGE(4031, "请求头过大"),
    UNAVAILABLE_FOR_LEGAL_REASONS(4051, "因法律原因无法提供该资源"),

    // 数据状态、重复及并发冲突
    REQUIRED_ARGUMENT_MISSING(4101, "缺少必填参数"),
    DUPLICATE_RECORD(4102, "记录已存在"),
    VERSION_CONFLICT(4103, "数据已变化，请刷新后重试"),
    RELATED_DATA_EXISTS(4104, "存在关联数据，无法执行当前操作"),
    INVALID_RESOURCE_STATE(4105, "当前数据状态不允许此操作"),
    RESOURCE_DISABLED(4106, "资源已停用"),
    RESOURCE_PROTECTED(4107, "受保护的资源不允许此操作"),
    DUPLICATE_SUBMISSION(4108, "请勿重复提交"),
    CONCURRENT_MODIFICATION(4109, "数据正在被其他请求修改，请稍后重试"),

    // 层级、关联及数据约束
    INVALID_HIERARCHY(4110, "层级关系不合法"),
    HIERARCHY_CYCLE(4111, "层级关系不能形成循环"),
    HIERARCHY_DEPTH_EXCEEDED(4112, "层级深度已达上限"),
    SEQUENCE_EXHAUSTED(4113, "可用编号已耗尽"),
    INVALID_REFERENCE(4114, "关联数据无效"),
    DUPLICATE_ITEM(4115, "提交的数据存在重复项"),
    IMMUTABLE_FIELD(4116, "指定字段创建后不可修改"),

    // 文件及导入校验
    EMPTY_FILE(4120, "文件内容为空"),
    UNSUPPORTED_FILE_TYPE(4121, "不支持该文件类型"),
    FILE_CHECKSUM_MISMATCH(4122, "文件完整性校验失败"),
    UPLOAD_INCOMPLETE(4123, "文件尚未上传完成"),
    IMPORT_VALIDATION_FAILED(4124, "导入数据校验失败"),

    // 批量操作及任务状态
    BATCH_SIZE_EXCEEDED(4130, "批量操作数量超过限制"),
    TASK_IN_PROGRESS(4131, "任务正在执行中"),
    TASK_NOT_READY(4132, "任务尚未就绪"),
    TASK_CANCELLED(4133, "任务已取消"),

    // 系统错误（HTTP 5xx）
    INTERNAL_ERROR(5000, "系统处理失败"),
    NOT_IMPLEMENTED(5001, "暂不支持该功能"),
    DEPENDENCY_ERROR(5002, "依赖服务调用失败"),
    SERVICE_UNAVAILABLE(5003, "服务暂不可用"),
    DEPENDENCY_TIMEOUT(5004, "依赖服务调用超时"),
    HTTP_VERSION_NOT_SUPPORTED(5005, "不支持该 HTTP 版本"),
    VARIANT_ALSO_NEGOTIATES(5006, "服务器内容协商配置错误"),
    INSUFFICIENT_STORAGE(5007, "存储空间不足"),
    LOOP_DETECTED(5008, "检测到循环依赖"),
    NETWORK_AUTHENTICATION_REQUIRED(5011, "需要网络认证"),

    // 系统处理及依赖故障
    DATA_WRITE_FAILED(5101, "数据写入失败"),
    DATA_READ_FAILED(5102, "数据读取失败"),
    DATA_INCONSISTENT(5103, "数据一致性异常"),
    CONFIGURATION_ERROR(5104, "系统配置异常"),
    FILE_STORAGE_ERROR(5105, "文件存储失败"),
    FILE_PROCESSING_FAILED(5106, "文件处理失败"),
    TASK_SUBMISSION_FAILED(5107, "任务提交失败"),
    TASK_EXECUTION_FAILED(5108, "任务执行失败"),
    INVALID_DEPENDENCY_RESPONSE(5109, "依赖服务返回数据异常"),

    // 未知异常
    UNKNOWN_ERROR(5199, "系统异常，请稍后重试");

    private final int code;
    private final String message;

    public ResultCode requireFailure() {
        Assert.isTrue(this != SUCCESS, "失败状态码不能为成功码 0");
        return this;
    }
}
