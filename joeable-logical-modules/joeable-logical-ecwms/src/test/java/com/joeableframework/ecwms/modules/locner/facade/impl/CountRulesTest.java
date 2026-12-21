package com.joeableframework.ecwms.modules.locner.facade.impl;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.CountAllocationParam;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerCountItem;
import com.joeableframework.ecwms.modules.locner.facade.support.LocnerCountPosting;
import com.joeableframework.ecwms.modules.locner.facade.support.LocnerCountRoundTracker;
import com.joeableframework.ecwms.modules.locner.facade.support.LocnerCountScope;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import com.joeableframework.ecwms.modules.locner.service.ILocnerCountService;
import com.joeableframework.security.principal.LoginUserDetails;
import com.joeableframework.security.util.SecurityUtil;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class CountRulesTest {

    private LocnerCountItem line(String source, String bin, int book, int actual) {
        var row = new LocnerCountItem();
        row.setLocnerCountItemId(source);
        row.setStockItemId(source);
        row.setStockVersion(1L);
        row.setCountGroupId(bin);
        row.setWareBinId(bin);
        row.setWareBinCode(bin);
        row.setSkuId("sku");
        row.setPalletNo("PL001");
        row.setBatchNo("20261218");
        row.setEntrusterId("client");
        row.setShipperId("owner");
        row.setQcStatus(QcStatusEnum.NORMAL);
        row.setQtyUnit("007");
        row.setStockQty(BigDecimal.valueOf(book));
        row.setGroupQty(BigDecimal.valueOf(actual));
        row.setRoundNo(1);
        return row;
    }

    private CountAllocationParam loss(String line, int amount) {
        var loss = new CountAllocationParam();
        loss.setLocnerCountItemId(line);
        loss.setLossQty(BigDecimal.valueOf(amount));
        return loss;
    }

    @Test
    void separateReceiptsHaveOnePhysicalReadingButLossRequiresAnExplicitSource() {
        var one = line("receipt1", "A", 60, 98);
        var two = line("receipt2", "A", 40, 98);
        var group = List.of(one, two);
        assertThat(LocnerCountScope.key(one)).isEqualTo(LocnerCountScope.key(two));
        assertThat(LocnerCountScope.total(group)).isEqualByComparingTo("100");
        assertThat(LocnerCountRoundTracker.needsRecount(group)).isTrue();
        one.setRoundNo(2);
        two.setRoundNo(2);
        assertThat(LocnerCountRoundTracker.needsRecount(group)).isFalse();
        assertThrows(BusinessException.class, () -> LocnerCountPosting.allocate(group, List.of()));
        LocnerCountPosting.allocate(group, List.of(loss("receipt2", 2)));
        assertThat(one.getLossQty()).isEqualByComparingTo("0");
        assertThat(two.getLossQty()).isEqualByComparingTo("2");
    }

    @Test
    void keyPreservesOwnershipQualityAndPallet() {
        var original = line("s", "A", 10, 10);
        var second = line("t", "A", 10, 10);
        second.setShipperId("other");
        assertThat(LocnerCountScope.key(second)).isNotEqualTo(LocnerCountScope.key(original));
        second.setShipperId("owner");
        second.setQcStatus(QcStatusEnum.DEFECTIVE);
        assertThat(LocnerCountScope.key(second)).isNotEqualTo(LocnerCountScope.key(original));
        second.setQcStatus(QcStatusEnum.NORMAL);
        second.setPalletNo("PL002");
        assertThat(LocnerCountScope.key(second)).isNotEqualTo(LocnerCountScope.key(original));
    }

    @Test
    void oppositeVariancesAreNeverNettedOrAllocatedToAnotherBin() {
        var loss = line("one", "A", 100, 90);
        var gain = line("two", "B", 50, 60);
        var both = List.of(loss, gain);
        assertThrows(BusinessException.class, () -> LocnerCountPosting.allocate(both, List.of()));
        assertThrows(BusinessException.class, () -> LocnerCountPosting.allocate(both, List.of(loss("two", 10))));
        assertThrows(BusinessException.class, () -> LocnerCountPosting.allocate(both, List.of(loss("one", 10), loss("extra", 1))));
        assertThrows(BusinessException.class, () -> LocnerCountPosting.allocate(both, List.of(loss("one", 5), loss("one", 5))));
        LocnerCountPosting.allocate(both, List.of(loss("one", 10)));
        assertThat(loss.getLossQty()).isEqualByComparingTo("10");
        assertThat(gain.getLossQty()).isEqualByComparingTo("0");
    }

    @Test
    void liveCountDetectsNewStockMissingSourcesAndVersionsOnlyInAffectedGroups() {
        var one = line("one", "A", 60, 60);
        var two = line("two", "B", 40, 40);
        var three = line("three", "C", 10, 10);
        var four = line("four", "D", 15, 15);
        var changed = line("one", "A", 60, 60);
        changed.setStockVersion(2L);
        var added = line("five", "B", 5, 5);
        assertThat(LocnerCountRoundTracker.changed(List.of(one, two, three, four), List.of(changed, two, added, four)))
                .isEqualTo(Set.of("A", "B", "C"));
    }

    @Test
    void activeBlindTaskBlocksWarehouseAndUnfilteredQueries() {
        var service = mock(ILocnerCountService.class);
        var guard = new LocnerCountGuard(service);
        var user = mock(LoginUserDetails.class);
        when(user.getSysUserId()).thenReturn("operator");
        when(service.exists(any())).thenReturn(true);
        when(service.existsLockedBin("warehouse", "bin")).thenReturn(true);
        try (var security = mockStatic(SecurityUtil.class)) {
            security.when(SecurityUtil::requireLoginUser).thenReturn(user);
            assertThrows(BusinessException.class, () -> guard.checkRead("warehouse"));
            assertThrows(BusinessException.class, () -> guard.checkRead(null));
            assertThrows(BusinessException.class, () -> guard.checkWrite("warehouse", "bin"));
            guard.checkWrite("warehouse", "other");
        }
    }
}
