package com.joeableframework.admin.modules.basedata.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictPageQuery;
import com.joeableframework.admin.modules.basedata.domain.entity.SysDict;
import com.joeableframework.admin.modules.basedata.mapper.SysDictMapper;
import com.joeableframework.admin.modules.basedata.service.ISysDictService;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

@Service
public class SysDictService extends CrudService<SysDictMapper, SysDict> implements ISysDictService {

    @Override
    public PageResult<SysDict> listPage(SysDictPageQuery query) {
        String keyword = query.getKeyword();
        return listPage(query, Wrappers.<SysDict>lambdaQuery()
                // 编码列按大小写区分，搜索时忽略大小写，并把下划线和百分号当作普通字符。
                .and(StrUtil.isNotBlank(keyword), fields -> fields
                        .apply("LOCATE(LOWER({0}), LOWER(sys_dict_code)) > 0", keyword)
                        .or().apply("LOCATE({0}, sys_dict_name) > 0", keyword))
                .like(StrUtil.isNotBlank(query.getSysDictCode()), SysDict::getSysDictCode, query.getSysDictCode())
                .like(StrUtil.isNotBlank(query.getSysDictName()), SysDict::getSysDictName, query.getSysDictName())
                .eq(query.getFixed() != null, SysDict::getFixed, query.getFixed())
                .eq(query.getEnabled() != null, SysDict::getEnabled, query.getEnabled())
                .orderByAsc(SysDict::getSortNo, SysDict::getSysDictId));
    }

    @Override
    public List<SysDict> listBySysDictCodes(Collection<String> sysDictCodes) {
        return sysDictCodes.isEmpty() ? List.of()
                : list(Wrappers.<SysDict>lambdaQuery().in(SysDict::getSysDictCode, sysDictCodes));
    }

    @Override
    public List<SysDict> listForSync(Collection<String> fixedCodes) {
        // 同时检查已移除的定义和被自定义字典占用的内置字典编码。
        return list(Wrappers.<SysDict>lambdaQuery().eq(SysDict::getFixed, true)
                .or(!fixedCodes.isEmpty()).in(!fixedCodes.isEmpty(), SysDict::getSysDictCode, fixedCodes));
    }

    @Override
    public boolean existsBySysDictCode(String sysDictCode) {
        return exists(Wrappers.<SysDict>lambdaQuery().eq(SysDict::getSysDictCode, sysDictCode));
    }

    @Override
    public boolean updateEnabledById(SysDict sysDict, Boolean enabled) {
        return updateFieldsById(sysDict, fields -> fields.set(SysDict::getEnabled, enabled));
    }
}
