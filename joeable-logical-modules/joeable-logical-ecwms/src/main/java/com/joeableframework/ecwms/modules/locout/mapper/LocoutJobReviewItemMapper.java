package com.joeableframework.ecwms.modules.locout.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.ReviewRow;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobReviewItem;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockChargeActivity;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface LocoutJobReviewItemMapper extends CrudMapper<LocoutJobReviewItem> {

    Page<ReviewRow> selectReviews(Page<ReviewRow> page, @Param("q") ExecutionPageQuery query);

    Page<ReviewRow> selectCandidates(Page<ReviewRow> page, @Param("q") ExecutionPageQuery query);

    List<StockChargeActivity> selectChargeReviews(@Param("warehouseId") String warehouseId,
                                                  @Param("entrusterId") String entrusterId);
}
