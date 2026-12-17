package com.joeableframework.admin.rights;

import com.joeableframework.admin.common.enums.SysResImportActionEnum;
import com.joeableframework.admin.common.enums.SysResTreeEnum;
import com.joeableframework.admin.common.enums.SysResTypeEnum;
import com.joeableframework.admin.modules.rights.convert.SysResConvert;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResImportParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResImportItem;
import com.joeableframework.admin.modules.rights.domain.entity.SysRes;
import com.joeableframework.admin.modules.rights.importer.SysResImportPlanner;
import com.joeableframework.admin.modules.rights.service.ISysResService;
import com.joeableframework.admin.modules.rights.validation.SysResValidator;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mapstruct.factory.Mappers;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SysResImportPlannerTest {

    private static final String ROOT = SysResTreeEnum.SYS_RES_WEB_TREE.getId();
    private static final ValidatorFactory VALIDATORS = Validation.buildDefaultValidatorFactory();

    private final JsonMapper json = JsonMapper.builder().build();
    private final ISysResService resources = mock(ISysResService.class);
    private final SysResImportPlanner planner = new SysResImportPlanner(resources, Mappers.getMapper(SysResConvert.class),
            json, VALIDATORS.getValidator(), new SysResValidator(resources));

    @AfterAll
    static void closeValidators() {
        VALIDATORS.close();
    }

    @Test
    void linksNewNodesToExistingAndPendingParentsWithoutWriting() {
        var saved = new SysRes();
        saved.setSysResId("folder");
        saved.setSysResName("原名称");
        saved.setSysResType(SysResTypeEnum.FOLDER);
        saved.setRouteName("Stock");
        saved.setEnabled(false);
        saved.setParentId(ROOT);
        when(resources.listByRootId(ROOT)).thenReturn(List.of(saved));
        var input = json.readValue("""
                {"treeCode":"SYS_RES_WEB_TREE","children":[
                  {"sysResType":"FOLDER","sysResName":"库存","routeName":"Stock","children":[
                    {"sysResType":"MENU","sysResName":"入库","routeName":"Inbound","routePath":"/in",
                     "component":"/in/index","routeMeta":{"keepAlive":false},"children":[
                      {"sysResType":"BUTTON","sysResName":"新增","permission":"Admin:Stock:Inbound:Create"}
                    ]}
                  ]}
                ]}
                """, SysResImportParam.class);

        var plan = planner.plan(input);

        assertThat(plan.getResult().getItems()).extracting(SysResImportItem::getAction).containsExactly(
                SysResImportActionEnum.SKIP, SysResImportActionEnum.CREATE, SysResImportActionEnum.CREATE);
        assertThat(plan.getResult().getItems().getFirst().getMessage()).contains("sysResName", "enabled");
        assertThat(saved.getSysResName()).isEqualTo("原名称");
        assertThat(saved.getEnabled()).isFalse();
        var pending = plan.getPendingResources();
        assertThat(pending).hasSize(2);
        assertThat(pending.getFirst().getParent()).isSameAs(saved);
        var menu = pending.getFirst().getSysRes();
        assertThat(menu.getSysResId()).isNull();
        assertThat(menu.getRouteMeta()).isEqualTo("{\"keepAlive\":false}");
        assertThat(pending.getLast().getParent()).isSameAs(menu);
        verify(resources, never()).save(any());
        verify(resources, never()).updateById(any());
    }

    @ParameterizedTest
    @CsvSource({"/system,/business,1", "/business,/system,0"})
    void checksRelativeChildrenAgainstTheRetainedParentPath(String savedPath, String importedPath, int conflicts) {
        var saved = new SysRes();
        saved.setSysResId("folder");
        saved.setParentId(ROOT);
        saved.setSysResType(SysResTypeEnum.FOLDER);
        saved.setRouteName("Parent");
        saved.setRoutePath(savedPath);
        when(resources.listByRootId(ROOT)).thenReturn(List.of(saved));
        var input = json.readValue("""
                {"treeCode":"SYS_RES_WEB_TREE","children":[
                  {"sysResType":"FOLDER","sysResName":"目录","routeName":"Parent","routePath":"%s","children":[
                    {"sysResType":"MENU","sysResName":"资料","routeName":"MyInfo",
                     "routePath":"profile","component":"/users/index"}]}]}
                """.formatted(importedPath), SysResImportParam.class);
        var plan = planner.plan(input);
        assertThat(plan.getResult().getConflicts()).isEqualTo(conflicts);
        assertThat(plan.getPendingResources()).hasSize(1 - conflicts);
        assertThat(saved.getRoutePath()).isEqualTo(savedPath);
        verify(resources).listByRootId(ROOT);
        verify(resources, never()).listSelfAndParentBySysResId(any());
    }

    @Test
    void createsANewNodeWhenTheOldPermissionHasBeenReleased() {
        when(resources.listExistingPermissions(Set.of("Admin:Stock:Inbound:Page")))
                .thenReturn(Set.of("Admin:Stock:Inbound:Page")).thenReturn(Set.of());
        var input = menu("入库");

        var conflict = planner.plan(input);
        assertThat(conflict.getResult().getItems()).extracting(SysResImportItem::getMessage)
                .containsExactly("权限码已被占用");
        assertThat(conflict.getPendingResources()).isEmpty();

        var plan = planner.plan(input);
        assertThat(plan.getResult().getItems()).extracting(SysResImportItem::getAction)
                .containsExactly(SysResImportActionEnum.CREATE);
        assertThat(plan.getPendingResources()).singleElement().satisfies(pending -> {
            assertThat(pending.getSysRes().getSysResId()).isNull();
            assertThat(pending.getSysRes().getPermission()).isEqualTo("Admin:Stock:Inbound:Page");
        });
        verify(resources, never()).getOptById(any());
    }

    @Test
    void discardsAllPendingWritesOnConflictAndStartsTheNextPlanClean() {
        var input = menu("入库");
        input.getChildren().add(json.readTree("""
                {"sysResType":"MENU","sysResName":"重复","routeName":"Copy","routePath":"/copy",
                 "component":"/copy/index","permission":"Admin:Stock:Inbound:Page"}
                """));
        input.getChildren().add(json.readTree("""
                {"sysResType":"FOLDER","sysResName":"保留","routeName":"SysRes"}
                """));

        var blocked = planner.plan(input);
        var retry = planner.plan(menu("补录"));

        assertThat(blocked.getPendingResources()).isEmpty();
        assertThat(blocked.getResult().getCreated()).isZero();
        assertThat(blocked.getResult().getSkipped()).isZero();
        assertThat(blocked.getResult().getConflicts()).isEqualTo(2);
        assertThat(blocked.getResult().getItems()).extracting(SysResImportItem::getPath).containsExactly("重复", "保留");
        assertThat(blocked.getResult().getItems()).extracting(SysResImportItem::getMessage)
                .containsExactly("文件中权限码重复", "超管运维入口由前端静态路由维护");
        assertThat(retry.getPendingResources()).hasSize(1);
        assertThat(retry.getResult().getItems()).extracting(SysResImportItem::getPath).containsExactly("补录");
        verify(resources, never()).save(any());
    }

    @Test
    void isolatesOverlappingRequestsWithTheSameRouteAndPermission() throws Exception {
        var barrier = new CyclicBarrier(2);
        when(resources.listExistingPermissions(any())).thenAnswer(call -> {
            barrier.await(5, TimeUnit.SECONDS);
            assertThat(call.<Set<String>>getArgument(0)).containsExactly("Admin:Stock:Inbound:Page");
            return Set.of();
        });
        try (var pool = new ThreadPoolExecutor(2, 2, 0, TimeUnit.MILLISECONDS,
                new SynchronousQueue<>(), new ThreadPoolExecutor.AbortPolicy())) {
            var first = pool.submit(() -> planner.plan(menu("甲")));
            var second = pool.submit(() -> planner.plan(menu("乙")));
            var a = first.get(10, TimeUnit.SECONDS);
            var b = second.get(10, TimeUnit.SECONDS);
            assertThat(a.getResult().getItems()).extracting(SysResImportItem::getPath).containsExactly("甲");
            assertThat(b.getResult().getItems()).extracting(SysResImportItem::getPath).containsExactly("乙");
            assertThat(a.getPendingResources()).singleElement()
                    .satisfies(node -> assertThat(node.getSysRes().getSysResName()).isEqualTo("甲"));
            assertThat(b.getPendingResources()).singleElement()
                    .satisfies(node -> assertThat(node.getSysRes().getSysResName()).isEqualTo("乙"));
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {100, 1000, 1001})
    void reusesOneApplicationQueryForAllMatchingDetails(int count) {
        var existing = new ArrayList<SysRes>();
        var param = menu("unused");
        param.getChildren().clear();
        for (int i = 0; i < count; i++) {
            var node = new SysRes();
            node.setParentId(ROOT);
            node.setSysResName("目录" + i);
            node.setSortNo(0);
            node.setEnabled(true);
            node.setSysResId("id-" + i);
            node.setRouteName("Route" + i);
            node.setSysResType(SysResTypeEnum.FOLDER);
            existing.add(node);
            param.getChildren().add(json.readTree("""
                    {"sysResType":"FOLDER","sysResName":"目录%d","routeName":"Route%d"}
                    """.formatted(i, i)));
        }
        when(resources.listByRootId(ROOT)).thenReturn(existing);
        var plan = planner.plan(param);
        assertThat(plan.getPendingResources()).isEmpty();
        assertThat(plan.getResult().getSkipped()).isEqualTo(count);
        assertThat(plan.getResult().getItems()).extracting(SysResImportItem::getMessage).containsOnly("");
        verify(resources).listByRootId(ROOT);
        verify(resources, never()).listByIds(any());
        verify(resources, never()).getOptById(any());
        verify(resources, never()).existsByRootIdAndRouteName(any(), any(), any());
        verify(resources, never()).listExistingPermissions(any());
    }

    @Test
    void reportsOnlyExactApplicationAndFileConflictsInInputOrder() {
        var saved = new SysRes();
        saved.setParentId(ROOT);
        saved.setSysResId("old");
        saved.setRouteName("Cafe");
        saved.setSysResType(SysResTypeEnum.FOLDER);
        when(resources.listByRootId(ROOT)).thenReturn(List.of(saved));
        var param = json.readValue("""
                {"treeCode":"SYS_RES_WEB_TREE","children":[
                  {"sysResType":"FOLDER","sysResName":"已有","routeName":"Cafe"},
                  {"sysResType":"FOLDER","sysResName":"变音","routeName":"Café"},
                  {"sysResType":"FOLDER","sysResName":"新父级","routeName":"New","children":[
                    {"sysResType":"FOLDER","sysResName":"跨父级","routeName":"Cafe"}]},
                  {"sysResType":"MENU","sysResName":"权限冲突","routeName":"Test","routePath":"/one",
                   "component":"/one","permission":"Admin:Stock:Inbound:Page"},
                  {"sysResType":"FOLDER","sysResName":"有效","routeName":"Test"},
                  {"sysResType":"FOLDER","sysResName":"重复","routeName":"Test"}]}
                """, SysResImportParam.class);
        when(resources.listExistingPermissions(Set.of("Admin:Stock:Inbound:Page")))
                .thenReturn(Set.of("Admin:Stock:Inbound:Page"));
        var plan = planner.plan(param);
        assertThat(plan.getPendingResources()).isEmpty();
        assertThat(plan.getResult().getItems()).extracting(SysResImportItem::getPath)
                .containsExactly("新父级 / 跨父级", "权限冲突", "重复");
        assertThat(plan.getResult().getItems()).extracting(SysResImportItem::getMessage)
                .containsExactly("当前资源树已存在该路由名称", "权限码已被占用", "文件中路由名称重复");
        verify(resources, never()).listByIds(any());
    }

    @Test
    void comparesStoredFieldsWithoutReadingTheMatchedMenuAgain() {
        var saved = new SysRes();
        saved.setParentId(ROOT);
        saved.setSysResId("old");
        saved.setRouteName("Inbound");
        saved.setSysResType(SysResTypeEnum.MENU);
        saved.setPermission("Admin:Stock:Inbound:Page");
        when(resources.listByRootId(ROOT)).thenReturn(List.of(saved));
        saved.setRemark("原有备注");
        var plan = planner.plan(menu("入库"));
        assertThat(plan.getPendingResources()).isEmpty();
        assertThat(plan.getResult().getSkipped()).isOne();
        assertThat(plan.getResult().getItems().getFirst().getMessage()).contains("remark", "原有备注");
        verify(resources, never()).listByIds(any());
        verify(resources, never()).listExistingPermissions(any());
    }

    private SysResImportParam menu(String name) {
        return json.readValue("""
                {"treeCode":"SYS_RES_WEB_TREE","children":[
                  {"sysResType":"MENU","sysResName":"%s","routeName":"Inbound","routePath":"/in",
                   "component":"/in/index","permission":"Admin:Stock:Inbound:Page"}
                ]}
                """.formatted(name), SysResImportParam.class);
    }
}
