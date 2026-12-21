package com.joeableframework.ecwms.modules.basedata.mapper;

import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaPack;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.joeableframework.ecwms.modules.basedata.domain.entity.SkuPack;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SkuPackMapper extends CrudMapper<SkuPack> {

    List<PdaPack> selectPacks(@Param("ids") List<String> ids);
}
