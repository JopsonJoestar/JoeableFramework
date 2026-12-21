package com.joeableframework.ecwms.modules.locout.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.WaveJobRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.WaveRow;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobWave;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface LocoutJobWaveMapper extends CrudMapper<LocoutJobWave> {

    Page<WaveRow> selectWaves(Page<WaveRow> page, @Param("q") ExecutionPageQuery query);

    Page<WaveJobRow> selectCandidates(Page<WaveJobRow> page, @Param("q") ExecutionPageQuery query);

    String selectLastNumber(@Param("prefix") String prefix);
}
