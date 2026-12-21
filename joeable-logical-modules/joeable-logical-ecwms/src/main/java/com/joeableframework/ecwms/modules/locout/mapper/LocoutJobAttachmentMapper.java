package com.joeableframework.ecwms.modules.locout.mapper;

import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobAttachment;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface LocoutJobAttachmentMapper extends CrudMapper<LocoutJobAttachment> {
}
