package com.joeableframework.ecwms.modules.cost.mapper;

import com.joeableframework.ecwms.modules.cost.domain.entity.CostItem;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

@Mapper
public interface CostItemMapper extends CrudMapper<CostItem> {

    List<CostItem> selectLastRevisions(@Param("keys") Collection<String> billingKeys);
}
