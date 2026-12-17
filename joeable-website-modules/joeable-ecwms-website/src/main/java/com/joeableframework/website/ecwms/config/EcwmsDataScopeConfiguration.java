package com.joeableframework.website.ecwms.config;

import cn.hutool.core.util.EnumUtil;
import com.joeableframework.datascope.authorization.DataScopeEnum;
import com.joeableframework.datascope.authorization.DataScopeProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 每个受保护请求已由 Admin 加载当前身份，查询及自动计数共用同一份范围。 */
@Configuration(proxyBeanMethods = false)
public class EcwmsDataScopeConfiguration {

    @Bean
    DataScopeProvider dataScopeProvider() {
        return (statementId, loginUser) -> EnumUtil.getBy(DataScopeEnum.class, DataScopeEnum::getCode,
                loginUser.getDataScopeCode());
    }
}
