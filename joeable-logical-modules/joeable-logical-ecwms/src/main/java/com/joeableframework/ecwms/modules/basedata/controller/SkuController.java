package com.joeableframework.ecwms.modules.basedata.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuBarcodeQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuDeleteParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuDetail;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuRow;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuScanResult;
import com.joeableframework.ecwms.modules.basedata.facade.ISkuFacade;
import com.joeableframework.security.annotation.HasPermission;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/basedata/sku")
@RequiredArgsConstructor
public class SkuController {

    private final ISkuFacade skuFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:BaseData:Sku:Page")
    public R<PageResult<SkuRow>> doPageGrid(@Valid @ModelAttribute SkuPageQuery query) {
        return skuFacade.doPageGrid(query);
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Ecwms:BaseData:Sku:GetById")
    public R<SkuDetail> doGetById(@RequestParam("skuId") @NotBlank @Size(max = 32) String skuId) {
        return skuFacade.doGetById(skuId);
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Ecwms:BaseData:Sku:Create")
    @SysLog(value = "新增商品", module = "商品管理")
    public R<String> doCreate(@Valid @RequestBody SkuCreateParam param) {
        return skuFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @HasPermission("Ecwms:BaseData:Sku:UpdateById")
    @SysLog(value = "修改商品", module = "商品管理")
    public R<String> doUpdateById(@Valid @RequestBody SkuUpdateParam param) {
        return skuFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.ENABLED)
    @HasPermission("Ecwms:BaseData:Sku:Enabled")
    @SysLog(value = "启停商品", module = "商品管理")
    public R<Boolean> doEnabledById(@Valid @RequestBody SkuEnabledParam param) {
        return skuFacade.doEnabledById(param);
    }

    @PostMapping(RequestPathConstant.DELETE_BY_ID)
    @HasPermission("Ecwms:BaseData:Sku:DeleteById")
    @SysLog(value = "删除商品", module = "商品管理")
    public R<Void> doDeleteById(@Valid @RequestBody SkuDeleteParam param) {
        return skuFacade.doDeleteById(param);
    }

    @GetMapping("/get-by-barcode")
    @HasPermission("Ecwms:BaseData:Sku:GetByBarcode")
    public R<SkuScanResult> doGetByBarcode(@Valid @ModelAttribute SkuBarcodeQuery query) {
        return skuFacade.doGetByBarcode(query);
    }

    @GetMapping("/options")
    @HasPermission("Ecwms:BaseData:Sku:Options")
    public R<PageResult<BaseOption>> doOptions(@Valid @ModelAttribute BaseOptionQuery query) {
        return skuFacade.doOptions(query);
    }
}
