package com.dianshang.domain.dto.offer;

/**
 * 从 1688 货源池一键建档 SKU 请求
 */
public class CreateSkuFromOfferRequest {

    /** 1688 商品ID */
    private String offerId;

    /** 内部商品名称（不填则取 1688 标题前 60 字） */
    private String name;

    /** 安全库存（不填默认 0，避免批量建档后触发大量低库存预警） */
    private Integer safetyStock;

    /** 同一货源重复建档：true 表示即使已建档也再新建一个 SKU */
    private Boolean force;

    public Boolean getForce() {
        return force;
    }

    public void setForce(Boolean force) {
        this.force = force;
    }

    public String getOfferId() {
        return offerId;
    }

    public void setOfferId(String offerId) {
        this.offerId = offerId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getSafetyStock() {
        return safetyStock;
    }

    public void setSafetyStock(Integer safetyStock) {
        this.safetyStock = safetyStock;
    }
}
