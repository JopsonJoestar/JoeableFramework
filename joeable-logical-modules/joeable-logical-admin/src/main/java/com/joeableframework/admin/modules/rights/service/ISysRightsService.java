package com.joeableframework.admin.modules.rights.service;

import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsDetail;
import com.joeableframework.admin.modules.rights.domain.entity.SysRights;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;

public interface ISysRightsService extends ICrudService<SysRights> {

    List<SysRightsDetail> listBySysUserId(String sysUserId);
}
