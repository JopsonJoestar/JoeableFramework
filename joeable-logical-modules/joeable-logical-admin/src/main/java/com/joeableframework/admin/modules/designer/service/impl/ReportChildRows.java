package com.joeableframework.admin.modules.designer.service.impl;

import com.joeableframework.admin.modules.designer.engine.ReportException;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 在主表版本校验通过的事务中，对比工作表、数据集、字段、参数或关联的完整快照。 */
final class ReportChildRows {
    private ReportChildRows() {}

    static <T extends CrudEntity> void save(ICrudService<T> service, Collection<String> owners,
                                            List<T> stored, List<T> incoming,
                                            Function<T, String> id, Function<T, String> owner) {
        var previous = stored.stream().collect(Collectors.toMap(id, Function.identity()));
        var creates = new ArrayList<T>();
        var updates = new ArrayList<T>();
        for (T record : incoming) {
            String parent = owner.apply(record);
            if (!owners.contains(parent)) throw new ReportException("报表子记录归属无效");
            T old = previous.remove(id.apply(record));
            if (old == null) {
                creates.add(record);
            } else {
                if (!Objects.equals(owner.apply(old), parent)) throw new ReportException("禁止改变子记录归属");
                record.setVersion(old.getVersion());
                updates.add(record);
            }
        }
        if (!creates.isEmpty()) {
            if (!service.listByIds(creates.stream().map(id).toList()).isEmpty()) {
                throw new ReportException("禁止引用其他报表的子记录");
            }
            if (!service.saveBatch(creates)) throw new ReportException("报表子记录新增失败");
        }
        for (T record : updates) {
            if (!service.updateById(record)) throw new ReportException("报表子记录已变化，请重新加载");
        }
        if (!previous.isEmpty() && !service.deleteByIds(previous.keySet())) {
            throw new ReportException("报表子记录删除失败");
        }
    }
}
