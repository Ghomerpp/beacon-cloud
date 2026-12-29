package com.dianshang.service.product;

import com.dianshang.domain.dto.product.SkuView;

import java.util.List;

/**
 * 商品与货源
 */
public interface ProductService {

    /** 商品列表（含主图、可用库存合计、默认货源与供应商） */
    List<SkuView> listSkus();
}
