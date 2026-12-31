package com.dianshang.service.product;

import com.dianshang.domain.dto.product.SkuPage;
import com.dianshang.domain.dto.product.SkuView;
import com.dianshang.domain.dto.product.UpdateSkuRequest;

/**
 * 商品与货源
 */
public interface ProductService {

    /** 商品分页列表（含主图、可用库存合计、默认货源与供应商）；keyword 按名称或 SKU 编码模糊搜索 */
    SkuPage listSkus(String keyword, int page, int size);

    /** 编辑 SKU：名称/类目/规格/安全库存/参考售价/启停用 */
    SkuView updateSku(Long skuId, UpdateSkuRequest request);
}
