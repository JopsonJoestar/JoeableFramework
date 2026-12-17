package com.joeableframework.admin.modules.basedata.file;

import lombok.extern.slf4j.Slf4j;
import org.dromara.x.file.storage.core.FileInfo;
import org.dromara.x.file.storage.core.UploadPretreatment;
import org.dromara.x.file.storage.core.aspect.FileStorageAspect;
import org.dromara.x.file.storage.core.aspect.UploadAspectChain;
import org.dromara.x.file.storage.core.platform.FileStorage;
import org.dromara.x.file.storage.core.recorder.FileRecorder;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Slf4j
final class SysFileUploadAspect implements FileStorageAspect {

    @Override
    public FileInfo uploadAround(UploadAspectChain chain, FileInfo info, UploadPretreatment request,
                                 FileStorage storage, FileRecorder recorder) {
        if (request.getSaveFilename() == null && request.getSaveThFilename() == null
                && TransactionSynchronizationManager.isActualTransactionActive()
                && TransactionSynchronizationManager.isSynchronizationActive()) {
            // 在登记前保留 SDK 生成的定位信息，即使记录器返回 false 也能清理本次写入。
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == STATUS_UNKNOWN) {
                        log.error("上传事务结果未确认，请核对平台 {}、文件 {}", info.getPlatform(), info.getFilename());
                    } else if (status == STATUS_ROLLED_BACK) {
                        try {
                            // 记录已经回滚，仅通过平台清理本次原图及缩略图。
                            if (!storage.delete(info)) {
                                log.error("回滚清理文件失败，平台 {}，文件 {}", info.getPlatform(), info.getFilename());
                            }
                        } catch (RuntimeException failure) {
                            log.error("回滚清理文件异常，平台 {}，文件 {}", info.getPlatform(), info.getFilename(), failure);
                        }
                    }
                }
            });
        }
        return chain.next(info, request, storage, recorder);
    }
}
