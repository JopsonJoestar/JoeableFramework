package com.joeableframework.ecwms.modules.locout.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LoadItemRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LoadRow;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutLoad;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface LocoutLoadMapper extends CrudMapper<LocoutLoad> {

    Page<LoadRow> selectLoads(Page<LoadRow> page, @Param("q") ExecutionPageQuery query);

    List<LoadItemRow> selectLoadItems(@Param("id") String id);

    String selectLastNumber(@Param("prefix") String prefix);
}
