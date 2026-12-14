package com.joeableframework.website.ecwms;

import com.joeableframework.admin.common.enums.SysResImportActionEnum;
import com.joeableframework.admin.common.enums.SysResTreeEnum;
import com.joeableframework.admin.common.enums.SysResTypeEnum;
import com.joeableframework.admin.modules.rights.convert.SysResConvert;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResEnabledParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResImportParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResRouteMeta;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResImportItem;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResNode;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResRow;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResTree;
import com.joeableframework.admin.modules.rights.domain.entity.SysRes;
import com.joeableframework.admin.modules.rights.facade.impl.SysResFacade;
import com.joeableframework.admin.modules.rights.mapper.SysResMapper;
import com.joeableframework.admin.modules.rights.service.ISysResService;
import com.joeableframework.admin.modules.rights.service.impl.SysResService;
import com.joeableframework.core.exception.BusinessException;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SysResFacadeTest {

    private static final String ROOT = SysResTreeEnum.SYS_RES_WEB_ROOT.getId();

    private final ISysResService sysResService = mock(ISysResService.class);
    private final JsonMapper json = JsonMapper.builder().build();
    private final SysResFacade facade = new SysResFacade(sysResService, Mappers.getMapper(SysResConvert.class), json,
            Validation.buildDefaultValidatorFactory().getValidator());

    @Test
    void keepsDisabledParentsEmptyFoldersAndButtonsInManagementTree() {
        SysResMapper sysResMapper = mock(SysResMapper.class);
        SysResService service = new SysResService(json);
        ReflectionTestUtils.setField(service, "baseMapper", sysResMapper);
        SysResNode folder = node("f", ROOT, SysResTypeEnum.FOLDER);
        folder.setEnabled(false);
        SysResNode menu = node("m", "f", SysResTypeEnum.MENU);
        SysResNode button = node("b", "m", SysResTypeEnum.BUTTON);
        SysResNode empty = node("empty", ROOT, SysResTypeEnum.FOLDER);
        when(sysResMapper.listByRootId(ROOT)).thenReturn(List.of(button, empty, menu, folder));

        assertThat(service.getTreeByRootId(ROOT).getChildren()).containsExactly(empty, folder);
        assertThat(folder.getChildren()).containsExactly(menu);
        assertThat(menu.getChildren()).containsExactly(button);
        assertThat(button.getChildren()).isEmpty();
    }

    @Test
    void createsAnEmptyRootFolderWithDefaultsAndRejectsIllegalParents() {
        SysResCreateParam param = new SysResCreateParam();
        param.setTreeCode(SysResTreeEnum.SYS_RES_WEB_ROOT);
        param.setParentId(ROOT);
        param.setSysResName("库存");
        param.setSysResType(SysResTypeEnum.FOLDER);
        when(sysResService.save(any(SysRes.class))).thenReturn(true);

        assertThat(facade.doCreate(param).getCode()).isZero();
        param.setParentId("missing");
        assertThat(facade.doCreate(param).getCode()).isEqualTo(4004);
        param.setParentId(SysResTreeEnum.SYS_RES_PDA_ROOT.getId());
        assertThat(facade.doCreate(param).getCode()).isEqualTo(4110);
        param.setParentId(ROOT);
        param.setSysResType(SysResTypeEnum.BUTTON);
        param.setPermission("Admin:Stock:Inventory:Create");
        assertThat(facade.doCreate(param).getCode()).isEqualTo(4110);
        param.setParentId("f");
        when(sysResService.listSelfAndAncestorsBySysResId("f")).thenReturn(List.of(ancestor("f", ROOT, SysResTypeEnum.FOLDER)));
        assertThat(facade.doCreate(param).getCode()).isEqualTo(4110);

        ArgumentCaptor<SysRes> saved = ArgumentCaptor.forClass(SysRes.class);
        verify(sysResService).save(saved.capture());
        assertThat(saved.getValue().getSysResType()).isEqualTo(SysResTypeEnum.FOLDER);
        assertThat(saved.getValue().getEnabled()).isTrue();
        assertThat(saved.getValue().getSortNo()).isZero();
    }

    @Test
    void rejectsCyclesCrossTreeMovesAndTypeChanges() {
        SysRes folder = existing(SysResTypeEnum.FOLDER);
        SysResUpdateParam param = edit(folder);
        SysResRow source = ancestor("current", ROOT, SysResTypeEnum.FOLDER);
        when(sysResService.listSelfAndAncestorsBySysResId("current")).thenReturn(List.of(source));
        when(sysResService.listSelfAndAncestorsBySysResId("sub")).thenReturn(List.of(ancestor("sub", "current", SysResTypeEnum.FOLDER), source));
        param.setParentId("sub");
        assertThat(facade.doUpdateById(param).getCode()).isEqualTo(4111);
        param.setParentId("current");
        assertThat(facade.doUpdateById(param).getCode()).isEqualTo(4111);
        param.setTreeCode(SysResTreeEnum.SYS_RES_PDA_ROOT);
        param.setParentId(SysResTreeEnum.SYS_RES_PDA_ROOT.getId());
        assertThat(facade.doUpdateById(param).getCode()).isEqualTo(4110);
        param.setSysResType(SysResTypeEnum.MENU);
        assertThat(facade.doUpdateById(param).getCode()).isEqualTo(4116);
        verify(sysResService, never()).updateById(any(SysRes.class));
    }

    @Test
    void disallowsReservedRoutesConflictingKeysAndChangesToGrantedCodes() {
        SysRes menu = existing(SysResTypeEnum.MENU);
        menu.setPermission("Admin:Stock:Inventory:Page");
        SysResUpdateParam param = edit(menu);
        param.setPermission(menu.getPermission());
        param.setRoutePath("/ops/sys-res");
        assertThat(facade.doUpdateById(param).getCode()).isEqualTo(4107);
        param.setRoutePath("/inventory");
        param.setRouteName("SysDict");
        assertThat(facade.doUpdateById(param).getCode()).isEqualTo(4107);
        param.setRouteName("Inventory");
        when(sysResService.existsByRootIdAndRouteName(ROOT, "Inventory", "current")).thenReturn(true);
        assertThat(facade.doUpdateById(param).getCode()).isEqualTo(4102);
        param.setRouteName("NewInventory");
        when(sysResService.existsByPermission(menu.getPermission(), "current")).thenReturn(true);
        assertThat(facade.doUpdateById(param).getCode()).isEqualTo(4102);
        when(sysResService.existsRoleAuthBySysResId("current")).thenReturn(true);
        param.setPermission(null);
        assertThat(facade.doUpdateById(param).getCode()).isEqualTo(4104);
        verify(sysResService, never()).updateById(any(SysRes.class));
    }

    @Test
    void mergesDisplayChangesOnServerEntityRetainingUnmanagedMetadataAndVersion() {
        SysRes menu = existing(SysResTypeEnum.MENU);
        menu.setRemark("清空");
        menu.setRouteMeta("""
                {"custom":{"keep":1},"icon":"old","hideInMenu":true}
                """);
        SysResUpdateParam param = edit(menu);
        param.setRouteName("Inventory");
        param.setRoutePath("/inventory");
        param.setComponent("/inventory/index");
        SysResRouteMeta meta = new SysResRouteMeta();
        meta.setHideInMenu(false);
        param.setRouteMeta(meta);
        when(sysResService.updateById(menu)).thenReturn(true);

        assertThat(facade.doUpdateById(param).getData()).isEqualTo("current");
        verify(sysResService).updateById(menu);
        assertThat(menu.getRemark()).isNull();
        assertThat(menu.getVersion()).isEqualTo(5L);
        assertThat(menu.getEnabled()).isFalse();
        assertThat(json.readTree(menu.getRouteMeta())).isEqualTo(json.readTree("""
                {"custom":{"keep":1},"hideInMenu":false}
                """));
    }

    @Test
    void checksDependenciesBeforeDeletingAndReportsMissedUpdates() {
        SysRes folder = existing(SysResTypeEnum.FOLDER);
        SysResEnabledParam param = new SysResEnabledParam();
        param.setSysResId("current");
        param.setEnabled(false);
        assertThat(facade.doEnabledById(param).getCode()).isEqualTo(4103);
        verify(sysResService).updateEnabledById(folder, false);
        when(sysResService.existsByParentId("current")).thenReturn(true, false);
        when(sysResService.existsRoleAuthBySysResId("current")).thenReturn(true, false);
        assertThat(facade.doDeleteById("current").getCode()).isEqualTo(4104);
        assertThat(facade.doDeleteById("current").getCode()).isEqualTo(4104);
        verify(sysResService, never()).deleteById("current");
        when(sysResService.deleteById("current")).thenReturn(false, true);
        assertThat(facade.doDeleteById("current").getCode()).isEqualTo(4004);
        assertThat(facade.doDeleteById("current").getCode()).isZero();
    }

    @Test
    void returnsCreatedAndSkippedItemsOnlyAfterWriting() {
        SysResNode folder = node("current", ROOT, SysResTypeEnum.FOLDER);
        folder.setRouteName("Stock");
        SysRes saved = existing(SysResTypeEnum.FOLDER);
        saved.setSysResName("库存");
        saved.setRouteName("Stock");
        saved.setSortNo(0);
        saved.setEnabled(true);
        when(sysResService.getTreeByRootId(ROOT)).thenReturn(new SysResTree(ROOT, List.of(folder)));
        var input = json.readValue("""
                {"treeCode":"SYS_RES_WEB_TREE","children":[
                    {"sysResType":"FOLDER","sysResName":"库存","routeName":"Stock"},
                    {"sysResType":"FOLDER","sysResName":"入库","routeName":"Inbound"}]}
                """, SysResImportParam.class);

        when(sysResService.save(any())).thenReturn(true);
        var response = facade.doImport(input);
        assertThat(response.getCode()).isZero();
        assertThat(json.readTree(json.writeValueAsString(response.getData()))).isEqualTo(json.readTree("""
                {"created":1,"skipped":1,"conflicts":0,"items":[
                    {"path":"库存","sysResType":"FOLDER","action":"SKIP","message":""},
                    {"path":"入库","sysResType":"FOLDER","action":"CREATE","message":null}]}
                """));
        verify(sysResService).save(any());
    }

    @Test
    void importsParentsBeforeChildrenUsingGeneratedIds() {
        when(sysResService.getTreeByRootId(ROOT)).thenReturn(new SysResTree(ROOT, List.of()));
        var saved = new ArrayList<SysRes>();
        when(sysResService.save(any(SysRes.class))).thenAnswer(invocation -> {
            SysRes sysRes = invocation.getArgument(0);
            sysRes.setSysResId("id-" + saved.size());
            return saved.add(sysRes);
        });
        var input = json.readValue("""
                {"treeCode":"SYS_RES_WEB_TREE","children":[
                    {"sysResType":"FOLDER","sysResName":"权限管理","routeName":"Rights","children":[
                        {"sysResType":"MENU","sysResName":"用户管理","routeName":"Users",
                         "routePath":"/users","component":"/users/index","children":[
                            {"sysResType":"BUTTON","sysResName":"新增","permission":"Admin:Rights:SysUser:Create"}
                        ]}
                    ]}
                ]}
                """, SysResImportParam.class);

        var result = facade.doImport(input);
        assertThat(result.getCode()).isZero();
        assertThat(result.getData().getCreated()).isEqualTo(3);
        assertThat(saved).extracting(SysRes::getSysResType)
                .containsExactly(SysResTypeEnum.FOLDER, SysResTypeEnum.MENU, SysResTypeEnum.BUTTON);
        assertThat(saved).extracting(SysRes::getParentId).containsExactly(ROOT, "id-0", "id-1");
    }

    @Test
    void propagatesWriteFailureSoTheTransactionRollsBack() {
        when(sysResService.getTreeByRootId(ROOT)).thenReturn(new SysResTree(ROOT, List.of()));
        when(sysResService.save(any())).thenReturn(true, false);
        var input = json.readValue("""
                {"treeCode":"SYS_RES_WEB_TREE","children":[
                    {"sysResType":"FOLDER","sysResName":"库存","routeName":"Stock"},
                    {"sysResType":"FOLDER","sysResName":"入库","routeName":"Inbound"}]}
                """, SysResImportParam.class);

        assertThatThrownBy(() -> facade.doImport(input))
                .isInstanceOfSatisfying(BusinessException.class, error -> assertThat(error.getCode()).isEqualTo(5101))
                .hasMessage("资源导入写入失败");
    }

    @Test
    void importsOnlyMissingChildrenWithoutChangingManualEdits() {
        var root = new SysResNode();
        root.setSysResId("current");
        root.setSysResType(SysResTypeEnum.FOLDER);
        root.setRouteName("Rights");
        root.setChildren(List.of());
        var saved = existing(SysResTypeEnum.FOLDER);
        saved.setSysResName("人工修改");
        saved.setRouteName("Rights");
        saved.setSortNo(0);
        saved.setEnabled(false);
        saved.setRouteMeta("{\"icon\": \"lucide:test\"}");
        when(sysResService.getTreeByRootId(ROOT)).thenReturn(new SysResTree(ROOT, List.of(root)));
        var input = json.readValue("""
                {"treeCode":"SYS_RES_WEB_TREE","children":[{"sysResType":"FOLDER","routeName":"Rights",
                 "routeMeta":{"icon":"lucide:test"},"sysResName":"权限管理","children":[
                 {"sysResType":"MENU","sysResName":"用户管理","routeName":"Users",
                  "routePath":"/users","component":"/users/index","parentId":"untrusted"}]}]}
                """, SysResImportParam.class);
        when(sysResService.save(any())).thenReturn(true);
        var response = facade.doImport(input);
        assertThat(response.getCode()).isZero();
        var result = response.getData();
        assertThat(result.getSkipped()).isEqualTo(1);
        assertThat(result.getCreated()).isEqualTo(1);
        assertThat(result.getItems().getFirst().getMessage()).contains("sysResName", "enabled").doesNotContain("routeMeta");
        var captor = ArgumentCaptor.forClass(SysRes.class);
        verify(sysResService).save(captor.capture());
        SysRes created = captor.getValue();
        assertThat(created.getParentId()).isEqualTo("current");

        created.setSysResId("child");
        SysResNode menu = node("child", "current", SysResTypeEnum.MENU);
        menu.setRouteName("Users");
        root.setChildren(List.of(menu));
        when(sysResService.getOptById("child")).thenReturn(Optional.of(created));
        var repeated = facade.doImport(input);
        assertThat(repeated.getCode()).isZero();
        assertThat(repeated.getData().getCreated()).isZero();
        assertThat(repeated.getData().getItems()).extracting(SysResImportItem::getAction)
                .containsExactly(SysResImportActionEnum.SKIP, SysResImportActionEnum.SKIP);
        verify(sysResService).save(any());
        verify(sysResService, never()).updateById(any());
    }

    @Test
    void checksDuplicatesAndReservedRoutesBeforeAnyInsert() {
        when(sysResService.getTreeByRootId(ROOT)).thenReturn(new SysResTree(ROOT, List.of()));
        var input = json.readValue("""
                {"treeCode":"SYS_RES_WEB_TREE","children":[
                  {"sysResType":"FOLDER","sysResName":"新目录","routeName":"NewFolder"},
                  {"sysResType":"MENU","sysResName":"用户","routeName":"Users","routePath":"/users",
                   "component":"/users/index","permission":"Admin:Rights:SysUser:Page"}]}
                """, SysResImportParam.class);
        when(sysResService.existsByPermission("Admin:Rights:SysUser:Page", null)).thenReturn(true);
        assertThat(facade.doImport(input).getCode()).isEqualTo(4124);
        ObjectNode last = (ObjectNode) input.getChildren().getLast();
        last.remove("permission");
        last.put("routePath", "/ops/sys-res");
        assertThat(facade.doImport(input).getCode()).isEqualTo(4124);
        last.put("routePath", "/alias");
        last.put("component", "/basedata/sys-dict/index");
        assertThat(facade.doImport(input).getCode()).isEqualTo(4124);
        verify(sysResService, never()).save(any());
    }

    @Test
    void mapsDatabaseDuplicatePositionsBackToPathsAcrossButtons() {
        when(sysResService.getTreeByRootId(ROOT)).thenReturn(new SysResTree(ROOT, List.of()));
        var input = json.readValue("""
                {"treeCode":"SYS_RES_WEB_TREE","children":[
                    {"sysResType":"FOLDER","sysResName":"目录","routeName":"Cafe","children":[
                        {"sysResType":"MENU","sysResName":"用户","routeName":"SysUser",
                         "routePath":"/users","component":"/users/index","children":[
                            {"sysResType":"BUTTON","sysResName":"新增","permission":"Admin:Rights:SysUser:Create"}
                        ]},
                        {"sysResType":"FOLDER","sysResName":"重音","routeName":"Café"},
                        {"sysResType":"FOLDER","sysResName":"小写","routeName":"sysuser"}
                    ]}
                ]}
                """, SysResImportParam.class);
        when(sysResService.listDuplicateRouteNameIndexes(List.of("Cafe", "SysUser", "Café", "sysuser")))
                .thenReturn(List.of(2, 3));

        var response = facade.doImport(input);
        assertThat(response.getCode()).isEqualTo(4124);
        assertThat(response.getData().getCreated()).isZero();
        assertThat(response.getData().getConflicts()).isEqualTo(2);
        assertThat(response.getData().getItems()).extracting(SysResImportItem::getPath)
                .containsExactly("目录 / 重音", "目录 / 小写");
        assertThat(response.getData().getItems()).extracting(SysResImportItem::getMessage)
                .containsOnly("文件中路由名称重复");
        verify(sysResService, never()).save(any());
    }

    @Test
    void reportsInvalidImportsByNodeWithoutSavingOtherValidResources() {
        when(sysResService.getTreeByRootId(ROOT)).thenReturn(new SysResTree(ROOT, List.of()));
        var input = json.readValue("""
                {"treeCode":"SYS_RES_WEB_TREE","children":[
                    {"sysResType":"FOLDER","routeName":"Stock","sysResName":"库存"},
                    {"sysResType":"INVALID","sysResName":"未知类型"},
                    {"sysResType":"MENU","sysResName":"缺页面","routeName":"Users","routePath":"/users"},
                    {"sysResType":"FOLDER","sysResName":"空值","routeName":"Empty","enabled":null},
                    {"sysResType":"BUTTON","sysResName":"权限格式","permission":"invalid-permission"}]}
                """, SysResImportParam.class);
        var response = facade.doImport(input);
        assertThat(response.getCode()).isEqualTo(4124);
        var result = response.getData();
        assertThat(result.getCreated()).isZero();
        assertThat(result.getSkipped()).isZero();
        assertThat(result.getConflicts()).isEqualTo(4);
        assertThat(result.getItems()).extracting(SysResImportItem::getAction)
                .containsOnly(SysResImportActionEnum.CONFLICT);
        assertThat(result.getItems()).extracting(SysResImportItem::getPath)
                .containsExactly("未知类型", "缺页面", "空值", "权限格式");
        assertThat(result.getItems().getLast().getMessage())
                .isEqualTo("permission 权限码必须采用四段式大驼峰格式");
        verify(sysResService, never()).save(any());
    }

    private SysRes existing(SysResTypeEnum type) {
        SysRes sysRes = new SysRes();
        sysRes.setSysResId("current");
        sysRes.setParentId(ROOT);
        sysRes.setSysResType(type);
        sysRes.setVersion(5L);
        when(sysResService.getOptById("current")).thenReturn(Optional.of(sysRes));
        return sysRes;
    }

    private static SysResUpdateParam edit(SysRes sysRes) {
        SysResUpdateParam param = new SysResUpdateParam();
        param.setTreeCode(SysResTreeEnum.SYS_RES_WEB_ROOT);
        param.setSysResId(sysRes.getSysResId());
        param.setParentId(sysRes.getParentId());
        param.setSysResType(sysRes.getSysResType());
        param.setSysResName("库存");
        if (sysRes.getSysResType() == SysResTypeEnum.MENU) {
            param.setComponent("/inventory/index");
            param.setRouteName("Inventory");
            param.setRoutePath("/inventory");
        }
        param.setSortNo(0);
        param.setEnabled(false);
        return param;
    }

    private static SysResRow ancestor(String id, String parentId, SysResTypeEnum type) {
        var row = new SysResRow();
        row.setSysResId(id);
        row.setParentId(parentId);
        row.setSysResType(type);
        return row;
    }

    private static SysResNode node(String id, String parentId, SysResTypeEnum type) {
        SysResNode node = new SysResNode();
        node.setSysResId(id);
        node.setParentId(parentId);
        node.setSysResType(type);
        return node;
    }
}
