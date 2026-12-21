package com.joeableframework.ecwms.modules.stock.mapper;

import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRentMovement;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEvent;
import com.joeableframework.mybatisplus.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface StockEventMapper extends BaseMapper<StockEvent> {

    List<StockRentMovement> selectRentMovements(@Param("warehouseId") String warehouseId,
                                                @Param("entrusterId") String entrusterId,
                                                @Param("shipperId") String shipperId,
                                                @Param("cutoff") LocalDateTime cutoff,
                                                @Param("pallets") boolean pallets);
}
