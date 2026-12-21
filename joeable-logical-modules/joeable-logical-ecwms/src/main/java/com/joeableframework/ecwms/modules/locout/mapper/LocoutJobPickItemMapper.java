package com.joeableframework.ecwms.modules.locout.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.PickRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.ReviewCode;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobPickItem;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface LocoutJobPickItemMapper extends CrudMapper<LocoutJobPickItem> {

    Page<PickRow> selectPicks(Page<PickRow> page, @Param("q") ExecutionPageQuery query);

    List<PickRow> selectJobPicks(@Param("q") ExecutionPageQuery query);

    List<ReviewCode> selectReviewCodes(@Param("jobId") String jobId);
}
