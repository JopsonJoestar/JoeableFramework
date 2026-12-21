package com.joeableframework.admin.modules.designer.mapper;

import com.joeableframework.mybatisplus.mapper.CrudMapper;
import com.joeableframework.admin.modules.designer.domain.entity.SysReport;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SysReportMapper extends CrudMapper<SysReport> {}
