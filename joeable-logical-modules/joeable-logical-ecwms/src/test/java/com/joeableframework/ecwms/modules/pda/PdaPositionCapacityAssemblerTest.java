package com.joeableframework.ecwms.modules.pda;

import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaLimit;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaPosition;
import com.joeableframework.ecwms.modules.pda.facade.support.PdaPositionCapacityAssembler;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.BinOccupancy;
import com.joeableframework.ecwms.modules.stock.capacity.StockCapacity;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PdaPositionCapacityAssemblerTest {

    @Test
    void subtractsPlansButCountsTheSamePhysicalPalletOnlyOnce() {
        var capacity = mock(StockCapacity.class);
        var bin = new WareBin();
        bin.setWareBinId("B");
        bin.setMaxQty(BigDecimal.valueOf(100));
        bin.setMaxPalletQty(BigDecimal.valueOf(2));
        bin.setMaxArea(BigDecimal.TEN);
        var actual = content("P1", false, 30);
        var plan = content("P1", true, 20);
        var incoming = content("P2", true, 10);
        when(capacity.load("warehouse", Set.of("B"), false)).thenReturn(
                new StockCapacity.Space(Map.of("B", bin), Map.of(), Map.of(), List.of(actual, plan, incoming)));
        var position = new PdaPosition();
        position.setWareBinId("B");
        new PdaPositionCapacityAssembler(capacity).fill("warehouse", List.of(position));
        var limits = position.getLimits().stream().collect(Collectors.toMap(PdaLimit::getDimension, Function.identity()));
        assertEquals(BigDecimal.valueOf(40), limits.get("QUANTITY").getRemaining());
        assertEquals(BigDecimal.ZERO, limits.get("PALLET").getRemaining());
        assertNull(limits.get("AREA").getRemaining());
    }

    private BinOccupancy content(String pallet, boolean planned, int qty) {
        var row = new BinOccupancy();
        row.setWareBinId("B");
        row.setPlanned(planned);
        row.setPalletNo(pallet);
        row.setQty(BigDecimal.valueOf(qty));
        return row;
    }
}
