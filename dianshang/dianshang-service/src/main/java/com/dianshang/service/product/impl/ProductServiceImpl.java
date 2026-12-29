package com.dianshang.service.product.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dianshang.domain.dto.product.SkuView;
import com.dianshang.domain.dto.purchase.SkuSourceView;
import com.dianshang.domain.entity.Sku;
import com.dianshang.domain.entity.SkuImage;
import com.dianshang.domain.entity.Stock;
import com.dianshang.domain.mapper.SkuImageMapper;
import com.dianshang.domain.mapper.SkuMapper;
import com.dianshang.domain.mapper.StockMapper;
import com.dianshang.service.product.ProductService;
import com.dianshang.service.purchase.PurchaseService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class ProductServiceImpl implements ProductService {

    private final SkuMapper skuMapper;
    private final SkuImageMapper skuImageMapper;
    private final StockMapper stockMapper;
    private final PurchaseService purchaseService;

    public ProductServiceImpl(SkuMapper skuMapper,
                              SkuImageMapper skuImageMapper,
                              StockMapper stockMapper,
                              PurchaseService purchaseService) {
        this.skuMapper = skuMapper;
        this.skuImageMapper = skuImageMapper;
        this.stockMapper = stockMapper;
        this.purchaseService = purchaseService;
    }

    @Override
    public List<SkuView> listSkus() {
        List<Sku> skus = skuMapper.selectList(new LambdaQueryWrapper<Sku>().orderByAsc(Sku::getId));
        List<SkuView> views = new ArrayList<>();
        for (Sku sku : skus) {
            SkuView view = new SkuView();
            view.setId(sku.getId());
            view.setSkuCode(sku.getSkuCode());
            view.setName(sku.getName());
            view.setCategory(sku.getCategory());
            view.setSpec(sku.getSpec());
            view.setUnit(sku.getUnit());
            view.setCustomFlag(sku.getCustomFlag());
            view.setSafetyStock(sku.getSafetyStock());
            view.setReferencePrice(sku.getReferencePrice());
            view.setSellable(sku.getSellable());
            view.setStatus(sku.getStatus());

            List<SkuImage> images = skuImageMapper.selectList(new LambdaQueryWrapper<SkuImage>()
                    .eq(SkuImage::getSkuId, sku.getId())
                    .orderByDesc(SkuImage::getIsPrimary)
                    .orderByAsc(SkuImage::getId));
            if (!images.isEmpty()) {
                view.setImagePath(images.get(0).getImagePath());
            }

            List<Stock> stocks = stockMapper.selectList(new LambdaQueryWrapper<Stock>().eq(Stock::getSkuId, sku.getId()));
            int available = 0;
            for (Stock stock : stocks) {
                available += stock.getAvailable() == null ? 0 : stock.getAvailable();
            }
            view.setAvailableStock(available);

            List<SkuSourceView> sources = purchaseService.listSourcesBySku(sku.getId());
            if (!sources.isEmpty()) {
                view.setDefaultSource(sources.get(0));
            }
            views.add(view);
        }
        return views;
    }
}
