package com.joeableframework.ecwms.modules.basedata.service.impl;

import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaProduct;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Sku;
import com.joeableframework.ecwms.modules.basedata.mapper.SkuMapper;
import com.joeableframework.ecwms.modules.basedata.service.ISkuService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;

@Service
public class SkuService extends CrudService<SkuMapper, Sku> implements ISkuService {

    @Override
    public boolean existsLocinOrStockReference(String skuId) {
        return getBaseMapper().existsLocinOrStockReference(skuId);
    }

    @Override
    public boolean existsByEntrusterId(String entrusterId) {
        return exists(Wrappers.<Sku>lambdaQuery().eq(Sku::getEntrusterId, entrusterId));
    }

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<Sku> listPage(SkuPageQuery query, List<String> skuIds, Map<String, Object> attributes) {
        var filter = Wrappers.<Sku>lambdaQuery()
                .in(!skuIds.isEmpty(), Sku::getSkuId, skuIds)
                .eq(StringUtils.hasText(query.getEntrusterId()), Sku::getEntrusterId, query.getEntrusterId())
                .like(StringUtils.hasText(query.getSkuCode()), Sku::getSkuCode, query.getSkuCode())
                .like(StringUtils.hasText(query.getCustomerSkuCode()), Sku::getCustomerSkuCode, query.getCustomerSkuCode())
                .like(StringUtils.hasText(query.getSkuName()), Sku::getSkuName, query.getSkuName())
                .eq(StringUtils.hasText(query.getCountryCode()), Sku::getCountryCode, query.getCountryCode())
                .like(StringUtils.hasText(query.getBrandName()), Sku::getBrandName, query.getBrandName())
                .like(StringUtils.hasText(query.getHsCode()), Sku::getHsCode, query.getHsCode())
                .eq(StringUtils.hasText(query.getSkuCostType()), Sku::getSkuCostType, query.getSkuCostType())
                .eq(query.getExpiryType() != null, Sku::getExpiryType, query.getExpiryType())
                .eq(query.getEnabled() != null, Sku::getEnabled, query.getEnabled())
                .ge(query.getCreateTimeStart() != null, Sku::getCreateTime, query.getCreateTimeStart())
                .orderByDesc(Sku::getCreateTime, Sku::getSkuId);
        // 查询精度到秒，创建时间带毫秒，截止秒也应完整计入。
        if (query.getCreateTimeEnd() != null) {
            filter.lt(Sku::getCreateTime, query.getCreateTimeEnd().plusSeconds(1));
        }
        // 路径仅由配置解析，路径和值分别绑定，数值按数值比较以兼容 1 和 1.0。
        attributes.forEach((key, value) -> {
            if (value instanceof Number number) {
                filter.apply("JSON_EXTRACT(sku_ext_json, {0}) = {1}", "$." + key, number);
            } else {
                filter.apply("JSON_UNQUOTE(JSON_EXTRACT(sku_ext_json, {0})) = {1}", "$." + key, value.toString());
            }
        });
        return listPage(query, filter);
    }

    @Override
    public boolean existsByPackId(String packId) {
        return exists(Wrappers.<Sku>lambdaQuery().eq(Sku::getPackId, packId));
    }

    @Override
    public boolean updateEnabledById(Sku entity, Boolean enabled) {
        return updateFieldsById(entity, fields -> fields.set(Sku::getEnabled, enabled));
    }

    @Override
    public boolean deleteByIdAndVersion(Sku entity) {
        return delete(Wrappers.<Sku>lambdaQuery().eq(Sku::getSkuId, entity.getSkuId())
                .eq(Sku::getVersion, entity.getVersion()));
    }

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<BaseOption> listOptions(BaseOptionQuery query) {
        var page = getBaseMapper().selectOptions(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    public PageResult<BaseOption> listServedOptions(BaseOptionQuery query) {
        var page = getBaseMapper().selectOptions(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    public PageResult<PdaProduct> listProducts(StockPageQuery query) {
        var page = getBaseMapper().selectProducts(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }
}
