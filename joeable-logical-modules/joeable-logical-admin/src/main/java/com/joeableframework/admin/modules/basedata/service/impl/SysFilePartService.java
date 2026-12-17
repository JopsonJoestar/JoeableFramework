package com.joeableframework.admin.modules.basedata.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.admin.modules.basedata.domain.entity.SysFilePart;
import com.joeableframework.admin.modules.basedata.mapper.SysFilePartMapper;
import com.joeableframework.admin.modules.basedata.service.ISysFilePartService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class SysFilePartService extends CrudService<SysFilePartMapper, SysFilePart> implements ISysFilePartService {

    @Override
    public Optional<SysFilePart> getPartForUpdate(String uploadId, Integer partNumber) {
        return getOneOpt(Wrappers.<SysFilePart>lambdaQuery()
                .eq(SysFilePart::getUploadId, uploadId)
                .eq(SysFilePart::getPartNumber, partNumber).last("FOR UPDATE"));
    }

    @Override
    public void deleteByUploadId(String uploadId) {
        delete(Wrappers.<SysFilePart>lambdaQuery().eq(SysFilePart::getUploadId, uploadId));
    }
}
