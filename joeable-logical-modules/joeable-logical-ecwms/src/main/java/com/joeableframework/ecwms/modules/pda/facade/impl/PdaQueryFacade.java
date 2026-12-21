package com.joeableframework.ecwms.modules.pda.facade.impl;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.service.ISkuPackService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuService;
import com.joeableframework.ecwms.modules.basedata.service.IWareBinService;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaHit;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaPack;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaPosition;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaProduct;
import com.joeableframework.ecwms.modules.pda.facade.IPdaQueryFacade;
import com.joeableframework.ecwms.modules.pda.facade.support.PdaPositionCapacityAssembler;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRow;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PdaQueryFacade implements IPdaQueryFacade {

    private final DataAccessScope dataAccessScope;
    private final LocnerCountGuard locnerCountGuard;
    private final IStockItemService stockService;
    private final IWareBinService binService;
    private final ISkuService skuService;
    private final ISkuPackService packService;
    private final PdaPositionCapacityAssembler pdaPositionCapacityAssembler;

    private void check(StockPageQuery query) {
        dataAccessScope.requireWarehouse(query.getWarehouseId());
        locnerCountGuard.checkRead(query.getWarehouseId());
        if (query.getPageSize() > 500) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "每页最多查询 500 条");
        }
    }

    @Override
    public R<List<PdaHit>> doScan(String warehouseId, String keyword) {
        if (keyword == null || keyword.isBlank() || keyword.length() > 100) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请扫描有效的条码");
        }
        var query = new StockPageQuery();
        query.setWarehouseId(warehouseId);
        query.setKeyword(keyword);
        query.setExact(true);
        query.setPage(1);
        query.setPageSize(100);
        check(query);
        var hits = new ArrayList<PdaHit>();
        if (dataAccessScope.hasPermission("Ecwms:Pda:Query:Sku")) {
            PageResult<PdaProduct> page;
            do {
                page = skuService.listProducts(query);
                for (var sku : page.getItems()) {
                    hits.add(new PdaHit("SKU", sku.getSkuId(), sku.getSkuCode(), sku.getSkuName(), sku.getEntrusterName()));
                }
                query.setPage(query.getPage() + 1);
            } while (!page.getItems().isEmpty() && hits.size() < page.getTotal());
        }
        query.setPage(1);
        if (dataAccessScope.hasPermission("Ecwms:Pda:Query:Bin")) {
            for (var bin : binService.listPositions(query).getItems()) {
                hits.add(new PdaHit("BIN", bin.getWareBinId(), bin.getWareBinCode(), bin.getWareBinName(), null));
            }
        }
        if (dataAccessScope.hasPermission("Ecwms:Pda:Query:Pallet")) {
            query.setPalletOnly(true);
            query.setPageSize(1);
            if (!stockService.listDetails(query).getItems().isEmpty()) {
                hits.add(new PdaHit("PALLET", keyword, keyword, null, null));
            }
        }
        if (dataAccessScope.hasPermission("Ecwms:Pda:Query:Stock")) {
            matchStoredCodes(query, hits);
        }
        return R.ok(hits);
    }

    /** 只有库存查询权限时，也可扫描本仓有结存的条码；不扩大商品或库位档案权限。 */
    private void matchStoredCodes(StockPageQuery query, List<PdaHit> hits) {
        Set<String> seen = new HashSet<>();
        for (var hit : hits) {
            seen.add(hit.getKind() + "/" + hit.getId());
        }
        query.setPalletOnly(false);
        query.setPage(1);
        query.setPageSize(100);
        var keyword = query.getKeyword();
        PageResult<StockRow> result;
        do {
            result = stockService.listDetails(query);
            for (var row : result.getItems()) {
                boolean pallet = keyword.equals(row.getPalletNo());
                boolean bin = keyword.equals(row.getWareBinCode()) || keyword.equals(row.getWareBinBarcode());
                if (pallet && seen.add("PALLET/" + keyword)) {
                    hits.add(new PdaHit("PALLET", keyword, keyword, null, null));
                }
                if (bin && seen.add("BIN/" + row.getWareBinId())) {
                    hits.add(new PdaHit("BIN", row.getWareBinId(), row.getWareBinCode(), row.getWareZoneName(), null));
                }
                if (Boolean.TRUE.equals(row.getSkuMatched()) && seen.add("SKU/" + row.getSkuId())) {
                    hits.add(new PdaHit("SKU", row.getSkuId(), row.getSkuCode(), row.getSkuName(), row.getEntrusterName()));
                }
            }
            query.setPage(query.getPage() + 1);
        } while (!result.getItems().isEmpty() && (long) (query.getPage() - 1) * query.getPageSize() < result.getTotal());
    }

    @Override
    public R<PageResult<StockRow>> doStock(StockPageQuery query) {
        check(query);
        if (query.getPalletNo() != null) {
            query.setExact(true);
        }
        return R.ok(stockService.listDetails(query));
    }

    @Override
    public R<PageResult<StockRow>> doPallet(StockPageQuery query) {
        query.setPalletOnly(true);
        return doStock(query);
    }

    @Override
    public R<PageResult<StockRow>> doWorkStock(StockPageQuery query) {
        query.setStockStage(StockStageEnum.STORED);
        query.setExact(true);
        return doStock(query);
    }

    @Override
    public R<PageResult<PdaProduct>> doSku(StockPageQuery query) {
        dataAccessScope.requireWarehouse(query.getWarehouseId());
        if (query.getPageSize() > 500) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "每页最多查询 500 条");
        }
        var products = skuService.listProducts(query);
        var ids = products.getItems().stream().map(PdaProduct::getSkuId).toList();
        var packs = packService.listPacks(ids).stream().collect(Collectors.groupingBy(PdaPack::getSkuId));
        products.getItems().forEach(sku -> sku.setPacks(packs.getOrDefault(sku.getSkuId(), List.of())));
        return R.ok(products);
    }

    @Override
    public R<PageResult<PdaPosition>> doBin(StockPageQuery query) {
        check(query);
        var page = binService.listPositions(query);
        pdaPositionCapacityAssembler.fill(query.getWarehouseId(), page.getItems());
        return R.ok(page);
    }

    @Override
    public R<PageResult<PdaPosition>> doWorkBin(StockPageQuery query) {
        dataAccessScope.requireWarehouse(query.getWarehouseId());
        if (query.getKeyword() == null || query.getKeyword().isBlank()) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请扫描目标库位");
        }
        query.setExact(true);
        return R.ok(binService.listPositions(query));
    }
}
