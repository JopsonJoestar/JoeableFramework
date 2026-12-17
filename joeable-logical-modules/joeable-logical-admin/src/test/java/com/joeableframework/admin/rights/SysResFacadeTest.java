package com.joeableframework.admin.rights;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.joeableframework.admin.common.enums.SysResImportActionEnum;
import com.joeableframework.admin.common.enums.SysResTreeEnum;
import com.joeableframework.admin.common.enums.SysResTypeEnum;
import com.joeableframework.admin.modules.rights.controller.SysResController;
import com.joeableframework.admin.modules.rights.convert.SysResConvert;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResEnabledParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResImportParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResRouteMeta;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResImportItem;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResManageNode;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResNode;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResRow;
import com.joeableframework.admin.modules.rights.domain.entity.SysRes;
import com.joeableframework.admin.modules.rights.facade.ISysResFacade;
import com.joeableframework.admin.modules.rights.facade.impl.SysResFacade;
import com.joeableframework.admin.modules.rights.importer.SysResImportPlanner;
import com.joeableframework.admin.modules.rights.mapper.SysResMapper;
import com.joeableframework.admin.modules.rights.service.ISysResService;
import com.joeableframework.admin.modules.rights.service.ISysRoleAuthService;
import com.joeableframework.admin.modules.rights.service.impl.SysResService;
import com.joeableframework.admin.modules.rights.validation.SysResValidator;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.core.handler.GlobalExceptionHandler;
import jakarta.validation.Validation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class SysResFacadeTest {

    private static final String ROOT = SysResTreeEnum.SYS_RES_WEB_TREE.getId();

    private final ISysResService sysResService = mock(ISysResService.class);
    private final ISysRoleAuthService sysRoleAuthService = mock(ISysRoleAuthService.class);
    private final JsonMapper json = JsonMapper.builder().build();
    private final SysResValidator sysResValidator = new SysResValidator(sysResService);
    private final SysResConvert sysResConvert = Mappers.getMapper(SysResConvert.class);
    private final SysResImportPlanner planner = new SysResImportPlanner(sysResService, sysResConvert, json,
            Validation.buildDefaultValidatorFactory().getValidator(), sysResValidator);
    private final SysResFacade facade = new SysResFacade(sysResService, sysRoleAuthService, sysResConvert, json,
            sysResValidator, planner);

    @BeforeAll
    static void registerResourceMapping() {
        new MybatisConfiguration().addMapper(SysResMapper.class);
    }

    @Test
    void managementReadsReturnConfiguredMetadataAndTimesWithoutRoleLookups() {
        var menu = existing(SysResTypeEnum.MENU);
        menu.setCreateTime(LocalDateTime.of(2026, 1, 1, 10, 30));
        menu.setUpdateTime(menu.getCreateTime().plusDays(1));
        menu.setRouteMeta("{\"icon\":\"lucide:users\"}");
        var detail = facade.doGetById("current");
        assertThat(detail.getCreateTime()).isEqualTo(menu.getCreateTime());
        assertThat(detail.getUpdateTime()).isEqualTo(menu.getUpdateTime());
        var body = json.readTree(json.writeValueAsString(detail));
        assertThat(body.has("granted")).isFalse();
        assertThat(body.path("routeMeta").path("icon").asString()).isEqualTo("lucide:users");
        verify(sysRoleAuthService, never()).existsBySysResId(any());

        SysResMapper mapper = mock(SysResMapper.class);
        SysResService service = new SysResService(sysResConvert);
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        var parent = node("folder", ROOT, SysResTypeEnum.FOLDER);
        menu.setParentId("folder");
        menu.setComponent("/rights/sys-user/index");
        when(mapper.selectList(any())).thenReturn(List.of(menu, parent));
        var tree = service.getManageTreeByRootId(ROOT);
        assertThat(tree.getChildren()).extracting(SysResManageNode::getSysResId).containsExactly("folder");
        var node = json.readTree(json.writeValueAsString(tree)).at("/children/0/children/0");
        assertThat(node.path("component").asString()).isEqualTo("/rights/sys-user/index");
        assertThat(node.path("routeMeta")).isEqualTo(body.path("routeMeta"));
        assertThat(node.path("updateTime")).isEqualTo(body.path("updateTime"));
        assertThat(node.has("granted")).isFalse();
        assertThat(node.has("sysAppId")).isFalse();
    }

    @Test
    void keepsDisabledParentsEmptyFoldersAndButtonsInSharedTree() {
        SysResMapper sysResMapper = mock(SysResMapper.class);
        SysResService service = new SysResService(sysResConvert);
        ReflectionTestUtils.setField(service, "baseMapper", sysResMapper);
        SysRes folder = node("f", ROOT, SysResTypeEnum.FOLDER);
        folder.setEnabled(false);
        SysRes menu = node("m", "f", SysResTypeEnum.MENU);
        SysRes button = node("b", "m", SysResTypeEnum.BUTTON);
        SysRes empty = node("empty", ROOT, SysResTypeEnum.FOLDER);
        menu.setComponent("/page");
        var orphan = node("lost", "missing", SysResTypeEnum.FOLDER);
        when(sysResMapper.selectList(any())).thenReturn(List.of(button, empty, menu, folder, orphan));

        var nodes = service.getTreeByRootId(ROOT).getChildren();
        assertThat(nodes).extracting(SysResNode::getSysResId).containsExactly("empty", "f");
        assertThat(nodes.getFirst().getChildren()).isEmpty();
        assertThat(nodes.getLast().getEnabled()).isFalse();
        var page = nodes.getLast().getChildren().getFirst();
        assertThat(page.getSysResId()).isEqualTo("m");
        assertThat(page.getChildren()).extracting(SysResNode::getSysResId).containsExactly("b");
        assertThat(page.getChildren().getFirst().getChildren()).isEmpty();
        assertThat(json.writeValueAsString(page)).doesNotContain("component", "routeMeta", "updateTime", "remark", "sysAppId");
    }

    @Test
    void createsAnEmptyRootFolderWithDefaultsAndRejectsIllegalParents() {
        SysResCreateParam param = new SysResCreateParam();
        param.setTreeCode(SysResTreeEnum.SYS_RES_WEB_TREE);
        param.setParentId(ROOT);
        param.setSysResName("库存");
        param.setSysResType(SysResTypeEnum.FOLDER);
        when(sysResService.save(any(SysRes.class))).thenReturn(true);

        assertThat(facade.doCreate(param).getCode()).isZero();
        param.setParentId("missing");
        assertThat(facade.doCreate(param).getCode()).isEqualTo(4004);
        param.setParentId(SysResTreeEnum.SYS_RES_PDA_TREE.getId());
        assertThat(facade.doCreate(param).getCode()).isEqualTo(4110);
        param.setParentId(ROOT);
        param.setSysResType(SysResTypeEnum.BUTTON);
        param.setPermission("Admin:Stock:Inventory:Create");
        assertThat(facade.doCreate(param).getCode()).isEqualTo(4110);
        param.setParentId("f");
        when(sysResService.listSelfAndParentBySysResId("f")).thenReturn(List.of(ancestor("f", ROOT, SysResTypeEnum.FOLDER)));
        assertThat(facade.doCreate(param).getCode()).isEqualTo(4110);

        ArgumentCaptor<SysRes> saved = ArgumentCaptor.forClass(SysRes.class);
        verify(sysResService).save(saved.capture());
        assertThat(saved.getValue().getSysAppId()).isEqualTo(ROOT);
        assertThat(saved.getValue().getSysResType()).isEqualTo(SysResTypeEnum.FOLDER);
        assertThat(saved.getValue().getEnabled()).isTrue();
        assertThat(saved.getValue().getSortNo()).isZero();
    }

    @Test
    void rejectsCyclesCrossTreeMovesAndTypeChanges() {
        SysRes folder = existing(SysResTypeEnum.FOLDER);
        SysResUpdateParam param = edit(folder);
        SysResRow source = ancestor("current", ROOT, SysResTypeEnum.FOLDER);
        when(sysResService.listSelfAndParentBySysResId("current")).thenReturn(List.of(source));
        when(sysResService.listSelfAndParentBySysResId("sub")).thenReturn(List.of(ancestor("sub", "current", SysResTypeEnum.FOLDER), source));
        param.setParentId("sub");
        assertThat(facade.doUpdateById(param).getCode()).isEqualTo(4111);
        verify(sysResService, never()).listSelfAndParentBySysResId("current");
        param.setParentId("current");
        assertThat(facade.doUpdateById(param).getCode()).isEqualTo(4111);
        param.setTreeCode(SysResTreeEnum.SYS_RES_PDA_TREE);
        param.setParentId(folder.getParentId());
        assertThat(facade.doUpdateById(param).getCode()).isEqualTo(4110);
        param.setParentId(SysResTreeEnum.SYS_RES_PDA_TREE.getId());
        assertThat(facade.doUpdateById(param).getCode()).isEqualTo(4110);
        param.setSysResType(SysResTypeEnum.MENU);
        assertThat(facade.doUpdateById(param).getCode()).isEqualTo(4116);
        verify(sysResService, never()).updateById(any(SysRes.class));
    }

    @Test
    void checksTheTargetApplicationAndTheWholeParentChainBeforeMoving() {
        var folder = existing(SysResTypeEnum.FOLDER);
        var input = edit(folder);
        input.setParentId("other");
        var other = ancestor("other", ROOT, SysResTypeEnum.FOLDER);
        other.setSysAppId(SysResTreeEnum.SYS_RES_PDA_TREE.getId());
        when(sysResService.listSelfAndParentBySysResId("other")).thenReturn(List.of(other));
        assertThat(facade.doUpdateById(input).getCode()).isEqualTo(4110);

        input.setParentId("deep");
        when(sysResService.listSelfAndParentBySysResId("deep")).thenReturn(List.of(
                ancestor("deep", "sub", SysResTypeEnum.FOLDER),
                ancestor("sub", "current", SysResTypeEnum.FOLDER),
                ancestor("current", ROOT, SysResTypeEnum.FOLDER)));
        assertThat(facade.doUpdateById(input).getCode()).isEqualTo(4111);
        verify(sysResService, never()).updateById(any(SysRes.class));
        verify(sysResService, never()).listSelfAndParentBySysResId("current");
    }

    @Test
    void mapsConcurrentRouteConflictsOnBothWritesAndPropagatesUnknownKeys() {
        var param = new SysResCreateParam();
        param.setTreeCode(SysResTreeEnum.SYS_RES_WEB_TREE);
        param.setParentId(ROOT);
        param.setSysResType(SysResTypeEnum.FOLDER);
        param.setRouteName("Stock");
        var duplicate = new DuplicateKeyException("insert", new SQLException(
                "Duplicate entry 'x' for key 'sys_res.uk_sys_res_app_route_name_deleted'", "23000", 1062));
        var unknown = new DuplicateKeyException("insert", new SQLException(
                "Duplicate entry 'x' for key 'sys_res.PRIMARY'", "23000", 1062));
        when(sysResService.save(any())).thenThrow(duplicate).thenThrow(unknown);
        assertThatThrownBy(() -> facade.doCreate(param)).isInstanceOfSatisfying(BusinessException.class,
                error -> assertThat(error.getCode()).isEqualTo(4102));
        assertThatThrownBy(() -> facade.doCreate(param)).isSameAs(unknown);
        var existing = existing(SysResTypeEnum.FOLDER);
        var update = edit(existing);
        update.setRouteName("Stock");
        when(sysResService.updateById(existing)).thenThrow(duplicate);
        assertThatThrownBy(() -> facade.doUpdateById(update)).isInstanceOfSatisfying(BusinessException.class,
                error -> assertThat(error.getCode()).isEqualTo(4102));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Root", "Authentication", "Login", "Dashboard", "Workspace", "Profile",
            "FallbackNotFound", "SuperAdminOps", "SysRes", "SysDict"})
    void rejectsWebRouteNamesBeforeCreatingFolders(String name) {
        var input = new SysResCreateParam();
        input.setTreeCode(SysResTreeEnum.SYS_RES_WEB_TREE);
        input.setParentId(ROOT);
        input.setSysResType(SysResTypeEnum.FOLDER);
        input.setSysResName("业务目录");
        input.setRouteName(name);
        var result = facade.doCreate(input);
        assertThat(result.getCode()).isEqualTo(4107);
        if ("Profile".equals(name)) {
            assertThat(result.getMessage()).contains("路由名称", "Profile", "个人中心");
        }
        verify(sysResService, never()).save(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/", "/auth", "AUTH/login", "/auth/other", "/Dashboard", "/dashboard/WORKSPACE",
            "/system/profile", "System/Profile", "/ops", "/OPS/sys-res"})
    void rejectsReservedPathsBeforeUpdatingMenus(String path) {
        var input = edit(existing(SysResTypeEnum.MENU));
        input.setRoutePath(path);
        assertThat(facade.doUpdateById(input).getCode()).isEqualTo(4107);
        verify(sysResService, never()).updateById(any(SysRes.class));
    }

    @Test
    void validatesResolvedPathsWithoutChangingTheStoredRelativePath() {
        var menu = existing(SysResTypeEnum.MENU);
        var input = edit(menu);
        input.setParentId("nested");
        input.setRouteName("profile");
        input.setRoutePath("PrOfILe");
        var top = ancestor("top", ROOT, SysResTypeEnum.FOLDER);
        top.setRoutePath("/outer");
        var nested = ancestor("nested", "top", SysResTypeEnum.FOLDER);
        nested.setRoutePath("/system");
        when(sysResService.listSelfAndParentBySysResId("nested")).thenReturn(List.of(nested, top));
        var blocked = facade.doUpdateById(input);
        assertThat(blocked.getCode()).isEqualTo(4107);
        assertThat(blocked.getMessage()).contains("路由路径", "个人中心");
        verify(sysResService, never()).updateById(any(SysRes.class));

        when(sysResService.updateById(menu)).thenReturn(true);
        nested.setRoutePath("system");
        assertThat(facade.doUpdateById(input).getCode()).isZero();
        assertThat(menu.getRoutePath()).isEqualTo("PrOfILe");
        nested.setRoutePath("/business");
        input.setRoutePath("ops");
        assertThat(facade.doUpdateById(input).getCode()).isZero();
        input.setRoutePath("auth/login");
        assertThat(facade.doUpdateById(input).getCode()).isZero();
        nested.setRoutePath(null);
        input.setRoutePath("system/profile");
        assertThat(facade.doUpdateById(input).getCode()).isZero();
        input.setRoutePath("/system/profile");
        assertThat(facade.doUpdateById(input).getCode()).isEqualTo(4107);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/system/profile-list", "/system/profile/detail", "/authorization", "/ops-tools",
            "/dashboard/analytics", "/business/profile"})
    void permitsDistinctPathsAndCaseSensitiveNames(String path) {
        var menu = existing(SysResTypeEnum.MENU);
        var input = edit(menu);
        input.setRouteName("profile");
        input.setRoutePath(path);
        when(sysResService.updateById(menu)).thenReturn(true);
        assertThat(facade.doUpdateById(input).getCode()).isZero();
    }

    @Test
    void webRouteReservationsDoNotApplyToThePdaTree() {
        var input = new SysResCreateParam();
        input.setTreeCode(SysResTreeEnum.SYS_RES_PDA_TREE);
        input.setParentId(input.getTreeCode().getId());
        input.setSysResType(SysResTypeEnum.MENU);
        input.setSysResName("终端个人中心");
        input.setRouteName("Profile");
        input.setRoutePath("/system/profile");
        when(sysResService.save(any())).thenReturn(true);
        assertThat(facade.doCreate(input).getCode()).isZero();
    }

    @ParameterizedTest
    @CsvSource({"/business,/system", "system,system"})
    void rejectsChangingOrMovingAFolderIfItsRelativeChildWouldOccupyProfile(String previousPath, String path) {
        var folder = existing(SysResTypeEnum.FOLDER);
        folder.setParentId("previous");
        folder.setRoutePath(previousPath);
        var input = edit(folder);
        if ("system".equals(path)) {
            input.setParentId(ROOT);
        } else {
            var parent = ancestor("previous", ROOT, SysResTypeEnum.FOLDER);
            parent.setRoutePath("/business");
            when(sysResService.listSelfAndParentBySysResId("previous")).thenReturn(List.of(parent));
        }
        input.setRoutePath(path);
        when(sysResService.existsByParentIdAndRoutePath("current", "profile")).thenReturn(true);
        var result = facade.doUpdateById(input);
        assertThat(result.getCode()).isEqualTo(4107);
        assertThat(result.getMessage()).contains("下级资源", "/system/profile");
        verify(sysResService, never()).updateById(any(SysRes.class));

        input.setRoutePath("/other");
        when(sysResService.updateById(folder)).thenReturn(true);
        assertThat(facade.doUpdateById(input).getCode()).isZero();
        verify(sysResService).existsByParentIdAndRoutePath("current", "profile");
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
        when(sysRoleAuthService.existsBySysResId("current")).thenReturn(true);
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
        when(sysRoleAuthService.existsBySysResId("current")).thenReturn(true, false);
        when(sysResService.existsBySysResId("current")).thenReturn(true);
        assertThat(facade.doDeleteById("current").getCode()).isEqualTo(4104);
        assertThat(facade.doDeleteById("current").getCode()).isEqualTo(4104);
        verify(sysResService, never()).deleteById("current");
        when(sysResService.deleteById("current")).thenReturn(false, true);
        assertThat(facade.doDeleteById("current").getCode()).isEqualTo(4004);
        assertThat(facade.doDeleteById("current").getCode()).isZero();
    }

    @Test
    void staleGrantDoesNotMaskAMissingResource() {
        when(sysRoleAuthService.existsBySysResId("missing")).thenReturn(true);
        assertThat(facade.doDeleteById("missing").getCode()).isEqualTo(4004);
        verify(sysResService, never()).deleteById(any());
    }

    @Test
    void returnsCreatedAndSkippedItemsOnlyAfterWriting() {
        SysRes saved = existing(SysResTypeEnum.FOLDER);
        saved.setSysResName("库存");
        saved.setRouteName("Stock");
        saved.setSortNo(0);
        saved.setEnabled(true);
        when(sysResService.listByRootId(ROOT)).thenReturn(List.of(saved));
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
        assertThat(saved).extracting(SysRes::getSysAppId).containsOnly(ROOT);
        assertThat(saved).extracting(SysRes::getParentId).containsExactly(ROOT, "id-0", "id-1");
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EnableTransactionManagement
    static class TransactionConfig {
    }

    private AnnotationConfigApplicationContext transactionContext(Connection connection) throws SQLException {
        var dataSource = mock(DataSource.class);
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.getTransactionIsolation()).thenReturn(Connection.TRANSACTION_REPEATABLE_READ);
        when(connection.getAutoCommit()).thenReturn(true);
        var context = new AnnotationConfigApplicationContext();
        context.register(TransactionConfig.class);
        context.registerBean(DataSourceTransactionManager.class, () -> new DataSourceTransactionManager(dataSource));
        context.registerBean(SysResFacade.class, () -> facade);
        context.refresh();
        return context;
    }

    @ParameterizedTest
    @CsvSource({
            "uk_sys_res_permission_deleted, 权限码已被占用",
            "uk_sys_res_app_route_name_deleted, 当前资源树已存在该路由名称"
    })
    void rollsBackParentsAndReportsThePathOfAConcurrentKeyConflict(String index, String message) throws SQLException {
        var cause = new SQLException("Duplicate entry 'value' for key 'sys_res." + index + "'", "23000", 1062);
        when(sysResService.save(any())).thenReturn(true).thenThrow(new DuplicateKeyException("insert", cause));
        var input = json.readValue("""
                {"treeCode":"SYS_RES_WEB_TREE","children":[
                    {"sysResType":"FOLDER","sysResName":"权限","routeName":"Rights","children":[
                        {"sysResType":"MENU","sysResName":"用户","routeName":"Users","routePath":"/users",
                         "component":"/users/index","permission":"Admin:Rights:SysUser:Page"}]}]}
                """, SysResImportParam.class);
        var connection = mock(Connection.class);
        try (var context = transactionContext(connection)) {
            var response = context.getBean(ISysResFacade.class).doImport(input);
            assertThat(response.getCode()).isEqualTo(4124);
            assertThat(response.getData().getCreated()).isZero();
            assertThat(response.getData().getItems()).singleElement().satisfies(item -> {
                assertThat(item.getAction()).isEqualTo(SysResImportActionEnum.CONFLICT);
                assertThat(item.getPath()).isEqualTo("权限 / 用户");
                assertThat(item.getMessage()).isEqualTo(message);
            });
        }
        verify(connection).rollback();
        verify(connection, never()).commit();
    }

    @Test
    void propagatesWriteFailureSoTheTransactionRollsBack() throws SQLException {
        when(sysResService.save(any())).thenReturn(true, false);
        var input = json.readValue("""
                {"treeCode":"SYS_RES_WEB_TREE","children":[
                    {"sysResType":"FOLDER","sysResName":"库存","routeName":"Stock"},
                    {"sysResType":"FOLDER","sysResName":"入库","routeName":"Inbound"}]}
                """, SysResImportParam.class);

        var connection = mock(Connection.class);
        try (var context = transactionContext(connection)) {
            var resources = context.getBean(ISysResFacade.class);
            assertThatThrownBy(() -> resources.doImport(input))
                    .isInstanceOfSatisfying(BusinessException.class, error -> assertThat(error.getCode()).isEqualTo(5101))
                    .hasMessage("资源导入写入失败");
        }

        var order = inOrder(connection, sysResService);
        order.verify(connection).setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
        order.verify(sysResService).listByRootId(ROOT);
        order.verify(sysResService, times(2)).save(any(SysRes.class));
        order.verify(connection).rollback();
        verify(connection, never()).commit();
    }

    @Test
    void importEndpointReturnsWriteFailureAfterRollingBackTheParent() throws Exception {
        when(sysResService.save(any())).thenReturn(true, false);
        var connection = mock(Connection.class);
        try (var context = transactionContext(connection)) {
            var mvc = standaloneSetup(new SysResController(context.getBean(ISysResFacade.class)))
                    .setControllerAdvice(new GlobalExceptionHandler()).build();
            mvc.perform(post("/rights/sys-res/import").contentType(MediaType.APPLICATION_JSON).content("""
                    {"treeCode":"SYS_RES_WEB_TREE","children":[
                      {"sysResType":"FOLDER","sysResName":"库存","routeName":"Stock","children":[
                        {"sysResType":"MENU","sysResName":"入库","routeName":"Inbound",
                         "routePath":"/inbound","component":"/inbound/index"}]}]}
                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(5101));
        }
        verify(sysResService, times(2)).save(any());
        verify(connection).rollback();
        verify(connection, never()).commit();
    }

    @Test
    void importsOnlyMissingChildrenWithoutChangingManualEdits() {
        var saved = existing(SysResTypeEnum.FOLDER);
        saved.setSysResName("人工修改");
        saved.setRouteName("Rights");
        saved.setSortNo(0);
        saved.setEnabled(false);
        saved.setRouteMeta("{\"icon\": \"lucide:test\"}");
        when(sysResService.listByRootId(ROOT)).thenReturn(List.of(saved));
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
        when(sysResService.listByRootId(ROOT)).thenReturn(List.of(created, saved));
        var repeated = facade.doImport(input);
        assertThat(repeated.getCode()).isZero();
        assertThat(repeated.getData().getCreated()).isZero();
        assertThat(repeated.getData().getItems()).extracting(SysResImportItem::getAction)
                .containsExactly(SysResImportActionEnum.SKIP, SysResImportActionEnum.SKIP);
        verify(sysResService).save(any());
        verify(sysResService, never()).updateById(any());
    }

    @Test
    void rejectsTheWholeImportWhenNewParentAndChildCombineToAReservedPath() {
        var input = json.readValue("""
                {"treeCode":"SYS_RES_WEB_TREE","children":[
                  {"sysResType":"FOLDER","sysResName":"可用目录","routeName":"ValidFolder"},
                  {"sysResType":"FOLDER","sysResName":"重名","routeName":"Profile"},
                  {"sysResType":"FOLDER","sysResName":"系统","routeName":"BusinessSystem","routePath":"system",
                   "children":[{"sysResType":"MENU","sysResName":"资料","routeName":"MyInfo",
                                "routePath":"profile","component":"/users/index"}]}]}
                """, SysResImportParam.class);
        var result = facade.doImport(input);
        assertThat(result.getCode()).isEqualTo(4124);
        assertThat(result.getData().getCreated()).isZero();
        assertThat(result.getData().getItems()).extracting(SysResImportItem::getPath)
                .containsExactly("重名", "系统 / 资料");
        assertThat(result.getData().getItems().getLast().getMessage()).contains("/system/profile");
        verify(sysResService, never()).save(any());
    }

    @Test
    void checksDuplicatesAndReservedRoutesBeforeAnyInsert() {
        var input = json.readValue("""
                {"treeCode":"SYS_RES_WEB_TREE","children":[
                  {"sysResType":"FOLDER","sysResName":"新目录","routeName":"NewFolder"},
                  {"sysResType":"MENU","sysResName":"用户","routeName":"Users","routePath":"/users",
                   "component":"/users/index","permission":"Admin:Rights:SysUser:Page"}]}
                """, SysResImportParam.class);
        when(sysResService.listExistingPermissions(Set.of("Admin:Rights:SysUser:Page")))
                .thenReturn(Set.of("Admin:Rights:SysUser:Page"));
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
    void comparesRouteNamesExactlyAndReportsDuplicatePathsAcrossButtons() {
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
        when(sysResService.save(any())).thenReturn(true);
        assertThat(facade.doImport(input).getData().getCreated()).isEqualTo(5);
        var children = (ArrayNode) input.getChildren().getFirst().path("children");
        children.add(json.readTree("""
                {"sysResType":"FOLDER","sysResName":"重复目录","routeName":"Cafe"}
                """));
        children.add(json.readTree("""
                {"sysResType":"FOLDER","sysResName":"重复菜单","routeName":"SysUser"}
                """));

        var response = facade.doImport(input);
        assertThat(response.getCode()).isEqualTo(4124);
        assertThat(response.getData().getCreated()).isZero();
        assertThat(response.getData().getConflicts()).isEqualTo(2);
        assertThat(response.getData().getItems()).extracting(SysResImportItem::getPath)
                .containsExactly("目录 / 重复目录", "目录 / 重复菜单");
        assertThat(response.getData().getItems()).extracting(SysResImportItem::getMessage)
                .containsOnly("文件中路由名称重复");
        verify(sysResService, times(5)).save(any());
    }

    @Test
    void reportsInvalidImportsByNodeWithoutSavingOtherValidResources() {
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
        sysRes.setSysAppId(ROOT);
        sysRes.setParentId(ROOT);
        sysRes.setSysResType(type);
        sysRes.setVersion(5L);
        when(sysResService.getOptById("current")).thenReturn(Optional.of(sysRes));
        return sysRes;
    }

    private static SysResUpdateParam edit(SysRes sysRes) {
        SysResUpdateParam param = new SysResUpdateParam();
        param.setTreeCode(SysResTreeEnum.SYS_RES_WEB_TREE);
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
        row.setSysAppId(ROOT);
        row.setParentId(parentId);
        row.setSysResType(type);
        return row;
    }

    private static SysRes node(String id, String parentId, SysResTypeEnum type) {
        SysRes node = new SysRes();
        node.setSysResId(id);
        node.setParentId(parentId);
        node.setSysResType(type);
        return node;
    }
}
