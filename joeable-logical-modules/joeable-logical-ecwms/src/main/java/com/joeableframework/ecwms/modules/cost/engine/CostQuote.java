package com.joeableframework.ecwms.modules.cost.engine;

import com.joeableframework.ecwms.modules.cost.domain.dto.result.CalculateSource;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRentDay;

import java.util.List;

public record CostQuote(CostContext context, CostPeriod period, boolean closed, String fingerprint,
                        List<CostLine> lines, List<CostRentDay> rentDays, List<String> errors,
                        List<CalculateSource> sources) {
}
