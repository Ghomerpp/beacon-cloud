package com.dianshang.domain.dto.product;

import com.dianshang.domain.dto.purchase.SkuSourceView;

import java.math.BigDecimal;

/**
 * 商品列表视图（含主图、可用库存、默认货源）
 */
public class SkuView {

    private Long id;
    private String skuCode;
    private String name;
    private String category;
    private String spec;
    private String unit;
    private Boolean customFlag;
    private Integer safetyStock;
    private BigDecimal referencePrice;
    private Boolean sellable;
    private String status;
    /** 主图路径（相对 data/images，经 /images/** 访问） */
    private String imagePath;
    /** 各仓可用库存合计 */
    private Integer availableStock;
    private SkuSourceView defaultSource;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSkuCode() {
        return skuCode;
    }

    public void setSkuCode(String skuCode) {
        this.skuCode = skuCode;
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

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public Boolean getCustomFlag() {
        return customFlag;
    }

    public void setCustomFlag(Boolean customFlag) {
        this.customFlag = customFlag;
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

    public Boolean getSellable() {
        return sellable;
    }

    public void setSellable(Boolean sellable) {
        this.sellable = sellable;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public Integer getAvailableStock() {
        return availableStock;
    }

    public void setAvailableStock(Integer availableStock) {
        this.availableStock = availableStock;
    }

    public SkuSourceView getDefaultSource() {
        return defaultSource;
    }

    public void setDefaultSource(SkuSourceView defaultSource) {
        this.defaultSource = defaultSource;
    }
}
