package com.dianshang.domain.dto.offer;

import java.math.BigDecimal;

/**
 * 1688 货源池商品视图（含店铺与是否已建档）
 */
public class OfferPoolView {

    private String offerId;
    private String title;
    private BigDecimal priceMin;
    private BigDecimal priceMax;
    private Integer moq;
    private String unit;
    private String mainImageUrl;
    /** 本地已下载主图（相对 data/images），无则为 null */
    private String localImage;
    private String category;
    private String sourceUrl;
    private String supplierId;
    private String shopName;
    private String companyName;
    private String location;
    /** 是否已建档为内部 SKU */
    private Boolean bound;
    /** 已建档时对应的 SKU 编码 */
    private String boundSkuCode;

    public String getOfferId() {
        return offerId;
    }

    public void setOfferId(String offerId) {
        this.offerId = offerId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public BigDecimal getPriceMin() {
        return priceMin;
    }

    public void setPriceMin(BigDecimal priceMin) {
        this.priceMin = priceMin;
    }

    public BigDecimal getPriceMax() {
        return priceMax;
    }

    public void setPriceMax(BigDecimal priceMax) {
        this.priceMax = priceMax;
    }

    public Integer getMoq() {
        return moq;
    }

    public void setMoq(Integer moq) {
        this.moq = moq;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public String getMainImageUrl() {
        return mainImageUrl;
    }

    public void setMainImageUrl(String mainImageUrl) {
        this.mainImageUrl = mainImageUrl;
    }

    public String getLocalImage() {
        return localImage;
    }

    public void setLocalImage(String localImage) {
        this.localImage = localImage;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getSourceUrl() {
        return sourceUrl;
    }

    public void setSourceUrl(String sourceUrl) {
        this.sourceUrl = sourceUrl;
    }

    public String getSupplierId() {
        return supplierId;
    }

    public void setSupplierId(String supplierId) {
        this.supplierId = supplierId;
    }

    public String getShopName() {
        return shopName;
    }

    public void setShopName(String shopName) {
        this.shopName = shopName;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public Boolean getBound() {
        return bound;
    }

    public void setBound(Boolean bound) {
        this.bound = bound;
    }

    public String getBoundSkuCode() {
        return boundSkuCode;
    }

    public void setBoundSkuCode(String boundSkuCode) {
        this.boundSkuCode = boundSkuCode;
    }
}
