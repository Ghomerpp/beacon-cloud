package com.dianshang.service.offer;

import com.dianshang.domain.dto.offer.ImportResult;

/**
 * 1688 采集数据导入：读取 data/json_1688/*.json 写入 supplier 与 offer_1688
 */
public interface OfferImportService {

    ImportResult importAll();
}
