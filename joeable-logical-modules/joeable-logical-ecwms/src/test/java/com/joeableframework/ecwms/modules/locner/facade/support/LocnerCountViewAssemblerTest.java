package com.joeableframework.ecwms.modules.locner.facade.support;

import com.joeableframework.ecwms.common.enums.LocnerCountMethodEnum;
import com.joeableframework.ecwms.common.enums.LocnerCountStatusEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.directory.AuditNameResolver;
import com.joeableframework.ecwms.modules.basedata.directory.BusinessDirectory;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.IPackService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuService;
import com.joeableframework.ecwms.modules.basedata.service.IWareBinService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseService;
import com.joeableframework.ecwms.modules.locner.convert.LocnerCountConvert;
import com.joeableframework.ecwms.modules.locner.convert.LocnerCountItemConvert;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerCount;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerCountItem;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import com.joeableframework.security.principal.LoginUserDetails;
import com.joeableframework.security.util.SecurityUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LocnerCountViewAssemblerTest {

    @Mock private LocnerCountRoundTracker rounds;
    @Mock private IWarehouseService warehouses;
    @Mock private IWareBinService bins;
    @Mock private ISkuService skus;
    @Mock private IPackService packs;
    @Mock private ICustomerService customers;
    @Mock private IStockItemService stocks;
    @Mock private DataAccessScope access;
    @Mock private AuditNameResolver auditNames;
    @Mock private BusinessDirectory directory;
    @Spy private LocnerCountConvert convert = Mappers.getMapper(LocnerCountConvert.class);
    @Spy private LocnerCountItemConvert itemConvert = Mappers.getMapper(LocnerCountItemConvert.class);
    @InjectMocks private LocnerCountViewAssembler views;

    @Test
    void blindCounterSeesOnlyPhysicalReadingOnBothSurfacesEvenWhenAuthorizedToReview() {
        var user = mock(LoginUserDetails.class);
        when(user.getSysUserId()).thenReturn("worker");
        var count = new LocnerCount();
        count.setLocnerCountMethod(LocnerCountMethodEnum.BLIND);
        count.setWarehouseId("warehouse");
        count.setLocnerCountId("sheet");
        count.setLocnerCountStatus(LocnerCountStatusEnum.PLANNED);
        var line = new LocnerCountItem();
        line.setStockItemId("balance");
        line.setCountGroupId("group");
        line.setWareBinId("bin");
        line.setSkuId("sku");
        line.setStockQty(BigDecimal.TEN);
        line.setGroupQty(BigDecimal.ONE);
        when(rounds.items("sheet")).thenReturn(List.of(line));
        when(access.hasPermission("Ecwms:Locner:Count:Settle")).thenReturn(true);
        try (var session = mockStatic(SecurityUtil.class)) {
            session.when(SecurityUtil::requireLoginUser).thenReturn(user);
            assertThat(views.detail(count, null, true).getGroups()).isEmpty();
            count.setCounterId("worker");
            for (boolean web : List.of(true, false)) {
                var result = views.detail(count, null, web);
                assertThat(result.getHistory()).isNull();
                assertThat(result.getGroups()).singleElement().satisfies(group -> {
                    assertThat(group.getStockQty()).isNull();
                    assertThat(group.getSources()).isNull();
                    assertThat(group.getGroupQty()).isEqualByComparingTo("1");
                });
            }
        }
        verifyNoInteractions(stocks);
    }
}
