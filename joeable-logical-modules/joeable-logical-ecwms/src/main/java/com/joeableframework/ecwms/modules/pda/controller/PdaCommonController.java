package com.joeableframework.ecwms.modules.pda.controller;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaPosition;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaWarehouse;
import com.joeableframework.ecwms.modules.pda.facade.IPdaLocinFacade;
import com.joeableframework.ecwms.modules.pda.facade.IPdaQueryFacade;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRow;
import com.joeableframework.security.annotation.HasPermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/pda/common")
@RequiredArgsConstructor
public class PdaCommonController {

    private final IPdaQueryFacade queryFacade;
    private final IPdaLocinFacade locinFacade;

    @GetMapping("/warehouses")
    @HasPermission("Ecwms:Pda:Common:Warehouses")
    public R<List<PdaWarehouse>> doWarehouses() {
        return locinFacade.doWarehouses();
    }

    @GetMapping("/stock")
    @HasPermission("Ecwms:Pda:Common:Stock")
    public R<PageResult<StockRow>> doStock(@Valid @ModelAttribute StockPageQuery query) {
        return queryFacade.doWorkStock(query);
    }

    @GetMapping("/bin")
    @HasPermission("Ecwms:Pda:Common:Bin")
    public R<PageResult<PdaPosition>> doBin(@Valid @ModelAttribute StockPageQuery query) {
        return queryFacade.doWorkBin(query);
    }
}
