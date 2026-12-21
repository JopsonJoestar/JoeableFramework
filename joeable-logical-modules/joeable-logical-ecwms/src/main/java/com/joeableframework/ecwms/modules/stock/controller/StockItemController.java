package com.joeableframework.ecwms.modules.stock.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRow;
import com.joeableframework.ecwms.modules.stock.facade.IStockItemFacade;
import com.joeableframework.security.annotation.HasPermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/stock/item")
@RequiredArgsConstructor
public class StockItemController {

    private final IStockItemFacade stockItemFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:Stock:Item:Page")
    public R<PageResult<StockRow>> doPageGrid(@Valid @ModelAttribute StockPageQuery query) {
        return stockItemFacade.doPageGrid(query);
    }

    @GetMapping("/details")
    @HasPermission("Ecwms:Stock:Item:Details")
    public R<PageResult<StockRow>> doDetails(@Valid @ModelAttribute StockPageQuery query) {
        return stockItemFacade.doDetails(query);
    }

    @GetMapping("/totals")
    @HasPermission("Ecwms:Stock:Item:Totals")
    public R<List<StockRow>> doTotals(@Valid @ModelAttribute StockPageQuery query) {
        return stockItemFacade.doTotals(query);
    }
}
