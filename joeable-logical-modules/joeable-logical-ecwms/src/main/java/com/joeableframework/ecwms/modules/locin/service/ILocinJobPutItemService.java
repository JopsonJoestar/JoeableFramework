package com.joeableframework.ecwms.modules.locin.service;

import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobPutItem;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;

public interface ILocinJobPutItemService extends ICrudService<LocinJobPutItem> {

    List<LocinJobPutItem> listByJobId(String locinJobId);
}
