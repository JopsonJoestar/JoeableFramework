# 日志持久化与扩展

Logging 负责采集和调度，由应用选择把记录写入数据库还是其他存储。自定义记录服务时，先确定要保存的字段，再决定查询权限、索引与保留策略。

## 实现记录服务

[ISysLogRecordService](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-starter-modules/joeable-starter-logging/src/main/java/com/joeableframework/core/logging/ISysLogRecordService.java) 接收已经组装好的快照。以下示例取自 [Admin 记录器](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/logging/recorder/SysLogRecordService.java)。

```java
@Service
@RequiredArgsConstructor
public class SysLogRecordService implements ISysLogRecordService {
    private final ISysLogService sysLogService;
    private final SysLogConvert sysLogConvert;

    @Override
    public void save(SysLogRecord record) {
        if (!sysLogService.save(sysLogConvert.toEntity(record))) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
    }
}
```

`save` 由日志工作线程调用。在方法内完成写入，直接读取快照中的操作人和链路信息。请求可能已经结束，依赖线程中的登录上下文会造成操作人缺失。

## 操作日志持久化示例

使用 MyBatis-Plus 时，可以参照 [Admin 实体](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/logging/domain/entity/SysLog.java)、[转换器](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/logging/convert/SysLogConvert.java)和[建表脚本](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/_database/joeable-admin-schema.sql)配置表级访问。将实现类放入组件扫描范围，Mapper 放入应用的 Mapper 扫描范围。

| 记录内容 | 保存时核对 |
| --- | --- |
| 操作名称、开始时间、耗时、成功标记 | 构造记录时必填。开始时间使用 UTC，耗时单位为毫秒 |
| 模块、业务标识、操作人、链路 ID | 直接保存采集时的值，缺失时留空 |
| 阶段计时 | 保留多行文本及顺序，未标记阶段时留空 |
| 请求方法、路由模板、HTTP 状态 | 后台任务没有请求上下文时允许为空 |
| 业务码、异常类型 | 与 HTTP 状态分别保存，避免用 HTTP 200 推断执行成功 |

[Admin 操作日志](../../../admin/logging/sys-log.md)维护具体表字段、列表和详情协议。使用自定义表时，建议按发生时间和主键确定稳定排序。时间范围使用左闭右开区间，连续两次查询不会重复包含分界时刻。

## 扩展与验收

1. 提供单个记录服务 Bean。通过自动配置提供时，将配置顺序放在 `SysLogAutoConfiguration` 之前。
2. 分别触发成功、业务失败、异常和后台任务，核对快照字段与持久化结果。业务结果和日志写入分别验收。
3. 在隔离测试中让保存操作失败。记录器应产生告警，原请求仍保留自身的执行结果。异步队列容量、关闭等待和告警频率见[异步写入](./index.md#从提交到写入)。
