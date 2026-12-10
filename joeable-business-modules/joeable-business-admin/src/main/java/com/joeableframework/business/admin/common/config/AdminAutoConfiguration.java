package com.joeableframework.business.admin.common.config;

import com.joeableframework.business.admin.modules.rights.controller.SysUserController;
import com.joeableframework.business.admin.modules.rights.convert.SysUserConvert;
import com.joeableframework.business.admin.modules.rights.facade.impl.SysUserFacade;
import com.joeableframework.business.admin.modules.rights.mapper.SysUserMapper;
import com.joeableframework.business.admin.modules.rights.service.impl.SysUserService;
import com.joeableframework.business.admin.modules.rights.support.SysUserAccountLock;
import org.apache.ibatis.annotations.Mapper;
import org.mapstruct.factory.Mappers;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

@AutoConfiguration(afterName = "com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration")
@MapperScan(basePackageClasses = SysUserMapper.class, annotationClass = Mapper.class)
@Import({SysUserController.class, SysUserFacade.class, SysUserService.class, SysUserAccountLock.class})
public class AdminAutoConfiguration {

    @Bean
    SysUserConvert sysUserConvert() {
        return Mappers.getMapper(SysUserConvert.class);
    }
}
