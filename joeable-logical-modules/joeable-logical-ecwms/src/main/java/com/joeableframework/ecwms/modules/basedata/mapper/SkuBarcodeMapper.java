package com.joeableframework.ecwms.modules.basedata.mapper;

import com.joeableframework.ecwms.modules.basedata.domain.entity.SkuBarcode;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SkuBarcodeMapper extends CrudMapper<SkuBarcode> {
}
