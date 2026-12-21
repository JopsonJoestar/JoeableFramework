package com.joeableframework.ecwms.modules.cost.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.RentPageQuery;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.RentPreviewParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.RentRow;
import com.joeableframework.ecwms.modules.cost.facade.IRentFacade;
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

import java.util.List;

@RestController
@RequestMapping("/cost/rent")
@RequiredArgsConstructor
public class RentController {

    private final IRentFacade rentFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:Cost:Rent:Page")
    public R<PageResult<RentRow>> doPageGrid(@Valid @ModelAttribute RentPageQuery query) {
        return R.ok(rentFacade.doPageGrid(query));
    }

    @GetMapping("/detail")
    @HasPermission("Ecwms:Cost:Rent:Detail")
    public R<RentRow> doDetail(@RequestParam("costRentDayId") @NotBlank @Size(max = 32) String costRentDayId) {
        return R.ok(rentFacade.doDetail(costRentDayId));
    }

    @PostMapping("/preview")
    @HasPermission("Ecwms:Cost:Rent:Preview")
    public R<List<RentRow>> doPreview(@Valid @RequestBody RentPreviewParam param) {
        return R.ok(rentFacade.doPreview(param));
    }

    @PostMapping("/recalculate")
    @HasPermission("Ecwms:Cost:Rent:Recalculate")
    @SysLog(value = "重算仓租差异", module = "费用管理")
    public R<List<RentRow>> doRecalculate(@Valid @RequestBody RentPreviewParam param) {
        return R.ok(rentFacade.doRecalculate(param));
    }
}
