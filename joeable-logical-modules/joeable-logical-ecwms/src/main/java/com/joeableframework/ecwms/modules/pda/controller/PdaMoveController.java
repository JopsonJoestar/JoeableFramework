package com.joeableframework.ecwms.modules.pda.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MoveExecuteParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MoveInstantParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MovePageQuery;
import com.joeableframework.ecwms.modules.locner.domain.dto.result.MoveDetail;
import com.joeableframework.ecwms.modules.locner.facade.ILocnerMoveFacade;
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
@RequestMapping("/pda/move")
@RequiredArgsConstructor
public class PdaMoveController {

    private final ILocnerMoveFacade locnerMoveFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:Pda:Move:Page")
    public R<PageResult<MoveDetail>> doPageGrid(@Valid @ModelAttribute MovePageQuery query) {
        return locnerMoveFacade.doPageGrid(query);
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Ecwms:Pda:Move:GetById")
    public R<MoveDetail> doGetById(
            @RequestParam("warehouseId") @NotBlank @Size(max = 32) String warehouseId,
            @RequestParam("locnerMoveId") @NotBlank @Size(max = 32) String locnerMoveId) {
        return locnerMoveFacade.doGetById(warehouseId, locnerMoveId);
    }

    @PostMapping("/execute")
    @HasPermission("Ecwms:Pda:Move:Execute")
    @SysLog(value = "执行移仓", module = "手持库存移仓")
    public R<String> doExecute(@Valid @RequestBody MoveExecuteParam param) {
        return locnerMoveFacade.doExecute(param);
    }

    @PostMapping("/instant")
    @HasPermission("Ecwms:Pda:Move:Instant")
    @SysLog(value = "即时移仓", module = "手持库存移仓")
    public R<String> doInstant(@Valid @RequestBody MoveInstantParam param) {
        return locnerMoveFacade.doInstant(param);
    }
}
