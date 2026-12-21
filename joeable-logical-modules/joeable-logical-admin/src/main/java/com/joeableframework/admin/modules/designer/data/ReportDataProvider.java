package com.joeableframework.admin.modules.designer.data;

import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import java.util.List;
import java.util.Map;

public interface ReportDataProvider {
    enum Action { PREVIEW, PRINT, EXPORT }

    String code();
    String label();
    String permission();
    List<ReportDefinition.Field> fields();
    default List<ReportDefinition.Param> parameters() { return List.of(); }
    /** 通过报表中心输出冻结数据时，重新校验当前身份是否仍有权查看原始业务记录。 */
    default void checkSnapshotAccess(Map<String, Object> parameters) {}
    /** 业务快照只重验单据可见性和动作，不重新取数。默认不开放业务入口。 */
    default List<String> businessActions(Map<String, Object> parameters) { return List.of(); }
    Object query(Map<String, Object> parameters);
}
