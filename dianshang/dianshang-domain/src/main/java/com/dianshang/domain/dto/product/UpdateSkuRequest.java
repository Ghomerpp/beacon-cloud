package com.dianshang.domain.dto.product;

import java.math.BigDecimal;

/**
 * 编辑 SKU 请求：名称/类目/规格/安全库存/参考售价/启停用
 */
public class UpdateSkuRequest {

    private String name;
    private String category;
    private String spec;
    /** 安全库存（必填，非负整数） */
    private Integer safetyStock;
    /** 参考售价（可空） */
    private BigDecimal referencePrice;
    /** 状态：ACTIVE / DISABLED */
    private String status;
    /** 总可用库存（可空；与当前总库存不同时视为修改库存，需二级密码） */
    private Integer availableStock;
    /** 二级密码（仅修改库存时需要） */
    private String secondaryPassword;

    public Integer getAvailableStock() {
        return availableStock;
    }

    public void setAvailableStock(Integer availableStock) {
        this.availableStock = availableStock;
    }

    public String getSecondaryPassword() {
        return secondaryPassword;
    }

    public void setSecondaryPassword(String secondaryPassword) {
        this.secondaryPassword = secondaryPassword;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getSpec() {
        return spec;
    }

    public void setSpec(String spec) {
        this.spec = spec;
    }

    public Integer getSafetyStock() {
        return safetyStock;
    }

    public void setSafetyStock(Integer safetyStock) {
        this.safetyStock = safetyStock;
    }

    public BigDecimal getReferencePrice() {
        return referencePrice;
    }

    public void setReferencePrice(BigDecimal referencePrice) {
        this.referencePrice = referencePrice;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
