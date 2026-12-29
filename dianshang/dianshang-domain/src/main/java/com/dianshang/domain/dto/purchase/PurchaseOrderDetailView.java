package com.dianshang.domain.dto.purchase;

import com.dianshang.domain.entity.PurchaseOrder;

import java.util.List;

/**
 * 采购单详情视图（单头 + 行 + 供应商名）
 */
public class PurchaseOrderDetailView {

    private PurchaseOrder order;
    private String shopName;
    private List<PurchaseOrderItemView> items;

    public PurchaseOrder getOrder() {
        return order;
    }

    public void setOrder(PurchaseOrder order) {
        this.order = order;
    }

    public String getShopName() {
        return shopName;
    }

    public void setShopName(String shopName) {
        this.shopName = shopName;
    }

    public List<PurchaseOrderItemView> getItems() {
        return items;
    }

    public void setItems(List<PurchaseOrderItemView> items) {
        this.items = items;
    }
}
