package com.joeableframework.admin.rights;

import com.joeableframework.admin.common.enums.SysOrgTypeEnum;
import com.joeableframework.admin.common.enums.SysResTreeEnum;
import com.joeableframework.admin.common.enums.SysResTypeEnum;
import com.joeableframework.admin.modules.rights.convert.SysOrgConvert;
import com.joeableframework.admin.modules.rights.convert.SysRightsConvert;
import com.joeableframework.admin.modules.rights.convert.SysRoleConvert;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysOrgCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysOrgEnabledParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRightsCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRightsEnabledParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRightsUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRoleAuthSaveParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRoleCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRoleUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResNode;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResTree;
import com.joeableframework.admin.modules.rights.domain.entity.SysOrg;
import com.joeableframework.admin.modules.rights.domain.entity.SysRights;
import com.joeableframework.admin.modules.rights.domain.entity.SysRightsExtra;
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
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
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
    void missingAssignmentTargetsHaveNoDisplayNamesAndKeepOriginalIdsForAdministrator() {
        authenticate("001");
        var assignment = new SysRights();
        assignment.setSysRightsId("one");
        assignment.setSysOrgId("missing-org");
        assignment.setSysRoleId("missing-role");
        assignment.setEnabled(false);
        when(sysUserService.existsBySysUserId("u")).thenReturn(true);
        when(sysRightsService.listAssignmentsBySysUserId("u")).thenReturn(List.of(assignment));

        var row = sysRightsFacade.doList("u").getData().getItems().getFirst();
        assertThat(row.getSysOrgId()).isEqualTo("missing-org");
        assertThat(row.getSysRoleId()).isEqualTo("missing-role");
        assertThat(row.getSysOrgName()).isNull();
        assertThat(row.getSysRoleName()).isNull();
        assertThat(row.getEnabled()).isFalse();
    }

    @Test
    void resolvesAssignmentNamesFromExistingListsIncludingDisabledEntries() {
        authenticate("001");
        var org = new SysOrg();
        org.setSysOrgId("org");
        org.setSysOrgName("仓储部");
        org.setEnabled(false);
        var role = new SysRole();
        role.setSysRoleId("role");
        role.setSysRoleCode("001");
        role.setSysRoleName("主管");
        var assignment = new SysRights();
        assignment.setSysRightsId("one");
        assignment.setSysOrgId("ORG");
        assignment.setSysRoleId("ROLE");
        when(sysUserService.existsBySysUserId("u")).thenReturn(true);
        when(sysOrgService.listAssignmentOptions(any())).thenReturn(List.of(org));
        when(sysRoleService.listAssignmentOptions(any())).thenReturn(List.of(role));
        when(sysRightsService.listAssignmentsBySysUserId("u")).thenReturn(List.of(assignment));

        var row = sysRightsFacade.doList("u").getData().getItems().getFirst();
        assertThat(row.getSysOrgId()).isEqualTo("org");
        assertThat(row.getSysOrgName()).isEqualTo("仓储部");
        assertThat(row.getSysRoleName()).isEqualTo("主管");
        verify(sysOrgService).listAssignmentOptions(any());
        verify(sysRoleService).listAssignmentOptions(any());
        verifyNoMoreInteractions(sysOrgService, sysRoleService);
    }

    @Test
    void filtersIndividualAssignmentsWithoutRevealingHiddenOrganizationsOrOverwritingExtras() {
        authenticate("001001");
        var current = new SysRights();
        current.setDataScope(DataScopeEnum.SUBTREE);
        var org = new SysOrg();
        org.setSysOrgId("org");
        org.setSysOrgCode("001");
        org.setEnabled(true);
        var role = new SysRole();
        role.setSysRoleId("child");
        role.setSysRoleCode("001001001001");
        role.setEnabled(true);
        var visible = new SysRights();
        visible.setSysRightsId("a");
        visible.setSysUserId("target");
        visible.setSysRoleId("child");
        visible.setSysOrgId("org");
        visible.setDataScope(DataScopeEnum.DEPARTMENT);
        var unrelated = new SysRights();
        unrelated.setSysRightsId("b");
        unrelated.setSysRoleId("finance");
        unrelated.setSysOrgId("finance");
        var extra = new SysRightsExtra();
        extra.setSysOrgId("elsewhere");
        extra.setSysOrgCode("001002");
        extra.setSysRightsId("a");
        when(sysRightsService.getOptById("id")).thenReturn(Optional.of(current));
        when(sysUserService.existsBySysUserId("target")).thenReturn(true);
        when(sysOrgService.listAssignmentOptions("001")).thenReturn(List.of(org));
        when(sysRoleService.listAssignmentOptions("001001")).thenReturn(List.of(role));
        when(sysRightsService.listAssignmentsBySysUserId("target")).thenReturn(List.of(visible, unrelated));
        when(sysRightsExtraService.listBySysRightsIds(List.of("a", "b"))).thenReturn(List.of(extra));
        var options = sysRightsFacade.doList("target").getData();
        assertThat(options.isCanCreate()).isTrue();
        assertThat(options.getItems()).singleElement().satisfies(row -> {
            assertThat(row.isManageable()).isFalse();
            assertThat(row.getSysRightsId()).isEqualTo("a");
            assertThat(row.getExtraOrgIds()).isEmpty();
            assertThat(row.getSysUserId()).isNull();
            assertThat(row.getSysOrgId()).isNull();
            assertThat(row.getSysRoleId()).isNull();
            assertThat(row.getDataScope()).isNull();
            assertThat(row.getReadOnlyReason()).isEqualTo("outsideScope");
        });
        when(sysRightsService.getOptById("a")).thenReturn(Optional.of(visible));
        when(sysOrgService.getOptById("org")).thenReturn(Optional.of(org));
        when(sysRoleService.getOptById("child")).thenReturn(Optional.of(role));
        when(sysRightsExtraService.listBySysRightsIds(List.of("a"))).thenReturn(List.of(extra));
        var update = new SysRightsUpdateParam();
        update.setSysRightsId("a");
        update.setDataScope(DataScopeEnum.SELF);
        update.setExtraOrgIds(List.of());
        assertThrows(AccessDeniedException.class, () -> sysRightsFacade.doUpdateById(update));
        assertThrows(AccessDeniedException.class, () -> sysRightsFacade.doDeleteById("a"));
        verify(sysRightsService, never()).deleteById("a");
        verify(sysRightsService, never()).updateById(visible);
        when(sysRightsService.listAssignmentsBySysUserId("target")).thenReturn(List.of(unrelated));
        var empty = sysRightsFacade.doList("target").getData();
        assertThat(empty.getItems()).isEmpty();
        assertThat(empty.isCanCreate()).isTrue();
        when(sysRightsService.hasAdministratorIdentity("target")).thenReturn(true);
        assertThat(sysRightsFacade.doList("target").getData().isCanCreate()).isFalse();
    }

    @Test
    void businessReferenceBlocksDeletionOfAnOtherwiseUnusedOrganization() {
        authenticate("001");
        var org = new SysOrg();
        org.setSysOrgId("org");
        org.setSysOrgCode("001002");
        when(sysOrgService.getOptById("org")).thenReturn(Optional.of(org));
        var facade = new SysOrgFacade(sysOrgService, sysOrgConvert, sysRightsService, sysRightsExtraService,
                List.of((id, code) -> "org".equals(id) && "001002".equals(code)));

        assertThat(facade.doDeleteById("org").getCode()).isEqualTo(4104);
        verify(sysOrgService, never()).deleteById("org");
    }

    @Test
    void orgTreeRejectsMalformedPathsButAdministratorCanInspectThem() {
        var valid = new SysOrg();
        valid.setSysOrgId("a");
        valid.setSysOrgCode("001");
        var invalid = new SysOrg();
        invalid.setSysOrgId("b");
        invalid.setSysOrgCode("001000");
        var facade = new SysOrgFacade(sysOrgService, sysOrgConvert, sysRightsService, sysRightsExtraService, List.of());
        when(sysOrgService.listOrdered(any())).thenReturn(List.of(valid, invalid));
        when(sysOrgService.getOptById("b")).thenReturn(Optional.of(invalid));

        authenticate("001001");
        assertThat(facade.doGetTree().getData()).singleElement().satisfies(row -> assertThat(row.getSysOrgId()).isEqualTo("a"));
        assertThrows(AccessDeniedException.class, () -> facade.doGetById("b"));
        authenticate("001");
        assertThat(facade.doGetTree().getData()).hasSize(2);
        assertThat(facade.doGetById("b").getCode()).isZero();
    }

    @Test
    void disablesOrganizationBeforeRevokingByItsStoredIdAndNeverRestoresGrants() throws NoSuchMethodException {
        authenticate("001001");
        var facade = new SysOrgFacade(sysOrgService, sysOrgConvert, sysRightsService, sysRightsExtraService, List.of());
        var transaction = SysOrgFacade.class.getMethod("doEnabledById", SysOrgEnabledParam.class)
                .getAnnotation(Transactional.class);
        assertThat(transaction.isolation()).isEqualTo(Isolation.SERIALIZABLE);
        var org = new SysOrg();
        org.setSysOrgId("Dept");
        org.setSysOrgCode("001001");
        var input = new SysOrgEnabledParam();
        input.setSysOrgId("DEPT");
        input.setEnabled(false);
        when(sysOrgService.getOptById("DEPT")).thenReturn(Optional.of(org));
        when(sysOrgService.updateEnabledById(org, false)).thenReturn(false, true);
        when(sysOrgService.updateEnabledById(org, true)).thenReturn(true);

        assertThat(facade.doEnabledById(input).getCode()).isEqualTo(4103);
        verifyNoInteractions(sysRightsExtraService);
        assertThat(facade.doEnabledById(input).getData()).isFalse();
        var calls = inOrder(sysOrgService, sysRightsExtraService);
        calls.verify(sysOrgService, times(2)).updateEnabledById(org, false);
        calls.verify(sysRightsExtraService).deleteBySysOrgId("Dept");
        input.setEnabled(true);
        assertThat(facade.doEnabledById(input).getData()).isTrue();
        verifyNoMoreInteractions(sysRightsExtraService);
        verifyNoInteractions(sysRightsService);
    }

    @Test
    void protectsCurrentOrganizationAndPropagatesRevocationFailureForRollback() {
        authenticate("001001");
        var facade = new SysOrgFacade(sysOrgService, sysOrgConvert, sysRightsService, sysRightsExtraService, List.of());
        var org = new SysOrg();
        org.setSysOrgId("org");
        org.setSysOrgCode("001");
        var input = new SysOrgEnabledParam();
        input.setSysOrgId("org");
        input.setEnabled(false);
        when(sysOrgService.getOptById("org")).thenReturn(Optional.of(org));
        assertThrows(AccessDeniedException.class, () -> facade.doEnabledById(input));
        verify(sysOrgService, never()).updateEnabledById(any(), any());
        verifyNoInteractions(sysRightsExtraService);

        authenticate("001");
        assertThrows(AccessDeniedException.class, () -> facade.doEnabledById(input));
        assertThrows(AccessDeniedException.class, () -> facade.doDeleteById("org"));
        verifyNoInteractions(sysRightsService, sysRightsExtraService);
        org.setSysOrgCode("001001");
        when(sysOrgService.updateEnabledById(org, false)).thenReturn(true);
        var failure = new IllegalStateException("撤销失败");
        doThrow(failure).when(sysRightsExtraService).deleteBySysOrgId("org");
        assertThat(assertThrows(IllegalStateException.class, () -> facade.doEnabledById(input))).isSameAs(failure);
    }

    @Test
    void assignsCodesFromHistoryAndRejectsInvalidHierarchy() {
        authenticate("001001");
        var facade = new SysOrgFacade(sysOrgService, sysOrgConvert, sysRightsService, sysRightsExtraService, List.of());
        var input = new SysOrgCreateParam();
        input.setSysOrgName("子部门");
        input.setSysOrgType(SysOrgTypeEnum.COMPANY);
        input.setParentId("outside");
        var outside = new SysOrg();
        outside.setSysOrgCode("002");
        when(sysOrgService.getOptById("outside")).thenReturn(Optional.of(outside));
        assertThrows(AccessDeniedException.class, () -> facade.doCreate(input));
        SysOrg parent = new SysOrg();
        parent.setSysOrgCode("001");
        parent.setSysOrgId("org");
        parent.setSysOrgType(SysOrgTypeEnum.DEPARTMENT);
        input.setParentId("ORG");
        when(sysOrgService.getOptById("ORG")).thenReturn(Optional.of(parent));
        assertThat(facade.doCreate(input).getCode()).isEqualTo(4110);
        input.setSysOrgType(SysOrgTypeEnum.DEPARTMENT);
        when(sysOrgService.getMaxSysOrgCodeByParentId("org")).thenReturn("001999", "001009");
        when(sysOrgService.listActiveCodesByParentId("org")).thenReturn(siblingCodes("001", Set.of()));
        when(sysOrgService.save(any())).thenReturn(true);
        assertThat(facade.doCreate(input).getCode()).isEqualTo(4113);
        assertThat(facade.doCreate(input).getCode()).isZero();
        verify(sysOrgService).listActiveCodesByParentId("org");
        var inserted = ArgumentCaptor.forClass(SysOrg.class);
        verify(sysOrgService).save(inserted.capture());
        assertThat(inserted.getValue().getSysOrgCode()).isEqualTo("001010");
        assertThat(inserted.getValue().getParentId()).isEqualTo("org");
        assertThat(inserted.getValue().getEnabled()).isTrue();
    }

    @Test
    void separatesInvalidOrgCodesFromDepthAndRootConstraints() {
        authenticate("001");
        var facade = new SysOrgFacade(sysOrgService, sysOrgConvert, sysRightsService, sysRightsExtraService, List.of());
        var input = new SysOrgCreateParam();
        input.setSysOrgType(SysOrgTypeEnum.DEPARTMENT);
        input.setParentId("missing");
        assertThat(facade.doCreate(input).getCode()).isEqualTo(4004);

        input.setParentId("org");
        var parent = new SysOrg();
        parent.setSysOrgId("org");
        parent.setSysOrgType(SysOrgTypeEnum.COMPANY);
        when(sysOrgService.getOptById("org")).thenReturn(Optional.of(parent));
        for (String code : List.of("000", "001000", "001A01", "001".repeat(17))) {
            parent.setSysOrgCode(code);
            var result = facade.doCreate(input);
            assertThat(result.getCode()).as(code).isEqualTo(5103);
            assertThat(result.getMessage()).isEqualTo("上级组织编码异常");
        }
        parent.setSysOrgCode("001".repeat(16));
        assertThat(facade.doCreate(input).getCode()).isEqualTo(4112);
        verify(sysOrgService, never()).getMaxSysOrgCodeByParentId(any());
        verify(sysOrgService, never()).save(any());
    }

    @Test
    void rejectsInvalidHistoricalMaximumBeforeAllocatingAnOrgCode() {
        authenticate("001");
        var facade = new SysOrgFacade(sysOrgService, sysOrgConvert, sysRightsService, sysRightsExtraService, List.of());
        var input = new SysOrgCreateParam();
        input.setSysOrgType(SysOrgTypeEnum.COMPANY);
        input.setParentId("org");
        var parent = new SysOrg();
        parent.setSysOrgId("org");
        parent.setSysOrgType(SysOrgTypeEnum.COMPANY);
        parent.setSysOrgCode("001");
        when(sysOrgService.getOptById("org")).thenReturn(Optional.of(parent));
        for (String code : List.of("00", "001", "001000", "00100A", "002001", "001001001")) {
            when(sysOrgService.getMaxSysOrgCodeByParentId("org")).thenReturn(code);
            var result = facade.doCreate(input);
            assertThat(result.getCode()).as(code).isEqualTo(5103);
            assertThat(result.getMessage()).isEqualTo("同级组织编码异常");
        }
        verify(sysOrgService, never()).save(any());
    }

    @ParameterizedTest
    @CsvSource({"001,,001001", "001001,,001001001", "001,001003,001004", "001,001998,001999"})
    void allocatesChildCodesFromHistory(String parentCode, String maximum, String expected) {
        authenticate("001");
        var facade = new SysOrgFacade(sysOrgService, sysOrgConvert, sysRightsService, sysRightsExtraService, List.of());
        var input = new SysOrgCreateParam();
        input.setSysOrgType(SysOrgTypeEnum.COMPANY);
        input.setParentId("org");
        var parent = new SysOrg();
        parent.setSysOrgId("org");
        parent.setSysOrgType(SysOrgTypeEnum.COMPANY);
        parent.setSysOrgCode(parentCode);
        when(sysOrgService.getOptById("org")).thenReturn(Optional.of(parent));
        when(sysOrgService.getMaxSysOrgCodeByParentId(input.getParentId())).thenReturn(maximum);
        when(sysOrgService.save(any())).thenReturn(true);

        assertThat(facade.doCreate(input).getCode()).isZero();
        var inserted = ArgumentCaptor.forClass(SysOrg.class);
        verify(sysOrgService).save(inserted.capture());
        assertThat(inserted.getValue().getSysOrgCode()).isEqualTo(expected);
        verify(sysOrgService, never()).listActiveCodesByParentId(any());
    }

    private static List<String> siblingCodes(String prefix, Set<Integer> released) {
        return IntStream.rangeClosed(1, 999).filter(i -> !released.contains(i))
                .mapToObj(i -> prefix + String.format(Locale.ROOT, "%03d", i)).toList();
    }

    @ParameterizedTest
    @CsvSource({"1,001001", "512,001512", "999,001999"})
    void reusesOnlyFreeChildNumberAfterReachingLimit(int released, String expected) {
        authenticate("001");
        var facade = new SysOrgFacade(sysOrgService, sysOrgConvert, sysRightsService, sysRightsExtraService, List.of());
        var input = new SysOrgCreateParam();
        input.setSysOrgType(SysOrgTypeEnum.COMPANY);
        input.setParentId("org");
        var parent = new SysOrg();
        parent.setSysOrgId("org");
        parent.setSysOrgCode("001");
        parent.setSysOrgType(SysOrgTypeEnum.COMPANY);
        when(sysOrgService.getOptById("org")).thenReturn(Optional.of(parent));
        when(sysOrgService.getMaxSysOrgCodeByParentId("org")).thenReturn("001999");
        when(sysOrgService.listActiveCodesByParentId("org")).thenReturn(siblingCodes("001", Set.of(released)));
        when(sysOrgService.save(any())).thenReturn(true);

        assertThat(facade.doCreate(input).getCode()).isZero();
        var inserted = ArgumentCaptor.forClass(SysOrg.class);
        verify(sysOrgService).save(inserted.capture());
        assertThat(inserted.getValue().getParentId()).isEqualTo("org");
        assertThat(inserted.getValue().getSysOrgCode()).isEqualTo(expected);
    }

    @Test
    void fillsSmallestGapUnderActualParentAndReportsConcurrentAllocation() {
        authenticate("001001");
        var facade = new SysOrgFacade(sysOrgService, sysOrgConvert, sysRightsService, sysRightsExtraService, List.of());
        var parent = new SysOrg();
        parent.setSysOrgId("org");
        parent.setSysOrgCode("001");
        parent.setSysOrgType(SysOrgTypeEnum.COMPANY);
        var input = new SysOrgCreateParam();
        input.setParentId("ORG");
        input.setSysOrgType(SysOrgTypeEnum.DEPARTMENT);
        when(sysOrgService.getOptById("ORG")).thenReturn(Optional.of(parent));
        when(sysOrgService.getMaxSysOrgCodeByParentId("org")).thenReturn("001999");
        when(sysOrgService.listActiveCodesByParentId("org")).thenReturn(siblingCodes("001", Set.of(3, 8)).reversed());
        var cause = new SQLException("Duplicate entry '001003-0' for key 'sys_org.uk_sys_org_code_deleted'", "23000", 1062);
        when(sysOrgService.save(any())).thenReturn(true).thenThrow(new DuplicateKeyException("insert", cause));

        assertThat(facade.doCreate(input).getCode()).isZero();
        assertThat(assertThrows(BusinessException.class, () -> facade.doCreate(input)).getCode()).isEqualTo(4109);
        var inserted = ArgumentCaptor.forClass(SysOrg.class);
        verify(sysOrgService, times(2)).save(inserted.capture());
        assertThat(inserted.getAllValues()).allSatisfy(org -> {
            assertThat(org.getParentId()).isEqualTo("org");
            assertThat(org.getSysOrgCode()).isEqualTo("001003");
        });
    }

    @Test
    void recycledOrganizationPathStartsNewChildrenWithTheNewParentId() {
        authenticate("001");
        var parent = new SysOrg();
        parent.setSysOrgId("new-parent");
        parent.setSysOrgCode("001003");
        parent.setSysOrgType(SysOrgTypeEnum.COMPANY);
        var input = new SysOrgCreateParam();
        input.setSysOrgType(SysOrgTypeEnum.DEPARTMENT);
        input.setParentId("NEW-PARENT");
        when(sysOrgService.getOptById("NEW-PARENT")).thenReturn(Optional.of(parent));
        when(sysOrgService.getMaxSysOrgCodeByParentId("old-parent")).thenReturn("001003987");
        when(sysOrgService.save(any())).thenReturn(true);

        var facade = new SysOrgFacade(sysOrgService, sysOrgConvert, sysRightsService, sysRightsExtraService, List.of());
        assertThat(facade.doCreate(input).getCode()).isZero();
        verify(sysOrgService).getMaxSysOrgCodeByParentId("new-parent");
        var inserted = ArgumentCaptor.forClass(SysOrg.class);
        verify(sysOrgService).save(inserted.capture());
        assertThat(inserted.getValue().getSysOrgCode()).isEqualTo("001003001");
        assertThat(inserted.getValue().getParentId()).isEqualTo("new-parent");
    }

    @Test
    void invalidLiveSiblingBlocksGapReuseEvenWhenEarlierNumbersAreFree() {
        authenticate("001");
        var facade = new SysOrgFacade(sysOrgService, sysOrgConvert, sysRightsService, sysRightsExtraService, List.of());
        var input = new SysOrgCreateParam();
        input.setSysOrgType(SysOrgTypeEnum.COMPANY);
        input.setParentId("org");
        var parent = new SysOrg();
        parent.setSysOrgId("org");
        parent.setSysOrgCode("001");
        parent.setSysOrgType(SysOrgTypeEnum.COMPANY);
        when(sysOrgService.getOptById("org")).thenReturn(Optional.of(parent));
        when(sysOrgService.getMaxSysOrgCodeByParentId("org")).thenReturn("001999");
        for (String code : new String[]{null, "", "000", "002001", "xyz"}) {
            var codes = new ArrayList<>(List.of("001002", "001999"));
            codes.add(code);
            when(sysOrgService.listActiveCodesByParentId("org")).thenReturn(codes);
            var result = facade.doCreate(input);
            assertThat(result.getCode()).isEqualTo(5103);
            assertThat(result.getMessage()).isEqualTo("同级组织编码异常");
        }
        verify(sysOrgService, never()).save(any());
    }

    @Test
    void rejectsMissingParentBeforeCheckingRoleCode() {
        authenticate("001001");
        var facade = new SysRoleFacade(sysRoleService, sysRoleConvert, sysRightsService, sysRoleAuthService);
        var input = new SysRoleCreateParam();
        input.setParentId("role");

        assertThat(facade.doCreate(input).getCode()).isEqualTo(4004);
        verify(sysRoleService).getOptById("role");
        verify(sysRoleService, never()).getMaxSysRoleCodeByParentId(any());
        verify(sysRoleService, never()).save(any());
    }

    @Test
    void allocatesRoleCodeUnderStoredParentAndReportsFailedInsert() {
        authenticate("001001");
        var facade = new SysRoleFacade(sysRoleService, sysRoleConvert, sysRightsService, sysRoleAuthService);
        var input = new SysRoleCreateParam();
        input.setParentId("role");
        var parent = new SysRole();
        parent.setSysRoleId("Role");
        parent.setSysRoleCode("001001");
        when(sysRoleService.getOptById("role")).thenReturn(Optional.of(parent));
        when(sysRoleService.getMaxSysRoleCodeByParentId("Role")).thenReturn("001001003");
        assertThat(facade.doCreate(input).getCode()).isEqualTo(5101);
        var role = ArgumentCaptor.forClass(SysRole.class);
        verify(sysRoleService).save(role.capture());
        assertThat(role.getValue().getParentId()).isEqualTo("Role");
        assertThat(role.getValue().getSysRoleCode()).isEqualTo("001001004");
        verify(sysRoleService, never()).listActiveCodesByParentId(any());
    }

    @Test
    void recreatesRoleWithReleasedCodeAndKeepsAdministratorReserved() {
        authenticate("001");
        var facade = new SysRoleFacade(sysRoleService, sysRoleConvert, sysRightsService, sysRoleAuthService);
        var parent = new SysRole();
        parent.setSysRoleId("parent");
        when(sysRoleService.getOptById("parent")).thenReturn(Optional.of(parent));
        var input = new SysRoleCreateParam();
        input.setParentId("parent");
        for (String code : new String[]{null, "000", "002", "001000", "001X"}) {
            parent.setSysRoleCode(code);
            assertThat(facade.doCreate(input).getCode()).isEqualTo(5103);
        }
        parent.setSysRoleCode("001".repeat(16));
        assertThat(facade.doCreate(input).getCode()).isEqualTo(4112);
        verify(sysRoleService, never()).getMaxSysRoleCodeByParentId(any());
        parent.setSysRoleCode("001");
        when(sysRoleService.getMaxSysRoleCodeByParentId("parent")).thenReturn("001999");
        when(sysRoleService.listActiveCodesByParentId("parent"))
                .thenReturn(siblingCodes("001", Set.of())).thenReturn(siblingCodes("001", Set.of(3, 9)));
        assertThat(facade.doCreate(input).getCode()).isEqualTo(4113);
        var cause = new SQLException("Duplicate entry '001003-0' for key 'sys_role.uk_sys_role_code_deleted'", "23000", 1062);
        when(sysRoleService.save(any())).thenAnswer(call -> {
            SysRole role = call.getArgument(0);
            assertThat(role.getSysRoleId()).isNull();
            assertThat(role.getSysRoleCode()).isEqualTo("001003");
            role.setSysRoleId("new-id");
            return true;
        }).thenThrow(new DuplicateKeyException("insert", cause));
        assertThat(facade.doCreate(input).getData()).isEqualTo("new-id");
        assertThat(assertThrows(BusinessException.class, () -> facade.doCreate(input)).getCode()).isEqualTo(4109);
        verifyNoInteractions(sysRightsService, sysRoleAuthService);
    }

    @Test
    void parentCaseOnlyChangesDoNotMoveTheRoleOrReplaceItsStoredParent() {
        authenticate("001001");
        var facade = new SysRoleFacade(sysRoleService, sysRoleConvert, sysRightsService, sysRoleAuthService);
        var parent = new SysRole();
        parent.setSysRoleId("role");
        parent.setSysRoleCode("001001");
        var child = new SysRole();
        child.setSysRoleId("child");
        child.setSysRoleCode("001001001");
        child.setParentId("ROLE");
        when(sysRoleService.getOptById("child")).thenReturn(Optional.of(child));
        when(sysRoleService.updateById(child)).thenReturn(true);
        var input = new SysRoleUpdateParam();
        input.setSysRoleId("child");
        input.setParentId("Role");

        assertThat(facade.doUpdateById(input).getCode()).isZero();
        assertThat(child.getParentId()).isEqualTo("ROLE");
        verify(sysRoleService, never()).listOrdered(any());
        verifyNoInteractions(sysRoleAuthService);
        when(sysRoleService.listSelfAndChildren("role")).thenReturn(List.of(parent, child));
        assertThat(facade.doGetTree().getData().getLast().getParentId()).isEqualTo("role");
    }

    @Test
    void blocksRoleDeletionUntilGrantsAreRemoved() {
        authenticate("001");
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

    @ParameterizedTest
    @CsvSource({"001,001001", "001001,001001002"})
    void nobodyCanMoveAnExistingRole(String caller, String code) throws ReflectiveOperationException {
        authenticate(caller);
        var facade = new SysRoleFacade(sysRoleService, sysRoleConvert, sysRightsService, sysRoleAuthService);
        var child = new SysRole();
        child.setSysRoleId("child");
        child.setParentId("role");
        child.setSysRoleCode(code);
        when(sysRoleService.getOptById("child")).thenReturn(Optional.of(child));
        var input = new SysRoleUpdateParam();
        input.setSysRoleId("child");
        input.setSysRoleName("Updated");
        for (String parent : List.of("missing", "child", "descendant", "another")) {
            input.setParentId(parent);
            assertThat(facade.doUpdateById(input).getCode()).isEqualTo(4022);
        }
        assertThat(child.getSysRoleName()).isNull();
        verify(sysRoleService, never()).updateById(any(SysRole.class));
        verify(sysRoleService, never()).listOrdered(any());
        verifyNoInteractions(sysRoleAuthService);
        input.setParentId(null);
        assertThat(facade.doUpdateById(input).getCode()).isEqualTo(4103);
        when(sysRoleService.updateById(child)).thenReturn(true);
        assertThat(facade.doUpdateById(input).getCode()).isZero();
        assertThat(child.getSysRoleName()).isEqualTo("Updated");
        assertThat(child.getParentId()).isEqualTo("role");
        assertThat(child.getSysRoleCode()).isEqualTo(code);
        assertThat(SysRoleFacade.class.getMethod("doUpdateById", SysRoleUpdateParam.class)
                .getAnnotation(Transactional.class).isolation()).isEqualTo(Isolation.DEFAULT);
    }

    @Test
    void administratorCannotModifyOrDeleteRootRole() {
        authenticate("001");
        var facade = new SysRoleFacade(sysRoleService, sysRoleConvert, sysRightsService, sysRoleAuthService);
        var root = new SysRole();
        root.setSysRoleId("role");
        root.setSysRoleCode("001");
        when(sysRoleService.getOptById("role")).thenReturn(Optional.of(root));
        var input = new SysRoleUpdateParam();
        input.setSysRoleId("role");
        assertThrows(AccessDeniedException.class, () -> facade.doUpdateById(input));
        assertThrows(AccessDeniedException.class, () -> facade.doDeleteById("role"));
        verifyNoInteractions(sysRoleAuthService);
    }

    @Test
    void disabledPermissionsCanOnlyBeReleasedAndChildrenMustReleaseFirst() {
        authenticate("001");
        ISysResService sysResService = mock(ISysResService.class);
        var facade = new SysRoleAuthFacade(sysRoleService, sysResService, sysRoleAuthService);
        var target = new SysRole();
        target.setSysRoleId("target");
        target.setParentId("ROLE");
        target.setSysRoleCode("001002");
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
        input.setTreeCode(SysResTreeEnum.SYS_RES_WEB_TREE);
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
        var scope = facade.doGetTree("target", SysResTreeEnum.SYS_RES_WEB_TREE).getData();
        assertThat(scope.getSelectableIds()).isEmpty();
        assertThat(scope.getGrantedIds()).containsExactly("menu");
        input.setSysResIds(List.of());
        when(sysRoleAuthService.existsByParentRoleCodeAndSysResIds("001002", Set.of("menu"))).thenReturn(true, false);
        assertThat(facade.doSave(input).getCode()).isEqualTo(4104);
        verify(sysRoleAuthService, never()).deleteById(any());
        var failure = assertThrows(BusinessException.class, () -> facade.doSave(input));
        assertThat(failure.getCode()).isEqualTo(5101);
        when(sysRoleAuthService.deleteById("grant")).thenReturn(true);
        assertThat(facade.doSave(input).getCode()).isZero();
        verify(sysRoleAuthService, times(2)).deleteById("grant");
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EnableTransactionManagement(proxyTargetClass = true)
    static class RoleAuthTransactionConfig {
    }

    @Test
    void rollsBackPriorRevocationWhenANewGrantIsNotWritten() {
        authenticate("001");
        var child = new SysRole();
        child.setSysRoleId("child");
        child.setParentId("role");
        child.setSysRoleCode("001002");
        when(sysRoleService.getOptById("child")).thenReturn(Optional.of(child));
        var resources = mock(ISysResService.class);
        var menus = List.of("old", "new").stream().map(id -> {
            var menu = new SysResNode();
            menu.setSysResId(id);
            menu.setSysResType(SysResTypeEnum.MENU);
            menu.setEnabled(true);
            menu.setChildren(new ArrayList<>());
            return menu;
        }).toList();
        when(resources.getTreeByRootId(anyString())).thenReturn(new SysResTree("tree", menus));
        var grant = new SysRoleAuth();
        grant.setSysRoleAuthId("grant");
        grant.setSysResId("old");
        when(sysRoleAuthService.listBySysRoleId("child")).thenReturn(List.of(grant));
        when(sysRoleAuthService.deleteById("grant")).thenReturn(true);
        when(sysRoleAuthService.save(any())).thenReturn(false);
        var request = new SysRoleAuthSaveParam();
        request.setTreeCode(SysResTreeEnum.SYS_RES_WEB_TREE);
        request.setSysRoleId("child");
        request.setSysResIds(List.of("new"));

        var transactions = mock(PlatformTransactionManager.class);
        var status = mock(TransactionStatus.class);
        when(transactions.getTransaction(any())).thenReturn(status);
        try (var context = new AnnotationConfigApplicationContext()) {
            context.register(RoleAuthTransactionConfig.class);
            context.registerBean(PlatformTransactionManager.class, () -> transactions);
            context.registerBean(SysRoleAuthFacade.class,
                    () -> new SysRoleAuthFacade(sysRoleService, resources, sysRoleAuthService));
            context.refresh();
            var facade = context.getBean(SysRoleAuthFacade.class);
            assertThat(assertThrows(BusinessException.class, () -> facade.doSave(request)).getCode()).isEqualTo(5101);
            var writes = inOrder(sysRoleAuthService, transactions);
            writes.verify(sysRoleAuthService).deleteById("grant");
            writes.verify(sysRoleAuthService).save(any());
            writes.verify(transactions).rollback(status);
            verify(transactions, never()).commit(any());
        }
    }

    @Test
    void usesDatabaseRoleAndResourceIdsAndLoadsGrantsOncePerSave() {
        authenticate("001001");
        var resources = mock(ISysResService.class);
        var facade = new SysRoleAuthFacade(sysRoleService, resources, sysRoleAuthService);
        var role = new SysRole();
        role.setSysRoleId("Child");
        role.setParentId("ROLE");
        role.setSysRoleCode("001001002");
        when(sysRoleService.getOptById("CHILD")).thenReturn(Optional.of(role));
        var menu = new SysResNode();
        menu.setSysResType(SysResTypeEnum.MENU);
        menu.setSysResId("Menu");
        menu.setEnabled(true);
        menu.setChildren(new ArrayList<>());
        when(resources.getTreeByRootId(anyString())).thenReturn(new SysResTree("tree", List.of(menu)));
        var inherited = new SysRoleAuth();
        inherited.setSysResId("MENU");
        var owned = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
        owned.add(inherited.getSysResId());
        when(sysRoleAuthService.listSysResIdsBySysRoleId("role")).thenReturn(owned);
        var otherTree = new SysRoleAuth();
        otherTree.setSysResId("other");
        var orphan = new SysRoleAuth();
        orphan.setSysRoleAuthId("orphan");
        when(sysRoleAuthService.listBySysRoleId("Child")).thenReturn(List.of(otherTree, orphan));
        when(sysRoleAuthService.save(any())).thenReturn(true);
        var request = new SysRoleAuthSaveParam();
        request.setTreeCode(SysResTreeEnum.SYS_RES_WEB_TREE);
        request.setSysRoleId("CHILD");
        request.setSysResIds(List.of("Menu"));

        assertThat(facade.doSave(request).getCode()).isZero();
        verify(sysRoleAuthService).listBySysRoleId("Child");
        var saved = ArgumentCaptor.forClass(SysRoleAuth.class);
        verify(sysRoleAuthService).save(saved.capture());
        assertThat(saved.getValue().getSysRoleId()).isEqualTo("Child");
        assertThat(saved.getValue().getSysResId()).isEqualTo("Menu");
        assertThat(saved.getValue().getSysRoleCode()).isEqualTo("001001002");
        verify(sysRoleAuthService, never()).existsByParentRoleCodeAndSysResIds(any(), any());

        request.setSysResIds(List.of("MENU"));
        assertThrows(AccessDeniedException.class, () -> facade.doSave(request));
        verify(sysRoleAuthService, never()).deleteById(any());
        inherited.setSysRoleAuthId("stored");
        when(sysRoleAuthService.listBySysRoleId("Child")).thenReturn(List.of(inherited, otherTree));
        when(sysRoleAuthService.deleteById("stored")).thenReturn(true);
        request.setSysResIds(List.of());
        assertThat(facade.doSave(request).getCode()).isZero();
        verify(sysRoleAuthService).existsByParentRoleCodeAndSysResIds("001001002", Set.of("Menu"));
        verify(sysRoleAuthService).deleteById("stored");
        verify(sysRoleAuthService, times(3)).listBySysRoleId("Child");
        verify(sysRoleAuthService, never()).listBySysRoleId("CHILD");
    }

    @Test
    void ordinaryRoleCannotDelegateGlobalAccountManagementEvenWhenItOwnsTheResource() {
        authenticate("001001");
        var resources = mock(ISysResService.class);
        var facade = new SysRoleAuthFacade(sysRoleService, resources, sysRoleAuthService);
        var child = new SysRole();
        child.setSysRoleId("child");
        child.setParentId("role");
        child.setSysRoleCode("001001001");
        when(sysRoleService.getOptById("child")).thenReturn(Optional.of(child));
        var resource = new SysResNode();
        resource.setSysResType(SysResTypeEnum.BUTTON);
        resource.setPermission("Admin:Rights:SysUser:ManageAll");
        resource.setSysResId("manage");
        resource.setEnabled(true);
        resource.setChildren(new ArrayList<>());
        when(resources.getTreeByRootId(anyString())).thenReturn(new SysResTree("root", List.of(resource)));
        when(sysRoleAuthService.listSysResIdsBySysRoleId("role")).thenReturn(Set.of("manage"));
        var request = new SysRoleAuthSaveParam();
        request.setTreeCode(SysResTreeEnum.SYS_RES_WEB_TREE);
        request.setSysRoleId("child");
        request.setSysResIds(List.of("manage"));

        assertThat(facade.doGetTree("child", request.getTreeCode()).getData().getSelectableIds()).isEmpty();
        assertThrows(AccessDeniedException.class, () -> facade.doSave(request));
        verify(sysRoleAuthService, never()).save(any());
    }

    @Test
    void checksManagementAccessAndUserExistenceBeforeLoadingAssignments() {
        authenticate("001001");
        assertThat(sysRightsFacade.doList("missing").getCode()).isEqualTo(4004);
        var calls = inOrder(sysUserService);
        calls.verify(sysUserService).existsBySysUserId("missing");
        verify(sysUserService, never()).getOptById(any());
        verifyNoInteractions(sysRightsService, sysRoleService, sysOrgService, sysRightsExtraService);
    }

    @Test
    void rejectsDuplicateAssignmentAndExtraOrganizationsBeforeInsert() {
        authenticate("001");
        var sysUser = new SysUser();
        sysUser.setSysUserId("user");
        var role = new SysRole();
        role.setSysRoleId("child");
        role.setSysRoleCode("001001002");
        role.setEnabled(true);
        var org = new SysOrg();
        org.setSysOrgId("dept");
        org.setSysOrgCode("001001");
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
        role.setEnabled(true);
        when(sysRoleService.getOptById("CHILD")).thenReturn(Optional.of(role));
        input.setSysRoleId("CHILD");
        assertThat(sysRightsFacade.doCreate(input).getCode()).isEqualTo(4114);
        input.setSysRoleId("child");
        org.setSysOrgCode("001000");
        assertThat(sysRightsFacade.doCreate(input).getCode()).isEqualTo(5103);
        verify(sysRightsService).existsByLogicalKey("user", "dept", "child");
        verify(sysRightsService, never()).listAssignmentsBySysUserId(any());
        verify(sysRightsService, never()).save(any());
        verifyNoInteractions(sysRightsExtraService);
    }

    @Test
    void allowsAllActionsOnInScopeDescendantIdentities() {
        authenticate("001001");
        var target = new SysRights();
        target.setSysRightsId("right");
        target.setSysUserId("user");
        target.setSysRoleId("CHILD");
        target.setSysOrgId("ORG");
        target.setDataScope(DataScopeEnum.SELF);
        var role = new SysRole();
        role.setSysRoleId("child");
        role.setSysRoleCode("001001002001");
        role.setParentId("intermediate");
        role.setEnabled(true);
        var org = new SysOrg();
        org.setSysOrgId("org");
        org.setSysOrgCode("001");
        org.setEnabled(true);
        when(sysRightsService.getOptById("RIGHT")).thenReturn(Optional.of(target));
        when(sysRoleService.getOptById("CHILD")).thenReturn(Optional.of(role));
        when(sysOrgService.getOptById("ORG")).thenReturn(Optional.of(org));
        var update = new SysRightsUpdateParam();
        update.setSysRightsId("RIGHT");
        update.setDataScope(DataScopeEnum.SELF);
        update.setExtraOrgIds(List.of());
        var status = new SysRightsEnabledParam();
        status.setSysRightsId("RIGHT");
        status.setEnabled(true);

        var current = new SysRights();
        current.setDataScope(DataScopeEnum.SUBTREE);
        when(sysRightsService.getOptById("id")).thenReturn(Optional.of(current));
        when(sysRightsService.updateById(target)).thenReturn(true);
        when(sysRightsService.updateEnabledById(target, true)).thenReturn(true);
        assertThat(sysRightsFacade.doUpdateById(update).getCode()).isZero();
        assertThat(sysRightsFacade.doEnabledById(status).getCode()).isZero();
        status.setEnabled(false);
        when(sysRightsService.updateEnabledById(target, false)).thenReturn(true);
        assertThat(sysRightsFacade.doEnabledById(status).getCode()).isZero();
        when(sysRightsService.deleteById("right")).thenReturn(true);
        assertThat(sysRightsFacade.doDeleteById("RIGHT").getCode()).isZero();
        verify(sysRightsService, times(4)).hasAdministratorIdentity("user");
    }

    @Test
    void administratorCanInspectAndRemoveAnExtraWithMissingOrganizationId() {
        authenticate("001");
        var assignment = new SysRights();
        assignment.setSysRightsId("right");
        assignment.setSysUserId("user");
        assignment.setSysRoleId("child");
        assignment.setSysOrgId("dept");
        assignment.setDataScope(DataScopeEnum.SELF);
        var orphan = new SysRightsExtra();
        orphan.setSysRightsId("right");
        orphan.setSysRightsExtraId("orphan");
        var role = new SysRole();
        role.setSysRoleId("child");
        role.setSysRoleCode("001001002");
        role.setEnabled(true);
        var org = new SysOrg();
        org.setSysOrgId("dept");
        org.setSysOrgCode("001");
        org.setEnabled(true);
        when(sysUserService.existsBySysUserId("user")).thenReturn(true);
        when(sysRightsService.listAssignmentsBySysUserId("user")).thenReturn(List.of(assignment));
        when(sysRightsService.getOptById("right")).thenReturn(Optional.of(assignment));
        when(sysRightsExtraService.listBySysRightsIds(List.of("right"))).thenReturn(List.of(orphan));
        when(sysRoleService.getOptById("child")).thenReturn(Optional.of(role));
        when(sysOrgService.getOptById("dept")).thenReturn(Optional.of(org));

        var row = sysRightsFacade.doList("user").getData().getItems().getFirst();
        assertThat(row.getExtraOrgIds()).containsOnlyNulls();
        var enable = new SysRightsEnabledParam();
        enable.setSysRightsId("right");
        enable.setEnabled(true);
        assertThat(sysRightsFacade.doEnabledById(enable).getCode()).isEqualTo(4114);
        verify(sysRightsService, never()).updateEnabledById(assignment, true);
        when(sysRightsService.deleteById("right")).thenReturn(true);
        when(sysRightsExtraService.deleteById("orphan")).thenReturn(true);
        assertThat(sysRightsFacade.doDeleteById("right").getCode()).isZero();
        verify(sysRightsExtraService).deleteById("orphan");
    }

    @Test
    void persistsValidatedExtraIdsAndCodesAndOnlyWritesChangedGrants() {
        authenticate("001");
        var user = new SysUser();
        user.setSysUserId("user");
        var role = new SysRole();
        role.setSysRoleId("role");
        role.setSysRoleCode("001001002");
        role.setEnabled(true);
        var home = new SysOrg();
        home.setSysOrgId("home");
        home.setSysOrgCode("001");
        home.setEnabled(true);
        var warehouse = new SysOrg();
        warehouse.setSysOrgId("Warehouse");
        warehouse.setSysOrgCode("001002");
        warehouse.setEnabled(true);
        var office = new SysOrg();
        office.setSysOrgId("Office");
        office.setSysOrgCode("001003");
        office.setEnabled(true);
        when(sysUserService.getOptById("user")).thenReturn(Optional.of(user));
        when(sysRoleService.getOptById("role")).thenReturn(Optional.of(role));
        when(sysOrgService.getOptById("home")).thenReturn(Optional.of(home));
        when(sysOrgService.listByIds(List.of("Warehouse"))).thenReturn(List.of(warehouse));
        when(sysRightsService.save(any())).thenAnswer(call -> {
            SysRights created = call.getArgument(0);
            created.setSysRightsId("right");
            return true;
        });
        when(sysRightsExtraService.save(any())).thenReturn(true);
        var create = new SysRightsCreateParam();
        create.setSysUserId("user");
        create.setSysOrgId("home");
        create.setSysRoleId("role");
        create.setDataScope(DataScopeEnum.SELF);
        create.setExtraOrgIds(List.of("Warehouse"));
        assertThat(sysRightsFacade.doCreate(create).getData()).isEqualTo("right");
        verify(sysOrgService).listByIds(create.getExtraOrgIds());
        var saved = ArgumentCaptor.forClass(SysRights.class);
        verify(sysRightsService).save(saved.capture());
        var kept = ArgumentCaptor.forClass(SysRightsExtra.class);
        verify(sysRightsExtraService).save(kept.capture());
        assertThat(kept.getValue().getSysRightsId()).isEqualTo("right");
        assertThat(kept.getValue().getSysOrgId()).isEqualTo("Warehouse");
        assertThat(kept.getValue().getSysOrgCode()).isEqualTo("001002");

        var removed = new SysRightsExtra();
        removed.setSysRightsExtraId("old");
        removed.setSysOrgId("oldOrg");
        when(sysRightsExtraService.listBySysRightsIds(List.of("right"))).thenReturn(List.of(kept.getValue(), removed));
        when(sysRightsExtraService.deleteById("old")).thenReturn(true);
        when(sysRightsService.getOptById("right")).thenReturn(Optional.of(saved.getValue()));
        when(sysRightsService.updateById(saved.getValue())).thenReturn(true);
        var update = new SysRightsUpdateParam();
        update.setSysRightsId("right");
        update.setDataScope(DataScopeEnum.SELF);
        update.setExtraOrgIds(List.of("Office", "Warehouse"));
        when(sysOrgService.listByIds(update.getExtraOrgIds())).thenReturn(List.of(warehouse, office));
        assertThat(sysRightsFacade.doUpdateById(update).getData()).isEqualTo("right");
        verify(sysOrgService).listByIds(update.getExtraOrgIds());
        verify(sysRightsExtraService).deleteById("old");
        var grants = ArgumentCaptor.forClass(SysRightsExtra.class);
        verify(sysRightsExtraService, times(2)).save(grants.capture());
        assertThat(grants.getValue().getSysRightsId()).isEqualTo("right");
        assertThat(grants.getValue().getSysOrgId()).isEqualTo("Office");
        assertThat(grants.getValue().getSysOrgCode()).isEqualTo("001003");
        office.setEnabled(false);
        assertThat(sysRightsFacade.doUpdateById(update).getCode()).isEqualTo(4114);
        verify(sysRightsService).updateById(saved.getValue());
    }

    @Test
    void historicalIdsResolveToSelectableKeysWhileSubmittedExtraIdsRemainStrict() {
        authenticate("001001");
        var manager = new SysRights();
        manager.setDataScope(DataScopeEnum.ALL);
        var assignment = new SysRights();
        assignment.setSysRightsId("right");
        assignment.setSysUserId("user");
        assignment.setSysRoleId("CHILD");
        assignment.setSysOrgId("DEPT");
        assignment.setDataScope(DataScopeEnum.SELF);
        var extra = new SysRightsExtra();
        extra.setSysRightsId("RIGHT");
        extra.setSysOrgId("EXTRA");
        var role = new SysRole();
        role.setSysRoleId("child");
        role.setSysRoleCode("001001002");
        role.setParentId("ROLE");
        role.setEnabled(true);
        var org = new SysOrg();
        org.setSysOrgId("dept");
        org.setSysOrgCode("001001");
        org.setEnabled(true);
        var extraOrg = new SysOrg();
        extraOrg.setSysOrgId("extra");
        extraOrg.setSysOrgCode("001002");
        extraOrg.setEnabled(true);
        when(sysUserService.existsBySysUserId("user")).thenReturn(true);
        when(sysRightsService.getOptById("id")).thenReturn(Optional.of(manager));
        when(sysRightsService.getOptById("right")).thenReturn(Optional.of(assignment));
        when(sysRightsService.listAssignmentsBySysUserId("user")).thenReturn(List.of(assignment));
        when(sysRightsExtraService.listBySysRightsIds(List.of("right"))).thenReturn(List.of(extra));
        when(sysOrgService.listAssignmentOptions(any())).thenReturn(List.of(org, extraOrg));
        when(sysRoleService.listAssignmentOptions(any())).thenReturn(List.of(role));
        when(sysRoleService.getOptById("CHILD")).thenReturn(Optional.of(role));
        when(sysOrgService.getOptById("DEPT")).thenReturn(Optional.of(org));
        when(sysOrgService.listByIds(any())).thenReturn(List.of(extraOrg));

        var options = sysRightsFacade.doList("user").getData();
        assertThat(options.getRoles()).hasSize(1);
        var row = options.getItems().getFirst();
        assertThat(row.getSysRoleId()).isEqualTo("child");
        assertThat(row.getSysOrgId()).isEqualTo("dept");
        assertThat(row.getExtraOrgIds()).containsExactly("extra");
        var status = new SysRightsEnabledParam();
        status.setSysRightsId("right");
        status.setEnabled(true);
        when(sysRightsService.updateEnabledById(assignment, true)).thenReturn(true);
        assertThat(sysRightsFacade.doEnabledById(status).getCode()).isZero();

        var update = new SysRightsUpdateParam();
        update.setSysRightsId("right");
        update.setDataScope(DataScopeEnum.SELF);
        update.setExtraOrgIds(List.of("EXTRA"));
        assertThat(sysRightsFacade.doUpdateById(update).getCode()).isEqualTo(4114);
        update.setExtraOrgIds(row.getExtraOrgIds());
        when(sysRightsService.updateById(assignment)).thenReturn(true);
        assertThat(sysRightsFacade.doUpdateById(update).getCode()).isZero();
        verify(sysRightsExtraService, never()).deleteById(any());
        verify(sysRightsExtraService, never()).save(any());

        extraOrg.setSysOrgCode("001000");
        assertThrows(AccessDeniedException.class, () -> sysRightsFacade.doEnabledById(status));
        authenticate("001");
        assertThat(sysRightsFacade.doEnabledById(status).getCode()).isEqualTo(5103);
        assertThat(sysRightsFacade.doList("user").getData().getOrgs()).hasSize(1);
    }

    @Test
    void assignmentChecksParentRoleOrgAndScopeBeforeSaving() {
        authenticate("001001");
        var role = new SysRole();
        role.setSysRoleId("child");
        role.setSysRoleCode("001001002");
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
        role.setSysRoleCode("001002001");
        assertThrows(AccessDeniedException.class, () -> sysRightsFacade.doCreate(input));
        role.setSysRoleCode("001001002");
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
        authenticate("001001", hasExtra ? Set.of("001001", "002") : Set.of());
        var sysUser = new SysUser();
        sysUser.setSysUserId("user");
        var sysRole = new SysRole();
        sysRole.setSysRoleId("child");
        sysRole.setSysRoleCode("001001002");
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
