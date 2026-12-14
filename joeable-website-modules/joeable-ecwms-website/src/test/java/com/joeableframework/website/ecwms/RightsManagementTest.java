package com.joeableframework.website.ecwms;

import com.joeableframework.admin.common.enums.SysOrgTypeEnum;
import com.joeableframework.admin.common.enums.SysResTreeEnum;
import com.joeableframework.admin.common.enums.SysResTypeEnum;
import com.joeableframework.admin.modules.rights.convert.SysOrgConvert;
import com.joeableframework.admin.modules.rights.convert.SysRightsConvert;
import com.joeableframework.admin.modules.rights.convert.SysRoleConvert;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysOrgCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRightsCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRoleAuthSaveParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRoleCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRoleUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResNode;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResTree;
import com.joeableframework.admin.modules.rights.domain.entity.SysOrg;
import com.joeableframework.admin.modules.rights.domain.entity.SysRights;
import com.joeableframework.admin.modules.rights.domain.entity.SysRole;
import com.joeableframework.admin.modules.rights.domain.entity.SysRoleAuth;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.admin.modules.rights.facade.impl.SysOrgFacade;
import com.joeableframework.admin.modules.rights.facade.impl.SysRightsFacade;
import com.joeableframework.admin.modules.rights.facade.impl.SysRoleAuthFacade;
import com.joeableframework.admin.modules.rights.facade.impl.SysRoleFacade;
import com.joeableframework.admin.modules.rights.service.ISysOrgService;
import com.joeableframework.admin.modules.rights.service.ISysResService;
import com.joeableframework.admin.modules.rights.service.ISysRightsExtraService;
import com.joeableframework.admin.modules.rights.service.ISysRightsService;
import com.joeableframework.admin.modules.rights.service.ISysRoleAuthService;
import com.joeableframework.admin.modules.rights.service.ISysRoleService;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.datascope.authorization.DataScopeEnum;
import com.joeableframework.security.principal.LoginUserDetails;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RightsManagementTest {

    private final ISysUserService sysUserService = mock(ISysUserService.class);
    private final ISysOrgService sysOrgService = mock(ISysOrgService.class);
    private final ISysRoleService sysRoleService = mock(ISysRoleService.class);
    private final ISysRoleAuthService sysRoleAuthService = mock(ISysRoleAuthService.class);
    private final ISysRightsService sysRightsService = mock(ISysRightsService.class);
    private final ISysRightsExtraService sysRightsExtraService = mock(ISysRightsExtraService.class);
    private final SysOrgConvert sysOrgConvert = Mappers.getMapper(SysOrgConvert.class);
    private final SysRoleConvert sysRoleConvert = Mappers.getMapper(SysRoleConvert.class);
    private final SysRightsFacade sysRightsFacade = new SysRightsFacade(sysUserService, sysRightsService,
            sysRightsExtraService, sysOrgService, sysRoleService, Mappers.getMapper(SysRightsConvert.class),
            sysOrgConvert, sysRoleConvert);

    private void authenticate(String code) {
        authenticate(code, Set.of());
    }

    private void authenticate(String code, Set<String> extraOrgCodes) {
        LoginUserDetails loginUser = LoginUserDetails.forSession("logged-in-user", "account", "Name", "id", "org", "001", "Org",
                extraOrgCodes, "role", code, "Manager", Set.of());
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(loginUser, null, loginUser.getAuthorities()));
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void assignsCodesFromHistoryAndRejectsInvalidHierarchy() {
        authenticate("MANAGER");
        var facade = new SysOrgFacade(sysOrgService, sysOrgConvert, sysRightsService, sysRightsExtraService);
        var input = new SysOrgCreateParam();
        input.setSysOrgName("子部门");
        input.setSysOrgType(SysOrgTypeEnum.COMPANY);
        assertThrows(AccessDeniedException.class, () -> facade.doCreate(input));
        SysOrg parent = new SysOrg();
        parent.setSysOrgCode("001");
        parent.setSysOrgId("org");
        parent.setSysOrgType(SysOrgTypeEnum.DEPARTMENT);
        input.setParentId("org");
        when(sysOrgService.getOptById("org")).thenReturn(Optional.of(parent));
        assertThat(facade.doCreate(input).getCode()).isEqualTo(4110);
        input.setSysOrgType(SysOrgTypeEnum.DEPARTMENT);
        when(sysOrgService.getMaxSysOrgCodeByParentId("org")).thenReturn("001999", "001009");
        when(sysOrgService.save(any())).thenReturn(true);
        assertThat(facade.doCreate(input).getCode()).isEqualTo(4113);
        assertThat(facade.doCreate(input).getCode()).isZero();
        var inserted = ArgumentCaptor.forClass(SysOrg.class);
        verify(sysOrgService).save(inserted.capture());
        assertThat(inserted.getValue().getSysOrgCode()).isEqualTo("001010");
        assertThat(inserted.getValue().getParentId()).isEqualTo("org");
        assertThat(inserted.getValue().getEnabled()).isTrue();
    }

    @Test
    void separatesInvalidOrgCodesFromDepthAndRootConstraints() {
        authenticate("ADMINISTRATOR");
        var facade = new SysOrgFacade(sysOrgService, sysOrgConvert, sysRightsService, sysRightsExtraService);
        var input = new SysOrgCreateParam();
        input.setSysOrgType(SysOrgTypeEnum.DEPARTMENT);
        assertThat(facade.doCreate(input).getCode()).isEqualTo(4110);

        input.setParentId("org");
        var parent = new SysOrg();
        parent.setSysOrgType(SysOrgTypeEnum.COMPANY);
        when(sysOrgService.getOptById("org")).thenReturn(Optional.of(parent));
        parent.setSysOrgCode("001A");
        assertThat(facade.doCreate(input).getCode()).isEqualTo(5103);
        parent.setSysOrgCode("001".repeat(16));
        assertThat(facade.doCreate(input).getCode()).isEqualTo(4112);
        verify(sysOrgService, never()).save(any());
    }

    @Test
    void rejectsMissingParentBeforeCheckingRoleCode() {
        authenticate("MANAGER");
        var facade = new SysRoleFacade(sysRoleService, sysRoleConvert, sysRightsService, sysRoleAuthService);
        var input = new SysRoleCreateParam();
        input.setParentId("role");
        input.setSysRoleCode("CHILD");

        assertThat(facade.doCreate(input).getCode()).isEqualTo(4004);
        verify(sysRoleService).existsBySysRoleId("role");
        verify(sysRoleService, never()).getOptById(any());
        verify(sysRoleService, never()).existsBySysRoleCode(any());
        verify(sysRoleService, never()).save(any());
    }

    @Test
    void distinguishesDuplicateRoleCodesAndFailedInserts() {
        authenticate("MANAGER");
        var facade = new SysRoleFacade(sysRoleService, sysRoleConvert, sysRightsService, sysRoleAuthService);
        var input = new SysRoleCreateParam();
        input.setParentId("role");
        input.setSysRoleCode("CHILD");
        when(sysRoleService.existsBySysRoleId("role")).thenReturn(true);
        when(sysRoleService.existsBySysRoleCode("CHILD")).thenReturn(true, false);
        assertThat(facade.doCreate(input).getCode()).isEqualTo(4102);
        assertThat(facade.doCreate(input).getCode()).isEqualTo(5101);
        verify(sysRoleService).save(any());
    }

    @Test
    void blocksRoleDeletionUntilGrantsAreRemoved() {
        authenticate("ADMINISTRATOR");
        var facade = new SysRoleFacade(sysRoleService, sysRoleConvert, sysRightsService, sysRoleAuthService);
        var role = new SysRole();
        role.setSysRoleId("child");
        when(sysRoleService.getOptById("child")).thenReturn(Optional.of(role));
        when(sysRoleAuthService.existsBySysRoleId("child")).thenReturn(true, false);

        assertThat(facade.doDeleteById("child").getCode()).isEqualTo(4104);
        verify(sysRoleService, never()).deleteById(any());
        assertThat(facade.doDeleteById("child").getCode()).isEqualTo(4004);
        when(sysRoleService.deleteById("child")).thenReturn(true);
        assertThat(facade.doDeleteById("child").getCode()).isZero();
        verify(sysRoleAuthService, never()).listBySysRoleId(any());
    }

    @Test
    void roleMoveRejectsCyclesAndMissingParentGrants() {
        authenticate("ADMINISTRATOR");
        var facade = new SysRoleFacade(sysRoleService, sysRoleConvert, sysRightsService, sysRoleAuthService);
        SysRole child = new SysRole();
        child.setSysRoleId("child");
        child.setParentId("role");
        var target = new SysRole();
        target.setSysRoleId("target");
        target.setParentId("child");
        when(sysRoleService.getOptById("child")).thenReturn(Optional.of(child));
        when(sysRoleService.listOrdered()).thenReturn(List.of(child, target));
        var input = new SysRoleUpdateParam();
        input.setSysRoleId("child");
        input.setParentId("missing");
        assertThat(facade.doUpdateById(input).getCode()).isEqualTo(4004);
        input.setParentId("target");
        assertThat(facade.doUpdateById(input).getCode()).isEqualTo(4111);
        target.setParentId(null);
        var grant = new SysRoleAuth();
        grant.setSysResId("menu");
        when(sysRoleAuthService.listBySysRoleId("child")).thenReturn(List.of(grant));
        assertThat(facade.doUpdateById(input).getCode()).isEqualTo(4022);
        when(sysRoleAuthService.listBySysRoleId("target")).thenReturn(List.of(grant));
        assertThat(facade.doUpdateById(input).getCode()).isEqualTo(4103);
        when(sysRoleService.updateById(child)).thenReturn(true);
        assertThat(facade.doUpdateById(input).getCode()).isZero();
        assertThat(child.getParentId()).isEqualTo("target");
    }

    @Test
    void disabledPermissionsCanOnlyBeReleasedAndChildrenMustReleaseFirst() {
        authenticate("ADMINISTRATOR");
        ISysResService sysResService = mock(ISysResService.class);
        var facade = new SysRoleAuthFacade(sysRoleService, sysResService, sysRoleAuthService);
        var target = new SysRole();
        target.setParentId("role");
        when(sysRoleService.getOptById("target")).thenReturn(Optional.of(target));
        var folder = new SysResNode();
        folder.setSysResType(SysResTypeEnum.FOLDER);
        folder.setSysResId("folder");
        folder.setEnabled(false);
        var menu = new SysResNode();
        menu.setSysResType(SysResTypeEnum.MENU);
        menu.setSysResId("menu");
        menu.setEnabled(true);
        menu.setChildren(new ArrayList<>());
        folder.setChildren(new ArrayList<>(List.of(menu)));
        var input = new SysRoleAuthSaveParam();
        input.setTreeCode(SysResTreeEnum.SYS_RES_WEB_ROOT);
        input.setSysRoleId("target");
        input.setSysResIds(List.of("menu"));
        when(sysResService.getTreeByRootId(anyString())).thenAnswer(call ->
                new SysResTree("tree", List.of(menu)));
        menu.setEnabled(false);
        assertThrows(AccessDeniedException.class, () -> facade.doSave(input));
        menu.setEnabled(true);
        when(sysResService.getTreeByRootId(anyString())).thenReturn(new SysResTree("tree", List.of(folder)));
        var grant = new SysRoleAuth();
        grant.setSysRoleAuthId("grant");
        grant.setSysResId("menu");
        when(sysRoleAuthService.listBySysRoleId("target")).thenReturn(List.of(grant));
        var scope = facade.doGetTree("target", SysResTreeEnum.SYS_RES_WEB_ROOT).getData();
        assertThat(scope.getSelectableIds()).isEmpty();
        assertThat(scope.getGrantedIds()).containsExactly("menu");
        input.setSysResIds(List.of());
        when(sysRoleAuthService.existsByParentRoleIdAndSysResId("target", "menu")).thenReturn(true, false);
        assertThat(facade.doSave(input).getCode()).isEqualTo(4104);
        verify(sysRoleAuthService, never()).deleteById(any());
        var failure = assertThrows(BusinessException.class, () -> facade.doSave(input));
        assertThat(failure.getCode()).isEqualTo(5101);
        when(sysRoleAuthService.deleteById("grant")).thenReturn(true);
        assertThat(facade.doSave(input).getCode()).isZero();
        verify(sysRoleAuthService, times(2)).deleteById("grant");
    }

    @Test
    void checksManagementAccessAndUserExistenceBeforeLoadingAssignments() {
        authenticate("MANAGER");
        assertThat(sysRightsFacade.doList("missing").getCode()).isEqualTo(4004);
        var calls = inOrder(sysUserService);
        calls.verify(sysUserService).requireUserManagementAccess("missing");
        calls.verify(sysUserService).existsBySysUserId("missing");
        verify(sysUserService, never()).getOptById(any());
        verifyNoInteractions(sysRightsService, sysRoleService, sysOrgService, sysRightsExtraService);
    }

    @Test
    void rejectsDuplicateAssignmentAndExtraOrganizationsBeforeInsert() {
        authenticate("ADMINISTRATOR");
        var sysUser = new SysUser();
        sysUser.setSysUserId("user");
        var role = new SysRole();
        role.setSysRoleId("child");
        role.setEnabled(true);
        var org = new SysOrg();
        org.setSysOrgId("dept");
        org.setEnabled(true);
        when(sysUserService.getOptById("USER")).thenReturn(Optional.of(sysUser));
        when(sysRoleService.getOptById("child")).thenReturn(Optional.of(role));
        when(sysOrgService.getOptById("dept")).thenReturn(Optional.of(org));
        when(sysRightsService.existsByLogicalKey("user", "dept", "child")).thenReturn(true);
        var input = new SysRightsCreateParam();
        input.setSysUserId("USER");
        input.setSysOrgId("dept");
        input.setSysRoleId("child");
        input.setDataScope(DataScopeEnum.SELF);

        assertThat(sysRightsFacade.doCreate(input).getCode()).isEqualTo(4102);
        verify(sysOrgService).listByIds(List.of());
        input.setExtraOrgIds(List.of("extra", "extra"));
        assertThat(sysRightsFacade.doCreate(input).getCode()).isEqualTo(4115);
        verify(sysOrgService, never()).listByIds(input.getExtraOrgIds());
        input.setExtraOrgIds(List.of("missing"));
        assertThat(sysRightsFacade.doCreate(input).getCode()).isEqualTo(4114);
        input.setExtraOrgIds(List.of());
        role.setEnabled(false);
        assertThat(sysRightsFacade.doCreate(input).getCode()).isEqualTo(4106);
        input.setSysRoleId("missing");
        assertThat(sysRightsFacade.doCreate(input).getCode()).isEqualTo(4114);
        verify(sysRightsService).existsByLogicalKey("user", "dept", "child");
        verify(sysRightsService, never()).listAssignmentsBySysUserId(any());
        verify(sysRightsService, never()).save(any());
        verifyNoInteractions(sysRightsExtraService);
    }

    @Test
    void assignmentChecksParentRoleOrgAndScopeBeforeSaving() {
        authenticate("MANAGER");
        var role = new SysRole();
        role.setSysRoleId("child");
        role.setEnabled(true);
        var org = new SysOrg();
        org.setSysOrgId("dept");
        org.setSysOrgCode("001001");
        org.setEnabled(true);
        var loginRights = new SysRights();
        loginRights.setDataScope(DataScopeEnum.DEPARTMENT);
        var sysUser = new SysUser();
        sysUser.setSysUserId("user");
        when(sysUserService.getOptById("user")).thenReturn(Optional.of(sysUser));
        when(sysOrgService.getOptById("dept")).thenReturn(Optional.of(org));
        when(sysRoleService.getOptById("child")).thenReturn(Optional.of(role));
        when(sysRightsService.getOptById("id")).thenReturn(Optional.of(loginRights));
        var input = new SysRightsCreateParam();
        input.setSysUserId("user");
        input.setSysOrgId("dept");
        input.setSysRoleId("child");
        input.setExtraOrgIds(List.of());
        input.setDataScope(DataScopeEnum.SELF);
        assertThrows(AccessDeniedException.class, () -> sysRightsFacade.doCreate(input));
        role.setParentId("role");
        input.setDataScope(DataScopeEnum.DEPARTMENT);
        assertThrows(AccessDeniedException.class, () -> sysRightsFacade.doCreate(input));
        loginRights.setDataScope(DataScopeEnum.SUBTREE);
        input.setDataScope(DataScopeEnum.ALL);
        assertThrows(AccessDeniedException.class, () -> sysRightsFacade.doCreate(input));
        input.setDataScope(DataScopeEnum.DEPARTMENT);
        org.setSysOrgCode("002");
        assertThrows(AccessDeniedException.class, () -> sysRightsFacade.doCreate(input));
        verify(sysRightsService, never()).save(any());
        org.setSysOrgCode("001001");
        when(sysRightsService.save(any())).thenAnswer(call -> {
            SysRights created = call.getArgument(0);
            created.setSysRightsId("assigned");
            return true;
        });
        assertThat(sysRightsFacade.doCreate(input).getData()).isEqualTo("assigned");
    }

    @ParameterizedTest
    @CsvSource({
            "SELF,       001,    false, SELF",
            "DEPARTMENT, 001,    false, SELF DEPARTMENT",
            "SUBTREE,    001,    false, SELF DEPARTMENT SUBTREE",
            "ALL,        001,    false, SELF DEPARTMENT SUBTREE ALL",
            "DEPARTMENT, 001001, false, SELF",
            "SELF,       001001, true,  SELF DEPARTMENT",
            "SELF,       001001001, true, SELF",
            "ALL,        002,    true,  NONE"
    })
    void restrictsAssignmentsToRoleOrgAndScope(DataScopeEnum scope, String orgCode,
                                               boolean hasExtra, String allowed) {
        authenticate("MANAGER", hasExtra ? Set.of("001001", "002") : Set.of());
        var sysUser = new SysUser();
        sysUser.setSysUserId("user");
        var sysRole = new SysRole();
        sysRole.setSysRoleId("child");
        sysRole.setParentId("role");
        sysRole.setEnabled(true);
        var sysOrg = new SysOrg();
        sysOrg.setSysOrgId("dept");
        sysOrg.setSysOrgCode(orgCode);
        sysOrg.setEnabled(true);
        var loginRights = new SysRights();
        loginRights.setDataScope(scope);
        when(sysUserService.getOptById("user")).thenReturn(Optional.of(sysUser));
        when(sysRoleService.getOptById("child")).thenReturn(Optional.of(sysRole));
        when(sysOrgService.getOptById("dept")).thenReturn(Optional.of(sysOrg));
        when(sysRightsService.getOptById("id")).thenReturn(Optional.of(loginRights));
        when(sysRightsService.save(any(SysRights.class))).thenAnswer(invocation -> {
            invocation.getArgument(0, SysRights.class).setSysRightsId("new-rights");
            return true;
        });
        var input = new SysRightsCreateParam();
        input.setSysUserId("user");
        input.setSysRoleId("child");
        input.setSysOrgId("dept");
        for (DataScopeEnum requested : DataScopeEnum.values()) {
            input.setDataScope(requested);
            if (List.of(allowed.split(" ")).contains(requested.name())) {
                assertThat(sysRightsFacade.doCreate(input).getCode()).isZero();
            } else {
                assertThrows(AccessDeniedException.class, () -> sysRightsFacade.doCreate(input));
            }
        }
    }
}
