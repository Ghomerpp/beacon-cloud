package com.dianshang.domain.dto.offer;

import java.util.List;

/**
 * 1688 货源池分页结果
 */
public class OfferPoolPage {

    private long total;
    private List<OfferPoolView> records;

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public List<OfferPoolView> getRecords() {
        return records;
    }

    public void setRecords(List<OfferPoolView> records) {
        this.records = records;
    }
}
