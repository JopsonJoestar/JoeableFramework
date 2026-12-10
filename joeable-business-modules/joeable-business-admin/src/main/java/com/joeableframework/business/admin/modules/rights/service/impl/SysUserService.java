package com.joeableframework.business.admin.modules.rights.service.impl;

import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserPageQuery;
import com.joeableframework.business.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.business.admin.modules.rights.mapper.SysUserMapper;
import com.joeableframework.business.admin.modules.rights.service.ISysUserService;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class SysUserService extends CrudService<SysUserMapper, SysUser> implements ISysUserService {

    @Override
    public PageResult<SysUser> listPage(SysUserPageQuery query) {
        String sysUserCode = query.getSysUserCode();
        String sysUserName = query.getSysUserName();
        Boolean enabled = query.getEnabled();

        LambdaQueryWrapper<SysUser> condition = Wrappers.<SysUser>lambdaQuery()
                .eq(StringUtils.hasText(sysUserCode), SysUser::getSysUserCode, sysUserCode)
                .like(StrUtil.isNotBlank(sysUserName), SysUser::getSysUserName, sysUserName)
                .eq(enabled != null, SysUser::getEnabled, enabled)
                .orderByDesc(SysUser::getCreateTime, SysUser::getSysUserId);
        return listPage(query, condition);
    }

    @Override
    public boolean existsCode(String sysUserCode) {
        // A locking read sees the committed account state even inside an existing transaction.
        return getOneOpt(Wrappers.<SysUser>lambdaQuery()
                .select(SysUser::getSysUserId)
                .eq(SysUser::getSysUserCode, sysUserCode)
                .last("LIMIT 1 FOR UPDATE")).isPresent();
    }

    @Override
    public boolean updateEntityById(SysUser user) {
        return update(newUpdateEntity(user), Wrappers.<SysUser>lambdaUpdate()
                .eq(SysUser::getSysUserId, user.getSysUserId())
                .set(SysUser::getSysUserName, user.getSysUserName())
                .set(SysUser::getSysUserMobile, user.getSysUserMobile())
                .set(SysUser::getSysUserEmail, user.getSysUserEmail())
                .set(SysUser::getRemark, user.getRemark()));
    }

    @Override
    public boolean updateEnabledById(SysUser user, Boolean enabled) {
        SysUser update = newUpdateEntity(user);
        update.setEnabled(enabled);
        return updateById(update);
    }

    @Override
    public boolean updatePwdHashById(SysUser user, String pwdHash) {
        SysUser update = newUpdateEntity(user);
        update.setSysUserPwd(pwdHash);
        return updateById(update);
    }
}
