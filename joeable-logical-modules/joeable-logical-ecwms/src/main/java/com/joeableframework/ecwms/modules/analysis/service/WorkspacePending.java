package com.joeableframework.ecwms.modules.analysis.service;

import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinJobPageQuery;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobService;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.LocnerCountPageQuery;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MovePageQuery;
import com.joeableframework.ecwms.modules.locner.service.ILocnerCountService;
import com.joeableframework.ecwms.modules.locner.service.ILocnerMoveService;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobPageQuery;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobPickItemService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 与跳转列表共用带组织范围的分页条件。各阶段各自去重，不能相加。 */
@Service
@RequiredArgsConstructor
public class WorkspacePending {
    private final BaseAccess access;
    private final ILocinJobService inbound;
    private final ILocoutJobService outbound;
    private final ILocnerMoveService moves;
    private final ILocnerCountService counts;
    private final ILocoutJobPickItemService picks;

    public Map<String, Long> list(String warehouseId, boolean blind, boolean alerts) {
        Map<String, Long> result = new LinkedHashMap<>();
        if (access.hasPermission("Ecwms:Locner:Count:Page")) {
            var query = new LocnerCountPageQuery();
            query.setWarehouseId(warehouseId);
            query.setPage(1);
            query.setPageSize(1);
            if (!alerts && access.hasPermission("Ecwms:Locner:Count:Record")) {
                for (String stage : List.of("FIRST", "RECOUNT")) {
                    query.setPending(stage);
                    result.put(stage, counts.listPage(query).getTotal());
                }
            }
            if (!blind && access.hasPermission("Ecwms:Locner:Count:Settle")) {
                query.setPending("DIFFERENCE");
                result.put("DIFFERENCE", counts.listPage(query).getTotal());
            }
        }
        if (blind) {
            return result;
        }
        if (alerts) {
            if (access.hasPermission("Ecwms:Locout:JobPick:Page")) {
                var query = new ExecutionPageQuery();
                query.setWarehouseId(warehouseId);
                query.setExceptionOnly(true);
                query.setPage(1);
                query.setPageSize(1);
                result.put("EXCEPTION", picks.listPicks(query).getTotal());
            }
            return result;
        }
        if (access.hasPermission("Ecwms:Locner:Move:Page")) {
            var query = new MovePageQuery();
            query.setWarehouseId(warehouseId);
            query.setPage(1);
            query.setPageSize(1);
            query.setPending(true);
            result.put("MOVE", moves.listPage(query).getTotal());
        }
        if (access.hasPermission("Ecwms:Locin:Job:Page")) {
            var query = new LocinJobPageQuery();
            query.setWarehouseId(warehouseId);
            query.setPage(1);
            query.setPageSize(1);
            for (String stage : List.of("RECEIVE", "PUTAWAY")) {
                query.setPending(stage);
                result.put(stage, inbound.listPage(query).getTotal());
            }
        }
        if (access.hasPermission("Ecwms:Locout:Job:Page")) {
            var query = new LocoutJobPageQuery();
            query.setWarehouseId(warehouseId);
            query.setPage(1);
            query.setPageSize(1);
            for (String stage : List.of("ALLOCATE", "PICK", "REVIEW", "LOAD")) {
                if ("ALLOCATE".equals(stage) && !access.hasPermission("Ecwms:Locout:JobTask:Page")) {
                    continue;
                }
                query.setPending(stage);
                result.put(stage, outbound.listPage(query).getTotal());
            }
        }
        return result;
    }
}
