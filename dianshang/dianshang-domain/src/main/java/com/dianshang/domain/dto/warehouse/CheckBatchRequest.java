package com.dianshang.domain.dto.warehouse;

import java.util.List;

/**
 * 批次质检请求
 */
public class CheckBatchRequest {

    private List<CheckBatchItem> items;

    public List<CheckBatchItem> getItems() {
        return items;
    }

    public void setItems(List<CheckBatchItem> items) {
        this.items = items;
    }
}
