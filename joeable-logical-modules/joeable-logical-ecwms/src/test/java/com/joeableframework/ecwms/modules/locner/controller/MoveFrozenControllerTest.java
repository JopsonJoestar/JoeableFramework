package com.joeableframework.ecwms.modules.locner.controller;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.handler.GlobalExceptionHandler;
import com.joeableframework.ecwms.modules.locner.facade.ILocnerFrozenFacade;
import com.joeableframework.ecwms.modules.locner.facade.ILocnerMoveFacade;
import com.joeableframework.ecwms.modules.pda.controller.PdaFrozenController;
import com.joeableframework.ecwms.modules.pda.controller.PdaMoveController;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class MoveFrozenControllerTest {

    private final ILocnerMoveFacade moves = mock(ILocnerMoveFacade.class);
    private final ILocnerFrozenFacade freezes = mock(ILocnerFrozenFacade.class);
    private final MockMvc mvc = standaloneSetup(new LocnerMoveController(moves), new PdaMoveController(moves),
            new LocnerFrozenController(freezes), new PdaFrozenController(freezes))
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @Test
    void webAndPdaShareTheSameDocumentAndStockExecutionContracts() throws Exception {
        when(moves.doExecute(any())).thenReturn(R.ok("MV-1"));
        when(freezes.doFreeze(any())).thenReturn(R.ok("FR-1"));
        for (var prefix : List.of("/locner", "/pda")) {
            mvc.perform(post(prefix + "/move/execute").contentType(MediaType.APPLICATION_JSON).content("""
                    {"warehouseId":"wh","locnerMoveId":"mv","version":2,"eventKey":"execute",
                     "items":[{"locnerMoveItemId":"item","targetWareBinId":"target","moveQty":"0.000001"}]}
                    """)).andExpect(jsonPath("$.data").value("MV-1"));
            mvc.perform(post(prefix + "/frozen/freeze").contentType(MediaType.APPLICATION_JSON).content("""
                    {"warehouseId":"wh","locnerFrozenType":"DAMAGE","remark":"外箱破损","eventKey":"freeze",
                     "items":[{"stockItemId":"stock","version":0,"frozenQty":"10.500001"}]}
                    """)).andExpect(jsonPath("$.data").value("FR-1"));
        }
        verify(moves, times(2)).doExecute(argThat(p -> "execute".equals(p.getEventKey())
                && p.getItems().getFirst().getMoveQty().toPlainString().equals("0.000001")));
        verify(freezes, times(2)).doFreeze(argThat(p -> p.getItems().getFirst().getVersion() == 0
                && "stock".equals(p.getItems().getFirst().getStockItemId())
                && p.getItems().getFirst().getFrozenQty().toPlainString().equals("10.500001")));
    }

    @Test
    void instantMovementIsSubmittedByPdaAndReleaseRequiresTheOriginalWebLine() throws Exception {
        when(moves.doInstant(any())).thenReturn(R.ok("MV-2"));
        when(freezes.doUnfreeze(any())).thenReturn(R.ok("FR-2"));
        mvc.perform(post("/pda/move/instant").contentType(MediaType.APPLICATION_JSON).content("""
                {"warehouseId":"wh","locnerMoveType":"MANUAL","eventKey":"instant",
                 "items":[{"stockItemId":"source","targetWareBinId":"target","targetPalletNo":"0001","version":0,"planQty":"3"}]}
                """)).andExpect(jsonPath("$.data").value("MV-2"));
        mvc.perform(post("/locner/frozen/unfreeze").contentType(MediaType.APPLICATION_JSON).content("""
                {"warehouseId":"wh","locnerFrozenId":"fr","reason":"复核完毕","version":1,"eventKey":"release",
                 "items":[{"locnerFrozenItemId":"original","unfrozenQty":"1"}]}
                """)).andExpect(jsonPath("$.data").value("FR-2"));
        verify(moves).doInstant(argThat(p -> "0001".equals(p.getItems().getFirst().getTargetPalletNo())));
        verify(freezes).doUnfreeze(argThat(p -> "original".equals(p.getItems().getFirst().getLocnerFrozenItemId())));
    }

    @Test
    void invalidQuantitiesMissingVersionsAndEmptyLinesStopBeforePosting() throws Exception {
        for (var prefix : List.of("/locner", "/pda")) {
            mvc.perform(post(prefix + "/move/execute").contentType(MediaType.APPLICATION_JSON).content("""
                    {"warehouseId":"wh","locnerMoveId":"mv","version":0,"eventKey":"execute",
                     "items":[{"locnerMoveItemId":"item","targetWareBinId":"target","moveQty":"0.0000001"}]}
                    """)).andExpect(jsonPath("$.code").value(4000));
            mvc.perform(post(prefix + "/frozen/freeze").contentType(MediaType.APPLICATION_JSON).content("""
                    {"warehouseId":"wh","locnerFrozenType":"DAMAGE","eventKey":"freeze","remark":"破损",
                     "items":[{"stockItemId":"source","frozenQty":"1"}]}
                    """)).andExpect(jsonPath("$.code").value(4000));
        }
        mvc.perform(post("/locner/frozen/unfreeze").contentType(MediaType.APPLICATION_JSON).content("""
                {"warehouseId":"wh","locnerFrozenId":"fr","reason":"复核完毕","version":1,"eventKey":"release","items":[]}
                """)).andExpect(jsonPath("$.code").value(4000));
        verifyNoInteractions(moves, freezes);
    }
}
