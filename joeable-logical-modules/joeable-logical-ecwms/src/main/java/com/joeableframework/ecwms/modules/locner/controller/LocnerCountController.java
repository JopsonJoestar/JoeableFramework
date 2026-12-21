package com.joeableframework.ecwms.modules.locner.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.CountActionParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.CountRecordParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.CountRecountParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.CountSettleParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.LocnerCountCreateParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.LocnerCountPageQuery;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.LocnerCountUpdateParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.result.CountOption;
import com.joeableframework.ecwms.modules.locner.domain.dto.result.LocnerCountDetail;
import com.joeableframework.ecwms.modules.locner.facade.ILocnerCountFacade;
import com.joeableframework.security.annotation.HasPermission;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/locner/count")
@RequiredArgsConstructor
public class LocnerCountController {

    private final ILocnerCountFacade locnerCountFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:Locner:Count:Page")
    public R<PageResult<LocnerCountDetail>> doPageGrid(@Valid @ModelAttribute LocnerCountPageQuery query) {
        return locnerCountFacade.doPageGrid(query);
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Ecwms:Locner:Count:GetById")
    public R<LocnerCountDetail> doGetById(
            @RequestParam("locnerCountId") @NotBlank @Size(max = 32) String locnerCountId,
            @RequestParam(value = "barcode", required = false) @Size(max = 100) String barcode) {
        return locnerCountFacade.doGetById(locnerCountId, barcode);
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Ecwms:Locner:Count:Create")
    @SysLog(value = "新增盘点单", module = "库存盘点")
    public R<String> doCreate(@Valid @RequestBody LocnerCountCreateParam param) {
        return locnerCountFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @HasPermission("Ecwms:Locner:Count:UpdateById")
    @SysLog(value = "修改盘点单", module = "库存盘点")
    public R<String> doUpdateById(@Valid @RequestBody LocnerCountUpdateParam param) {
        return locnerCountFacade.doUpdateById(param);
    }

    @PostMapping("/plan")
    @HasPermission("Ecwms:Locner:Count:Plan")
    @SysLog(value = "生成盘点计划", module = "库存盘点")
    public R<Void> doPlan(@Valid @RequestBody CountActionParam param) {
        return locnerCountFacade.doPlan(param);
    }

    @PostMapping("/claim")
    @HasPermission("Ecwms:Locner:Count:Claim")
    @SysLog(value = "领取盘点任务", module = "库存盘点")
    public R<LocnerCountDetail> doClaim(@Valid @RequestBody CountActionParam param) {
        return locnerCountFacade.doClaim(param);
    }

    @PostMapping("/record")
    @HasPermission("Ecwms:Locner:Count:Record")
    @SysLog(value = "录入盘点结果", module = "库存盘点")
    public R<LocnerCountDetail> doRecord(@Valid @RequestBody CountRecordParam param) {
        return locnerCountFacade.doRecord(param);
    }

    @PostMapping("/recount")
    @HasPermission("Ecwms:Locner:Count:Recount")
    @SysLog(value = "安排复盘", module = "库存盘点")
    public R<LocnerCountDetail> doRecount(@Valid @RequestBody CountRecountParam param) {
        return locnerCountFacade.doRecount(param);
    }

    @PostMapping("/settle")
    @HasPermission("Ecwms:Locner:Count:Settle")
    @SysLog(value = "审核盘点差异", module = "库存盘点")
    public R<LocnerCountDetail> doSettle(@Valid @RequestBody CountSettleParam param) {
        return locnerCountFacade.doSettle(param);
    }

    @PostMapping("/cancel")
    @HasPermission("Ecwms:Locner:Count:Cancel")
    @SysLog(value = "取消盘点", module = "库存盘点")
    public R<Void> doCancel(@Valid @RequestBody CountActionParam param) {
        return locnerCountFacade.doCancel(param);
    }

    @GetMapping("/options")
    @HasPermission("Ecwms:Locner:Count:Options")
    public R<List<CountOption>> doOptions(
            @RequestParam("locnerCountId") @NotBlank @Size(max = 32) String locnerCountId,
            @RequestParam(value = "barcode", required = false) @Size(max = 100) String barcode) {
        return locnerCountFacade.doOptions(locnerCountId, barcode);
    }
}
