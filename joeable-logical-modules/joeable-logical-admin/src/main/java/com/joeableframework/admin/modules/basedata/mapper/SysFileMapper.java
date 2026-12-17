package com.joeableframework.admin.modules.basedata.mapper;

import com.joeableframework.admin.modules.basedata.domain.entity.SysFile;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SysFileMapper extends CrudMapper<SysFile> {

    // 上传 ID 在逻辑删除后仍不可复用，锁定读需包含历史记录。
    @Select("SELECT EXISTS(SELECT 1 FROM sys_file WHERE upload_id = #{uploadId} FOR UPDATE)")
    boolean existsUploadIdIncludingDeleted(@Param("uploadId") String uploadId);
}
