package com.joeableframework.ecwms.modules.stock.mapper;

import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRestriction;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockUsed;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface StockUsedMapper extends CrudMapper<StockUsed> {

    List<StockRestriction> selectRestrictions(@Param("id") String id);
}
