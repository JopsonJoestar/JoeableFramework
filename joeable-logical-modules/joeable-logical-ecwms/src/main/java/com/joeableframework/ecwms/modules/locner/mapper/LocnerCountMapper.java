package com.joeableframework.ecwms.modules.locner.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.LocnerCountPageQuery;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerCount;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface LocnerCountMapper extends CrudMapper<LocnerCount> {

    Page<LocnerCount> selectPending(Page<LocnerCount> page, @Param("q") LocnerCountPageQuery query,
                                    @Param("userId") String userId);

    String selectLastNumber(@Param("prefix") String prefix);

    List<String> selectChangedStockIds(@Param("count") LocnerCount count);

    boolean existsLockedBin(@Param("warehouseId") String warehouseId, @Param("wareBinId") String wareBinId);
}
