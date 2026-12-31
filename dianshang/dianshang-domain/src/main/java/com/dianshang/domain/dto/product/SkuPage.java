package com.dianshang.domain.dto.product;

import java.util.List;

/**
 * 商品分页结果
 */
public class SkuPage {

    private long total;
    private List<SkuView> records;

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public List<SkuView> getRecords() {
        return records;
    }

    public void setRecords(List<SkuView> records) {
        this.records = records;
    }
}
