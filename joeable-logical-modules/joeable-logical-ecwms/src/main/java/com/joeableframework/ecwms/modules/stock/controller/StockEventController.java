package com.joeableframework.ecwms.modules.stock.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRow;
import com.joeableframework.ecwms.modules.stock.facade.IStockEventFacade;
import com.joeableframework.security.annotation.HasPermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/stock/event")
@RequiredArgsConstructor
public class StockEventController {

    private final IStockEventFacade stockEventFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:Stock:Event:Page")
    public R<PageResult<StockRow>> doPageGrid(@Valid @ModelAttribute StockPageQuery query) {
        return stockEventFacade.doPageGrid(query);
    }
}
