package com.dianshang.domain.dto.purchase;

import java.math.BigDecimal;

/**
 * 创建采购单的行请求
 */
public class CreatePurchaseOrderItem {

    /** 商品ID */
    private Long skuId;

    /** 1688商品ID（不传则取默认货源） */
    private String offerId;

    /** 采购数量 */
    private Integer quantity;

    /** 采购单价（不传则取货源价） */
    private BigDecimal unitPrice;

    public Long getSkuId() {
        return skuId;
    }

    public void setSkuId(Long skuId) {
        this.skuId = skuId;
    }

    public String getOfferId() {
        return offerId;
    }

    public void setOfferId(String offerId) {
        this.offerId = offerId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }
}
