package com.joeableframework.admin.basedata;

import com.joeableframework.admin.common.enums.SysDictColorEnum;
import com.joeableframework.admin.common.enums.SysOrgTypeEnum;
import com.joeableframework.admin.modules.basedata.controller.SysDictItemController;
import com.joeableframework.admin.modules.basedata.convert.SysDictConvert;
import com.joeableframework.admin.modules.basedata.convert.SysDictItemConvert;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictCreateParam;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictEnabledParam;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictItemCreateParam;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictItemUpdateParam;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictOptionsParam;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictPageQuery;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictUpdateParam;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysDictOption;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysDictRow;
import com.joeableframework.admin.modules.basedata.domain.entity.SysDict;
import com.joeableframework.admin.modules.basedata.domain.entity.SysDictItem;
import com.joeableframework.admin.modules.basedata.facade.impl.SysDictFacade;
import com.joeableframework.admin.modules.basedata.facade.impl.SysDictItemFacade;
import com.joeableframework.admin.modules.basedata.facade.support.SysDictEnumRegistry;
import com.joeableframework.admin.modules.basedata.service.ISysDictItemService;
import com.joeableframework.admin.modules.basedata.service.ISysDictService;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.core.handler.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.MediaType;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class SysDictFacadeTest {

    private static final SysDictEnumRegistry REGISTRY = new SysDictEnumRegistry();
    private final ISysDictService sysDictService = mock(ISysDictService.class);
    private final ISysDictItemService sysDictItemService = mock(ISysDictItemService.class);
    private final SysDictConvert sysDictConvert = Mappers.getMapper(SysDictConvert.class);
    private final SysDictItemConvert sysDictItemConvert = Mappers.getMapper(SysDictItemConvert.class);
    private final SysDictFacade sysDictFacade = new SysDictFacade(sysDictService, sysDictItemService,
            sysDictConvert, sysDictItemConvert, REGISTRY);
    private final SysDictItemFacade sysDictItemFacade = new SysDictItemFacade(sysDictService,
            sysDictItemService, sysDictItemConvert);

    @Test
    void pagesDictionariesInServiceOrderWithoutLoadingItems() {
        var query = new SysDictPageQuery();
        var transport = new SysDict();
        transport.setSysDictId("transport");
        transport.setEnabled(false);
        transport.setRemark("运输方式");
        var orgType = sysDictConvert.toEntity("SYS_ORG_TYPE", "组织类型", 0);
        orgType.setSysDictId("org");
        when(sysDictService.listPage(query)).thenReturn(new PageResult<>(List.of(transport, orgType), 12));

        var page = sysDictFacade.doPageGrid(query).getData();

        assertThat(page.getTotal()).isEqualTo(12L);
        assertThat(page.getItems()).extracting(SysDictRow::getSysDictId).containsExactly("transport", "org");
        assertThat(page.getItems().getFirst().getRemark()).isEqualTo("运输方式");
        assertThat(page.getItems().getFirst().getEnabled()).isFalse();
        assertThat(page.getItems().getLast().getFixed()).isTrue();
        verifyNoInteractions(sysDictItemService);
    }

    @Test
    void preservesTotalForEmptyPageWithoutLoadingItems() {
        var query = new SysDictPageQuery();
        when(sysDictService.listPage(query)).thenReturn(new PageResult<>(List.of(), 12));

        var page = sysDictFacade.doPageGrid(query).getData();

        assertThat(page.getItems()).isEmpty();
        assertThat(page.getTotal()).isEqualTo(12L);
        verifyNoInteractions(sysDictItemService);
    }

    @Test
    void discoversOnlyAnnotatedEnumsAndServesDefaultsBeforeSync() {
        assertThat(REGISTRY.getConflicts()).isEmpty();
        assertThat(REGISTRY.getDefinitions()).containsOnlyKeys("SYS_ORG_TYPE", "DATA_SCOPE",
                "SYS_RES_TYPE", "IMPORT_STATUS", "SYS_DICT_COLOR", "REPORT_DATA_TYPE");
        var param = new SysDictOptionsParam();
        param.setDictCodes(List.of("SYS_ORG_TYPE", "DATA_SCOPE", "SYS_ORG_TYPE", "sys_org_type", "SYS_DICT_COLOR",
                "IMPORT_STATUS"));
        var options = sysDictFacade.doListOptions(param).getData();
        assertThat(options).hasSize(5);
        assertThat(options.get("IMPORT_STATUS")).containsExactly(
                new SysDictOption("CREATE", "新增", "green", true),
                new SysDictOption("UPDATE", "更新", "blue", true),
                new SysDictOption("SKIP", "跳过", null, true),
                new SysDictOption("CONFLICT", "冲突", "red", true),
                new SysDictOption("RESTRICTED", "受限", "orange", true));
        assertThat(options.get("SYS_DICT_COLOR")).extracting(SysDictOption::getCode)
                .containsExactly("blue", "geekblue", "cyan", "green", "lime", "yellow", "gold", "orange",
                        "volcano", "red", "magenta", "purple");
        assertThat(options.get("SYS_DICT_COLOR")).allMatch(option -> option.getCode().equals(option.getColor()));
        assertThat(options.get("SYS_ORG_TYPE")).containsExactly(new SysDictOption("C", "公司", "blue", true),
                new SysDictOption("D", "部门", "cyan", true));
        assertThat(options.get("DATA_SCOPE")).extracting(SysDictOption::getCode).containsExactly("1", "2", "3", "9");
        assertThat(options.get("sys_org_type")).isEmpty();
        var create = new SysDictCreateParam();
        create.setSysDictCode("SYS_ORG_TYPE");
        assertThat(sysDictFacade.doCreate(create).getCode()).isEqualTo(4102);
        verify(sysDictService, never()).save(any());
    }

    @Test
    void syncFillsOnlyGapsPreservesEditsAndExcludesRemovedCodesFromOptions() {
        List<SysDict> dictionaries = new ArrayList<>();
        List<SysDictItem> items = new ArrayList<>();
        when(sysDictService.save(any())).thenAnswer(invocation -> {
            SysDict dict = invocation.getArgument(0);
            dict.setSysDictId("id-" + dict.getSysDictCode());
            return dictionaries.add(dict);
        });
        when(sysDictItemService.save(any())).thenAnswer(invocation -> items.add(invocation.getArgument(0)));
        var first = sysDictFacade.doSync().getData();
        assertThat(first.getCreatedDicts()).isEqualTo(6);
        assertThat(first.getCreatedItems()).isEqualTo(34);
        assertThat(dictionaries).allMatch(SysDict::getFixed);
        when(sysDictService.listForSync(any())).thenReturn(dictionaries);
        when(sysDictItemService.listBySysDictIds(any())).thenReturn(items);
        var again = sysDictFacade.doSync().getData();
        assertThat(again.getSkippedDicts()).isEqualTo(6);
        assertThat(again.getSkippedItems()).isEqualTo(34);
        assertThat(again.getCreatedItems()).isZero();

        SysDictItem company = items.stream().filter(i -> "C".equals(i.getSysDictItemCode())).findFirst().orElseThrow();
        company.setSysDictItemName("集团");
        company.setColor(null);
        company.setSortNo(99);
        items.stream().filter(i -> "D".equals(i.getSysDictItemCode())).findFirst().orElseThrow()
                .setSysDictItemCode("old");
        when(sysDictService.listBySysDictCodes(any())).thenReturn(dictionaries);
        var query = new SysDictOptionsParam();
        query.setDictCodes(List.of("SYS_ORG_TYPE"));
        assertThat(sysDictFacade.doListOptions(query).getData().get("SYS_ORG_TYPE"))
                .containsExactly(new SysDictOption("D", "部门", "cyan", true),
                        new SysDictOption("C", "集团", null, true));
        var result = sysDictFacade.doSync().getData();
        assertThat(result.getCreatedItems()).isOne();
        assertThat(result.getRemoved()).containsExactly("SYS_ORG_TYPE/old");
        assertThat(company.getSysDictItemName()).isEqualTo("集团");
        assertThat(company.getSortNo()).isEqualTo(99);
        assertThat(company.getColor()).isNull();
    }

    @Test
    void distinguishesManualCodeCollisionFromConcurrentSync() {
        var cause = new SQLException("Duplicate entry 'CARRIER-0' for key 'uk_sys_dict_code_deleted'", "23000", 1062);
        when(sysDictService.save(any())).thenThrow(new DuplicateKeyException("insert", cause));
        var create = new SysDictCreateParam();
        create.setSysDictCode("CARRIER");
        var error = assertThrows(BusinessException.class, () -> sysDictFacade.doCreate(create));
        assertThat(error.getCode()).isEqualTo(4102);
        assertThat(error.getMessage()).isEqualTo("字典编码已存在或已由枚举定义");
        assertThat(assertThrows(BusinessException.class, sysDictFacade::doSync).getCode()).isEqualTo(4109);
        verify(sysDictItemService, never()).save(any());
    }

    @Test
    void abortsSyncOnConcurrentItemInsert() {
        when(sysDictService.save(any())).thenReturn(true);
        var cause = new SQLException("Duplicate entry 'data' for key 'sys_dict_item.uk_sys_dict_item_dict_code_deleted'",
                "23000", 1062);
        when(sysDictItemService.save(any())).thenReturn(true).thenThrow(new DuplicateKeyException("insert", cause));
        assertThat(assertThrows(BusinessException.class, sysDictFacade::doSync).getCode()).isEqualTo(4109);
    }

    @Test
    void refusesCustomDictCollisionBeforeWritingAndThrowsOnPartialWriteFailure() {
        var create = new SysDictCreateParam();
        create.setSysDictCode("DATA_SCOPE");
        when(sysDictService.listForSync(any())).thenReturn(List.of(sysDictConvert.toEntity(create)));
        var conflict = sysDictFacade.doSync();
        assertThat(conflict.getCode()).isEqualTo(ResultCode.CONFIGURATION_ERROR.getCode());
        assertThat(conflict.getData().getConflicts()).containsExactly("自定义字典占用内置字典编码：DATA_SCOPE");
        verify(sysDictService, never()).save(any());

        when(sysDictService.listForSync(any())).thenReturn(List.of());
        when(sysDictService.save(any())).thenReturn(true);
        when(sysDictItemService.save(any())).thenReturn(true, false);
        assertThat(assertThrows(BusinessException.class, sysDictFacade::doSync).getResultCode())
                .isEqualTo(ResultCode.DATA_WRITE_FAILED);
    }

    @Test
    void ambiguousDefinitionsAreReservedButNeverOfferedAsChoices() {
        var registry = mock(SysDictEnumRegistry.class);
        when(registry.getConflicts()).thenReturn(List.of("重复的内置字典编码：DUP"));
        when(registry.getConflictingCodes()).thenReturn(Set.of("DUP"));
        var facade = new SysDictFacade(sysDictService, sysDictItemService, sysDictConvert, sysDictItemConvert, registry);
        var param = new SysDictCreateParam();
        param.setSysDictCode("DUP");
        assertThat(facade.doCreate(param).getCode()).isEqualTo(4102);
        var query = new SysDictOptionsParam();
        query.setDictCodes(List.of("DUP"));
        assertThat(facade.doListOptions(query).getData().get("DUP")).isEmpty();
        var conflict = facade.doSync();
        assertThat(conflict.getCode()).isEqualTo(5104);
        assertThat(conflict.getData().getConflicts()).containsExactly("重复的内置字典编码：DUP");
        verify(sysDictService, never()).save(any());
    }

    @Test
    void builtInDictAllowsRenamingButProtectsItsSourceAndMembership() {
        var dict = sysDictConvert.toEntity("SYS_ORG_TYPE", "组织类型", 0);
        dict.setSysDictId("dict");
        when(sysDictService.getOptById("dict")).thenReturn(Optional.of(dict));
        when(sysDictService.updateById(dict)).thenReturn(true);
        var update = new SysDictUpdateParam();
        update.setSysDictId("dict");
        update.setSysDictName("组织类别");
        update.setSortNo(10);
        assertThat(sysDictFacade.doUpdateById(update).getCode()).isZero();
        assertThat(dict.getSysDictName()).isEqualTo("组织类别");
        assertThat(sysDictConvert.toRow(dict).getFixed()).isTrue();

        var toggle = new SysDictEnabledParam();
        toggle.setSysDictId("dict");
        toggle.setEnabled(false);
        var disabled = sysDictFacade.doEnabledById(toggle);
        assertThat(disabled.getCode()).isEqualTo(4107);
        assertThat(disabled.getMessage()).isEqualTo("内置字典不能启停");
        var deleted = sysDictFacade.doDeleteById("dict");
        assertThat(deleted.getCode()).isEqualTo(4107);
        assertThat(deleted.getMessage()).isEqualTo("内置字典不能删除");

        var create = new SysDictItemCreateParam();
        create.setSysDictId("dict");
        create.setSysDictItemCode("C");
        var created = sysDictItemFacade.doCreate(create);
        assertThat(created.getCode()).isEqualTo(4107);
        assertThat(created.getMessage()).isEqualTo("内置字典只能通过同步新增明细");
        when(sysDictItemService.getOptById("item")).thenReturn(Optional.of(sysDictItemConvert.toEntity(create)));
        var change = new SysDictItemUpdateParam();
        change.setSysDictItemId("item");
        change.setSysDictItemCode("D");
        var recode = assertThrows(BusinessException.class, () -> sysDictItemFacade.doUpdateById(change));
        assertThat(recode.getCode()).isEqualTo(4107);
        assertThat(recode.getMessage()).isEqualTo("内置字典明细不能修改编码、启停或删除");
        assertThat(assertThrows(BusinessException.class, () -> sysDictItemFacade.doDeleteById("item")).getCode())
                .isEqualTo(4107);
    }

    @Test
    void colorDictionaryAllowsLabelsAndOrderButProtectsTheColorAndCode() {
        SysDict dict = sysDictConvert.toEntity(SysDictColorEnum.DICT_CODE, "字典颜色", 0);
        dict.setSysDictId("palette");
        SysDictItem item = sysDictItemConvert.toEntity("palette", SysDictColorEnum.BLUE, 10);
        item.setSysDictItemId("item");
        when(sysDictService.getOptById("palette")).thenReturn(Optional.of(dict));
        when(sysDictItemService.getOptById("item")).thenReturn(Optional.of(item));
        when(sysDictItemService.updateById(item)).thenReturn(true);
        var change = new SysDictItemUpdateParam();
        change.setSysDictItemId("item");
        change.setSysDictItemCode("blue");
        change.setSysDictItemName("海蓝");
        change.setColor("blue");
        change.setSortNo(80);
        change.setRemark("常用");
        assertThat(sysDictItemFacade.doUpdateById(change).getCode()).isZero();
        assertThat(item.getSysDictItemName()).isEqualTo("海蓝");
        assertThat(item.getSortNo()).isEqualTo(80);
        assertThat(item.getRemark()).isEqualTo("常用");
        change.setColor("#cc0000");
        assertThat(sysDictItemFacade.doUpdateById(change).getCode()).isEqualTo(4107);
        change.setColor(null);
        assertThat(sysDictItemFacade.doUpdateById(change).getCode()).isEqualTo(4107);
        change.setSysDictItemCode("red");
        assertThat(assertThrows(BusinessException.class, () -> sysDictItemFacade.doUpdateById(change)).getCode())
                .isEqualTo(4107);
        verify(sysDictItemService).updateById(item);
        assertThat(item.getColor()).isEqualTo("blue");
    }

    @Test
    void validatesColorsAtBothHttpBoundariesAndAllowsRestoringDefault() throws Exception {
        var mvc = standaloneSetup(new SysDictItemController(sysDictItemFacade))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        String create = "/basedata/sys-dict-item/create";
        String update = "/basedata/sys-dict-item/update-by-id";
        String body = """
                {"%s":"id","sysDictItemCode":"C","sysDictItemName":"公司","sortNo":1,"color":%s}
                """;
        for (String invalid : List.of("#FFF", "#11223344", "#11223z", "rgb(1,2,3)", "BLUE", "unknown", "", " red")) {
            for (String url : List.of(create, update)) {
                String id = url.equals(create) ? "sysDictId" : "sysDictItemId";
                mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON)
                                .content(body.formatted(id, "\"" + invalid + "\"")))
                        .andExpect(jsonPath("$.code").value(4000))
                        .andExpect(jsonPath("$.data.errors[0].field").value("color"));
            }
        }
        var dict = sysDictConvert.toEntity("SYS_ORG_TYPE", "组织类型", 0);
        var item = sysDictItemConvert.toEntity("dict", SysOrgTypeEnum.COMPANY, 10);
        item.setSysDictItemId("id");
        when(sysDictItemService.getOptById("id")).thenReturn(Optional.of(item));
        when(sysDictService.getOptById("dict")).thenReturn(Optional.of(dict));
        when(sysDictItemService.updateById(item)).thenReturn(true);
        for (String value : new String[]{"volcano", "#1677FF", "#ff6600", null}) {
            mvc.perform(post(update).contentType(MediaType.APPLICATION_JSON)
                            .content(body.formatted("sysDictItemId", value == null ? "null" : "\"" + value + "\"")))
                    .andExpect(jsonPath("$.code").value(0));
            assertThat(item.getColor()).isEqualTo(value);
        }
    }

    @Test
    void customDictCanBeDisabledAndDeletedWhenEmpty() {
        var create = new SysDictCreateParam();
        create.setSysDictCode("TRANSPORT_TYPE");
        create.setSysDictName("运输方式");
        var dict = sysDictConvert.toEntity(create);
        dict.setSysDictId("dict");
        assertThat(sysDictConvert.toRow(dict).getFixed()).isFalse();
        when(sysDictService.getOptById("dict")).thenReturn(Optional.of(dict));
        when(sysDictService.updateEnabledById(dict, false)).thenReturn(true);
        when(sysDictService.deleteById("dict")).thenReturn(true);

        var toggle = new SysDictEnabledParam();
        toggle.setSysDictId("dict");
        toggle.setEnabled(false);
        var disabled = sysDictFacade.doEnabledById(toggle);
        assertThat(disabled.getCode()).isZero();
        assertThat(disabled.getData()).isFalse();
        assertThat(sysDictFacade.doDeleteById("dict").getCode()).isZero();
    }

    @Test
    void customDictRecodeUpdatesTheOriginalRowAndDisabledParentPreventsSelection() {
        var create = new SysDictCreateParam();
        create.setSysDictCode("MODE");
        create.setEnabled(false);
        SysDict dict = sysDictConvert.toEntity(create);
        dict.setSysDictId("dict");
        when(sysDictService.getOptById("dict")).thenReturn(Optional.of(dict));
        SysDictItem item = new SysDictItem();
        item.setSysDictId("dict");
        item.setSysDictItemId("item");
        item.setEnabled(true);
        item.setSysDictItemCode("001");
        when(sysDictItemService.getOptById("item")).thenReturn(Optional.of(item));
        when(sysDictItemService.updateById(item)).thenReturn(true);
        var change = new SysDictItemUpdateParam();
        change.setSysDictItemId("item");
        change.setSysDictItemName("空运");
        change.setSysDictItemCode("01");
        assertThat(sysDictItemFacade.doUpdateById(change).getData()).isEqualTo("item");
        verify(sysDictItemService, never()).save(any());
        when(sysDictService.listBySysDictCodes(any())).thenReturn(List.of(dict));
        when(sysDictItemService.listBySysDictIds(any())).thenReturn(List.of(item));
        var query = new SysDictOptionsParam();
        query.setDictCodes(List.of("MODE"));
        assertThat(sysDictFacade.doListOptions(query).getData().get("MODE"))
                .containsExactly(new SysDictOption("01", "空运", null, false));
        when(sysDictItemService.existsBySysDictId("dict")).thenReturn(true);
        assertThat(sysDictFacade.doDeleteById("dict").getCode()).isEqualTo(4104);
    }
}
