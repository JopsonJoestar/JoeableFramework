package com.joeableframework.website.ecwms;

import com.joeableframework.admin.modules.basedata.convert.SysDictConvert;
import com.joeableframework.admin.modules.basedata.convert.SysDictItemConvert;
import com.joeableframework.admin.modules.basedata.dict.SysDictEnumRegistry;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictCreateParam;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictItemCreateParam;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictItemUpdateParam;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictOptionsParam;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysDictOption;
import com.joeableframework.admin.modules.basedata.domain.entity.SysDict;
import com.joeableframework.admin.modules.basedata.domain.entity.SysDictItem;
import com.joeableframework.admin.modules.basedata.facade.impl.SysDictFacade;
import com.joeableframework.admin.modules.basedata.facade.impl.SysDictItemFacade;
import com.joeableframework.admin.modules.basedata.service.ISysDictItemService;
import com.joeableframework.admin.modules.basedata.service.ISysDictService;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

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
import static org.mockito.Mockito.when;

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
    void discoversOnlyAnnotatedEnumsAndServesDefaultsBeforeSync() {
        assertThat(REGISTRY.getConflicts()).isEmpty();
        assertThat(REGISTRY.getDefinitions()).containsOnlyKeys("SYS_ORG_TYPE", "DATA_SCOPE",
                "SYS_RES_TYPE", "SYS_RES_IMPORT_ACTION");
        var param = new SysDictOptionsParam();
        param.setDictCodes(List.of("SYS_ORG_TYPE", "DATA_SCOPE", "SYS_ORG_TYPE", "sys_org_type"));
        var options = sysDictFacade.doListOptions(param).getData();
        assertThat(options).hasSize(3);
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
        assertThat(first.getCreatedDicts()).isEqualTo(4);
        assertThat(first.getCreatedItems()).isEqualTo(12);
        assertThat(dictionaries).allMatch(SysDict::getFixed);
        when(sysDictService.listForSync(any())).thenReturn(dictionaries);
        when(sysDictItemService.listBySysDictIds(any())).thenReturn(items);
        var again = sysDictFacade.doSync().getData();
        assertThat(again.getSkippedDicts()).isEqualTo(4);
        assertThat(again.getSkippedItems()).isEqualTo(12);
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
    void refusesManualCollisionBeforeWritingAndThrowsOnPartialWriteFailure() {
        var create = new SysDictCreateParam();
        create.setSysDictCode("DATA_SCOPE");
        when(sysDictService.listForSync(any())).thenReturn(List.of(sysDictConvert.toEntity(create)));
        var conflict = sysDictFacade.doSync();
        assertThat(conflict.getCode()).isEqualTo(ResultCode.CONFIGURATION_ERROR.getCode());
        assertThat(conflict.getData().getConflicts()).anyMatch(it -> it.contains("DATA_SCOPE"));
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
        when(registry.getConflicts()).thenReturn(List.of("重复的固定字典编码：DUP"));
        when(registry.getConflictingCodes()).thenReturn(Set.of("DUP"));
        var facade = new SysDictFacade(sysDictService, sysDictItemService, sysDictConvert, sysDictItemConvert, registry);
        var param = new SysDictCreateParam();
        param.setSysDictCode("DUP");
        assertThat(facade.doCreate(param).getCode()).isEqualTo(4102);
        var query = new SysDictOptionsParam();
        query.setDictCodes(List.of("DUP"));
        assertThat(facade.doListOptions(query).getData().get("DUP")).isEmpty();
        assertThat(facade.doSync().getCode()).isEqualTo(5104);
        verify(sysDictService, never()).save(any());
    }

    @Test
    void fixedDictBlocksManualChangesToMembership() {
        var dict = sysDictConvert.toEntity("SYS_ORG_TYPE", "组织类型", 0);
        dict.setSysDictId("dict");
        when(sysDictService.getOptById("dict")).thenReturn(Optional.of(dict));
        var create = new SysDictItemCreateParam();
        create.setSysDictId("dict");
        create.setSysDictItemCode("C");
        assertThat(sysDictItemFacade.doCreate(create).getCode()).isEqualTo(4107);
        assertThat(sysDictFacade.doDeleteById("dict").getCode()).isEqualTo(4107);
        when(sysDictItemService.getOptById("item")).thenReturn(Optional.of(sysDictItemConvert.toEntity(create)));
        var change = new SysDictItemUpdateParam();
        change.setSysDictItemId("item");
        change.setSysDictItemCode("D");
        assertThat(assertThrows(BusinessException.class, () -> sysDictItemFacade.doUpdateById(change)).getCode())
                .isEqualTo(4107);
        assertThat(assertThrows(BusinessException.class, () -> sysDictItemFacade.doDeleteById("item")).getCode())
                .isEqualTo(4107);
    }

    @Test
    void manualRecodeUpdatesTheOriginalRowAndDisabledParentPreventsSelection() {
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
