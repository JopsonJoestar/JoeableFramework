package com.joeableframework.ecwms.modules.cost.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.RentRow;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRentDay;
import com.joeableframework.mybatisplus.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface CostRentDayMapper extends BaseMapper<CostRentDay> {

    Page<RentRow> selectDays(Page<RentRow> page, @Param("contractId") String contractId, @Param("start") LocalDate start,
                             @Param("end") LocalDate end, @Param("history") boolean history);

    List<RentRow> selectLatest(@Param("links") List<String> links, @Param("start") LocalDate start,
                               @Param("end") LocalDate end);

    LocalDate selectLastDate(@Param("contractId") String contractId);
}
