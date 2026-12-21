package com.joeableframework.admin.modules.basedata.service;

/** 业务模块按文件主键检查有效引用。检查期间文件主记录已加锁。 */
@FunctionalInterface
public interface SysFileReference {

    boolean isReferenced(String sysFileId);
}
