package com.joeableframework.website.ecwms;

import com.joeableframework.admin.modules.basedata.controller.SysDictController;
import com.joeableframework.admin.modules.basedata.convert.SysDictConvert;
import com.joeableframework.admin.modules.basedata.convert.SysDictItemConvert;
import com.joeableframework.admin.modules.basedata.domain.entity.SysDict;
import com.joeableframework.admin.modules.basedata.domain.entity.SysDictItem;
import com.joeableframework.admin.modules.basedata.facade.impl.SysDictFacade;
import com.joeableframework.admin.modules.basedata.facade.support.SysDictEnumRegistry;
import com.joeableframework.admin.modules.basedata.service.ISysDictItemService;
import com.joeableframework.admin.modules.basedata.service.ISysDictService;
import com.joeableframework.core.handler.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.http.MediaType;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class EcwmsDictionaryTest {

    private static final SysDictEnumRegistry REGISTRY = new SysDictEnumRegistry();
    private final ISysDictService dictionaries = mock(ISysDictService.class);
    private final ISysDictItemService items = mock(ISysDictItemService.class);
    private final SysDictFacade facade = new SysDictFacade(dictionaries, items, Mappers.getMapper(SysDictConvert.class),
            Mappers.getMapper(SysDictItemConvert.class), REGISTRY);

    @Test
    void optionsUseNativeCodesBeforeAndAfterSyncWhileManagementKeepsTextKeys() throws Exception {
        var mvc = standaloneSetup(new SysDictController(facade)).setControllerAdvice(new GlobalExceptionHandler()).build();
        String request = """
                {"dictCodes":["LOCOUT_STATUS","GENDER","COST_DIRECTION","UNIT_TYPE","DATA_SCOPE"]}
                """;
        mvc.perform(post("/basedata/sys-dict/options").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.LOCOUT_STATUS[0].code").value(-100))
                .andExpect(jsonPath("$.data.LOCOUT_STATUS[1].code").value(0))
                .andExpect(jsonPath("$.data.LOCOUT_STATUS[10].code").isNumber())
                .andExpect(jsonPath("$.data.LOCOUT_STATUS[10].code").value(70))
                .andExpect(jsonPath("$.data.COST_DIRECTION[1].code").value(-1))
                .andExpect(jsonPath("$.data.GENDER[1].code").isString())
                .andExpect(jsonPath("$.data.UNIT_TYPE[1].code").value("W"));

        var stored = new ArrayList<SysDict>();
        var details = new ArrayList<SysDictItem>();
        when(dictionaries.save(any())).thenAnswer(call -> {
            SysDict dict = call.getArgument(0);
            dict.setSysDictId("id-" + dict.getSysDictCode());
            return stored.add(dict);
        });
        when(items.save(any())).thenAnswer(call -> details.add(call.getArgument(0)));
        var first = facade.doSync().getData();
        assertThat(first.getCreatedDicts()).isEqualTo(REGISTRY.getDefinitions().size());
        assertThat(first.getCreatedItems()).isEqualTo(details.size());
        var loaded = details.stream().filter(item -> "id-LOCOUT_STATUS".equals(item.getSysDictId())
                && "70".equals(item.getSysDictItemCode())).findFirst().orElseThrow();
        loaded.setSortNo(1);
        loaded.setSysDictItemName("已装车");
        loaded.setColor("green");
        when(dictionaries.listForSync(any())).thenReturn(stored);
        when(dictionaries.listBySysDictCodes(any())).thenReturn(stored);
        when(items.listBySysDictIds(any())).thenReturn(details);
        var again = facade.doSync().getData();
        assertThat(again.getCreatedDicts()).isZero();
        assertThat(again.getCreatedItems()).isZero();
        assertThat(again.getSkippedItems()).isEqualTo(first.getCreatedItems());
        assertThat(again.getRemoved()).isEmpty();
        mvc.perform(post("/basedata/sys-dict/options").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.LOCOUT_STATUS[0].code").isNumber())
                .andExpect(jsonPath("$.data.LOCOUT_STATUS[0].code").value(70))
                .andExpect(jsonPath("$.data.LOCOUT_STATUS[0].label").value("已装车"))
                .andExpect(jsonPath("$.data.LOCOUT_STATUS[0].color").value("green"))
                .andExpect(jsonPath("$.data.COST_DIRECTION[1].code").isNumber())
                .andExpect(jsonPath("$.data.GENDER[1].code").isString())
                .andExpect(jsonPath("$.data.GENDER[1].code").value("1"))
                .andExpect(jsonPath("$.data.DATA_SCOPE[0].code").isString());
    }

    @Test
    void conflictingCustomDictionaryStopsTheWholeSync() {
        var custom = new SysDict();
        custom.setSysDictCode("LOCOUT_STATUS");
        custom.setFixed(false);
        when(dictionaries.listForSync(any())).thenReturn(List.of(custom));

        var result = facade.doSync();

        assertThat(result.getData().getConflicts()).containsExactly("自定义字典占用内置字典编码：LOCOUT_STATUS");
        verify(dictionaries, never()).save(any());
        verifyNoInteractions(items);
    }
}
