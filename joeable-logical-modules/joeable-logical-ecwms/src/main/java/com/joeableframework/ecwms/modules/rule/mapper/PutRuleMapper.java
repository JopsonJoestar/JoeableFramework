package com.joeableframework.ecwms.modules.rule.mapper;

import com.joeableframework.ecwms.modules.rule.domain.entity.PutRule;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PutRuleMapper extends CrudMapper<PutRule> {
}
