package com.joeableframework.admin.modules.basedata.facade.impl;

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
        SysDict sysDict = sysDictService.getOptById(param.getSysDictId())
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        if (!Boolean.FALSE.equals(sysDict.getFixed())) {
            return R.fail(ResultCode.RESOURCE_PROTECTED, "固定字典只能通过同步新增明细");
        }
        if (sysDictItemService.existsByLogicalKey(sysDict.getSysDictId(), param.getSysDictItemCode())) {
            return R.fail(ResultCode.DUPLICATE_RECORD, "字典明细编码已存在");
        }
        SysDictItem item = sysDictItemConvert.toEntity(param);
        item.setSysDictId(sysDict.getSysDictId());
        return sysDictItemService.save(item) ? R.ok(item.getSysDictItemId()) : R.fail(ResultCode.DATA_WRITE_FAILED);
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<String> doUpdateById(SysDictItemUpdateParam param) {
        SysDictItem item = sysDictItemService.getOptById(param.getSysDictItemId())
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        if (!item.getSysDictItemCode().equals(param.getSysDictItemCode())) {
            requireManualDict(item.getSysDictId());
            if (sysDictItemService.existsByLogicalKey(item.getSysDictId(), param.getSysDictItemCode())) {
                return R.fail(ResultCode.DUPLICATE_RECORD, "字典明细编码已存在");
            }
        }
        sysDictItemConvert.toEntity(param, item);
        return sysDictItemService.updateById(item) ? R.ok(item.getSysDictItemId()) : R.fail(ResultCode.VERSION_CONFLICT);
    }

    @Override
    @Transactional
    public R<Boolean> doEnabledById(SysDictItemEnabledParam param) {
        SysDictItem item = sysDictItemService.getOptById(param.getSysDictItemId())
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        requireManualDict(item.getSysDictId());
        return sysDictItemService.updateEnabledById(item, param.getEnabled())
                ? R.ok(param.getEnabled()) : R.fail(ResultCode.VERSION_CONFLICT);
    }

    @Override
    @Transactional
    public R<Void> doDeleteById(String sysDictItemId) {
        SysDictItem item = sysDictItemService.getOptById(sysDictItemId)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        requireManualDict(item.getSysDictId());
        return sysDictItemService.deleteById(item.getSysDictItemId()) ? R.ok() : R.fail(ResultCode.RESOURCE_NOT_FOUND);
    }

    private void requireManualDict(String sysDictId) {
        SysDict sysDict = sysDictService.getOptById(sysDictId)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        if (!Boolean.FALSE.equals(sysDict.getFixed())) {
            throw new BusinessException(ResultCode.RESOURCE_PROTECTED, "固定字典明细不能改码、启停或删除");
        }
    }
}
