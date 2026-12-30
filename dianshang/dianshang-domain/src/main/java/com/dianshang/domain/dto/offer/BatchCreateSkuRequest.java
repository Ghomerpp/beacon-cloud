package com.dianshang.domain.dto.offer;

/**
 * 批量从货源池建档 SKU 请求
 */
public class BatchCreateSkuRequest {

    /** 建档数量（1~200） */
    private Integer count;

    public Integer getCount() {
        return count;
    }

    public void setCount(Integer count) {
        this.count = count;
    }
}
