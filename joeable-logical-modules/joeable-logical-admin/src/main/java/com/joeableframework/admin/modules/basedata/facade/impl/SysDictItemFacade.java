package com.joeableframework.admin.modules.basedata.facade.impl;

import com.joeableframework.admin.common.enums.AdminUniqueKeyEnum;
import com.joeableframework.admin.common.enums.SysDictColorEnum;
import com.joeableframework.admin.modules.basedata.convert.SysDictItemConvert;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictItemCreateParam;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictItemEnabledParam;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictItemUpdateParam;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysDictItemRow;
import com.joeableframework.admin.modules.basedata.domain.entity.SysDict;
import com.joeableframework.admin.modules.basedata.domain.entity.SysDictItem;
import com.joeableframework.admin.modules.basedata.facade.ISysDictItemFacade;
import com.joeableframework.admin.modules.basedata.service.ISysDictItemService;
import com.joeableframework.admin.modules.basedata.service.ISysDictService;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class SysDictItemFacade implements ISysDictItemFacade {

    private final ISysDictService sysDictService;
    private final ISysDictItemService sysDictItemService;
    private final SysDictItemConvert sysDictItemConvert;

    @Override
    public R<List<SysDictItemRow>> doListBySysDictId(String sysDictId) {
        return R.ok(sysDictItemService.listBySysDictIds(List.of(sysDictId)).stream()
                .map(sysDictItemConvert::toRow).toList());
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<String> doCreate(SysDictItemCreateParam param) {
        SysDict sysDict = requireDict(param.getSysDictId());
        if (!Boolean.FALSE.equals(sysDict.getFixed())) {
            return R.fail(ResultCode.RESOURCE_PROTECTED, "内置字典只能通过同步新增明细");
        }
        if (sysDictItemService.existsByLogicalKey(sysDict.getSysDictId(), param.getSysDictItemCode())) {
            return R.fail(ResultCode.DUPLICATE_RECORD, AdminUniqueKeyEnum.DICT_ITEM_CODE.getMessage());
        }
        SysDictItem item = sysDictItemConvert.toEntity(param);
        item.setSysDictId(sysDict.getSysDictId());
        return AdminUniqueKeyEnum.DICT_ITEM_CODE.write(() -> sysDictItemService.save(item))
                ? R.ok(item.getSysDictItemId()) : R.fail(ResultCode.DATA_WRITE_FAILED);
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<String> doUpdateById(SysDictItemUpdateParam param) {
        SysDictItem item = sysDictItemService.getOptById(param.getSysDictItemId())
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        if (!item.getSysDictItemCode().equals(param.getSysDictItemCode())) {
            requireCustomDict(item.getSysDictId());
            if (sysDictItemService.existsByLogicalKey(item.getSysDictId(), param.getSysDictItemCode())) {
                return R.fail(ResultCode.DUPLICATE_RECORD, AdminUniqueKeyEnum.DICT_ITEM_CODE.getMessage());
            }
        } else if (!Objects.equals(item.getColor(), param.getColor())) {
            SysDict dict = requireDict(item.getSysDictId());
            if (Boolean.TRUE.equals(dict.getFixed()) && SysDictColorEnum.DICT_CODE.equals(dict.getSysDictCode())) {
                return R.fail(ResultCode.RESOURCE_PROTECTED, "内置颜色值不能修改");
            }
        }
        sysDictItemConvert.toEntity(param, item);
        return AdminUniqueKeyEnum.DICT_ITEM_CODE.write(() -> sysDictItemService.updateById(item))
                ? R.ok(item.getSysDictItemId()) : R.fail(ResultCode.VERSION_CONFLICT);
    }

    @Override
    @Transactional
    public R<Boolean> doEnabledById(SysDictItemEnabledParam param) {
        SysDictItem item = sysDictItemService.getOptById(param.getSysDictItemId())
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        requireCustomDict(item.getSysDictId());
        return sysDictItemService.updateEnabledById(item, param.getEnabled())
                ? R.ok(param.getEnabled()) : R.fail(ResultCode.VERSION_CONFLICT);
    }

    @Override
    @Transactional
    public R<Void> doDeleteById(String sysDictItemId) {
        SysDictItem item = sysDictItemService.getOptById(sysDictItemId)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        requireCustomDict(item.getSysDictId());
        return sysDictItemService.deleteById(item.getSysDictItemId()) ? R.ok() : R.fail(ResultCode.RESOURCE_NOT_FOUND);
    }

    private SysDict requireDict(String sysDictId) {
        return sysDictService.getOptById(sysDictId)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
    }

    private void requireCustomDict(String sysDictId) {
        SysDict sysDict = requireDict(sysDictId);
        if (!Boolean.FALSE.equals(sysDict.getFixed())) {
            throw new BusinessException(ResultCode.RESOURCE_PROTECTED, "内置字典明细不能修改编码、启停或删除");
        }
    }
}
