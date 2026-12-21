package com.joeableframework.ecwms.modules.cost.engine.rent;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.RentRow;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRentDay;
import com.joeableframework.ecwms.modules.cost.service.ICostRentDayService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class RentVersions {

    private final ICostRentDayService costRentDayService;

    /** 费用单已持有合同锁。只有完整生成成功，变动的日依据才与费用明细一起提交。 */
    @Transactional(propagation = Propagation.MANDATORY)
    public void save(List<CostRentDay> rows) {
        var latest = latest(rows);
        for (var row : rows) {
            var previous = latest.getOrDefault(row.getCostContractRateId(), Map.of()).get(row.getRentDate());
            if (previous != null && row.getCalculationHash().equals(previous.getCalculationHash())) {
                row.setCostRentDayId(previous.getCostRentDayId());
                row.setRevisionNo(previous.getRevisionNo());
                continue;
            }
            row.setRevisionNo(previous == null ? 1 : previous.getRevisionNo() + 1);
            if (!costRentDayService.save(row)) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED, "每日仓租依据保存失败");
            }
        }
    }

    public Map<String, Map<LocalDate, RentRow>> latest(List<CostRentDay> rows) {
        return costRentDayService.listLatest(rows).stream().collect(Collectors.groupingBy(RentRow::getCostContractRateId,
                Collectors.toMap(RentRow::getRentDate, Function.identity())));
    }
}
