package com.joeableframework.ecwms.modules.stock.controller;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRestriction;
import com.joeableframework.ecwms.modules.stock.facade.IStockUsedFacade;
import com.joeableframework.security.annotation.HasPermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/stock/used")
@RequiredArgsConstructor
public class StockUsedController {

    private final IStockUsedFacade stockUsedFacade;

    @GetMapping("/page")
    @HasPermission("Ecwms:Stock:Used:Page")
    public R<List<StockRestriction>> doPageGrid(@Valid @ModelAttribute StockPageQuery query) {
        return stockUsedFacade.doPageGrid(query);
    }
}
