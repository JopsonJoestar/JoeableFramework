package com.joeableframework.ecwms.modules.pda.controller;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaHit;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaPosition;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaProduct;
import com.joeableframework.ecwms.modules.pda.facade.IPdaQueryFacade;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRow;
import com.joeableframework.security.annotation.HasPermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/pda/query")
@RequiredArgsConstructor
public class PdaQueryController {

    private final IPdaQueryFacade queryFacade;

    @GetMapping("/scan")
    @HasPermission("Ecwms:Pda:Query:Scan")
    public R<List<PdaHit>> doScan(@RequestParam("warehouseId") String warehouseId,
                                  @RequestParam("keyword") String keyword) {
        return queryFacade.doScan(warehouseId, keyword);
    }

    @GetMapping("/stock")
    @HasPermission("Ecwms:Pda:Query:Stock")
    public R<PageResult<StockRow>> doStock(@Valid @ModelAttribute StockPageQuery query) {
        return queryFacade.doStock(query);
    }

    @GetMapping("/sku")
    @HasPermission("Ecwms:Pda:Query:Sku")
    public R<PageResult<PdaProduct>> doSku(@Valid @ModelAttribute StockPageQuery query) {
        return queryFacade.doSku(query);
    }

    @GetMapping("/bin")
    @HasPermission("Ecwms:Pda:Query:Bin")
    public R<PageResult<PdaPosition>> doBin(@Valid @ModelAttribute StockPageQuery query) {
        return queryFacade.doBin(query);
    }

    @GetMapping("/pallet")
    @HasPermission("Ecwms:Pda:Query:Pallet")
    public R<PageResult<StockRow>> doPallet(@Valid @ModelAttribute StockPageQuery query) {
        return queryFacade.doPallet(query);
    }
}
