package com.dianshang.service.offer;

import com.dianshang.domain.dto.offer.BatchCreateSkuResult;
import com.dianshang.domain.dto.offer.OfferPoolPage;
import com.dianshang.domain.dto.product.SkuView;

/**
 * 1688 货源池：浏览真实采集的 1688 商品，把选中的货源一键建档为内部 SKU
 */
public interface OfferPoolService {

    /** 分页查询货源池（keyword 按标题模糊；onlyUnbound 只看未建档） */
    OfferPoolPage list(String keyword, boolean onlyUnbound, int page, int size);

    /** 从某个 1688 商品一键建档为 SKU（绑定默认货源、复制图片、建 0 库存记录） */
    SkuView createSku(String offerId, String name, Integer safetyStock);

    /** 批量把未建档的 1688 商品建档为 SKU */
    BatchCreateSkuResult batchCreate(int count);
}
