package com.joeableframework.ecwms.modules.pda.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.FrozenCreateParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.FrozenPageQuery;
import com.joeableframework.ecwms.modules.locner.domain.dto.result.FrozenDetail;
import com.joeableframework.ecwms.modules.locner.facade.ILocnerFrozenFacade;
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
@RequestMapping("/pda/frozen")
@RequiredArgsConstructor
public class PdaFrozenController {

    private final ILocnerFrozenFacade locnerFrozenFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:Pda:Frozen:Page")
    public R<PageResult<FrozenDetail>> doPageGrid(@Valid @ModelAttribute FrozenPageQuery query) {
        return locnerFrozenFacade.doPageGrid(query);
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Ecwms:Pda:Frozen:GetById")
    public R<FrozenDetail> doGetById(
            @RequestParam("warehouseId") @NotBlank @Size(max = 32) String warehouseId,
            @RequestParam("locnerFrozenId") @NotBlank @Size(max = 32) String locnerFrozenId) {
        return locnerFrozenFacade.doGetById(warehouseId, locnerFrozenId);
    }

    @PostMapping("/freeze")
    @HasPermission("Ecwms:Pda:Frozen:Freeze")
    @SysLog(value = "冻结库存", module = "手持库存冻结")
    public R<String> doFreeze(@Valid @RequestBody FrozenCreateParam param) {
        return locnerFrozenFacade.doFreeze(param);
    }
}
