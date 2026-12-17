package com.joeableframework.admin.modules.logging.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.admin.modules.logging.domain.dto.param.SysLoginLogPageQuery;
import com.joeableframework.admin.modules.logging.domain.entity.SysLoginLog;
import com.joeableframework.admin.modules.logging.mapper.SysLoginLogMapper;
import com.joeableframework.admin.modules.logging.service.ISysLoginLogService;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

@Service
public class SysLoginLogService extends CrudService<SysLoginLogMapper, SysLoginLog> implements ISysLoginLogService {

    @Override
    public PageResult<SysLoginLog> listPage(SysLoginLogPageQuery query) {
        String keyword = query.getUserKeyword();
        var filter = Wrappers.<SysLoginLog>lambdaQuery()
                .select(SysLoginLog::getSysLoginLogId, SysLoginLog::getLoginTime, SysLoginLog::getSysUserCode,
                        SysLoginLog::getSysUserName, SysLoginLog::getSysOrgName, SysLoginLog::getSysRoleName,
                        SysLoginLog::getLoginIp, SysLoginLog::getLoginEventType)
                .and(StrUtil.isNotBlank(keyword), user -> user.like(SysLoginLog::getSysUserCode, keyword)
                        .or().like(SysLoginLog::getSysUserName, keyword).or().eq(SysLoginLog::getSysUserId, keyword))
                .eq(query.getEventType() != null, SysLoginLog::getLoginEventType, query.getEventType())
                .eq(StrUtil.isNotBlank(query.getLoginIp()), SysLoginLog::getLoginIp, query.getLoginIp())
                .like(StrUtil.isNotBlank(query.getSysOrgName()), SysLoginLog::getSysOrgName, query.getSysOrgName())
                .like(StrUtil.isNotBlank(query.getSysRoleName()), SysLoginLog::getSysRoleName, query.getSysRoleName())
                .eq(StrUtil.isNotBlank(query.getTraceId()), SysLoginLog::getTraceId, query.getTraceId())
                .ge(query.getStartTime() != null, SysLoginLog::getLoginTime, query.getStartTime())
                .lt(query.getEndTime() != null, SysLoginLog::getLoginTime, query.getEndTime())
                .orderByDesc(SysLoginLog::getLoginTime, SysLoginLog::getSysLoginLogId);
        return listPage(query, filter);
    }
}
