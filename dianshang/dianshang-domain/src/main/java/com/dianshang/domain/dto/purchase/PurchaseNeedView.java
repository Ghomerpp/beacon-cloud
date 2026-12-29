package com.dianshang.domain.dto.purchase;

import java.time.LocalDateTime;

/**
 * 采购需求视图（含商品与默认货源）
 */
public class PurchaseNeedView {

    private Long id;
    private String needNo;
    private Long skuId;
    private String skuCode;
    private String skuName;
    private String unit;
    private Integer currentStock;
    private Integer safetyStock;
    private Integer suggestQty;
    private String reason;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime closedAt;
    /** 默认货源（可能为空，表示尚未配置货源） */
    private SkuSourceView defaultSource;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNeedNo() {
        return needNo;
    }

    public void setNeedNo(String needNo) {
        this.needNo = needNo;
    }

    public Long getSkuId() {
        return skuId;
    }

    public void setSkuId(Long skuId) {
        this.skuId = skuId;
    }

    public String getSkuCode() {
        return skuCode;
    }

    public void setSkuCode(String skuCode) {
        this.skuCode = skuCode;
    }

    public String getSkuName() {
        return skuName;
    }

    public void setSkuName(String skuName) {
        this.skuName = skuName;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public Integer getCurrentStock() {
        return currentStock;
    }

    public void setCurrentStock(Integer currentStock) {
        this.currentStock = currentStock;
    }

    public Integer getSafetyStock() {
        return safetyStock;
    }

    public void setSafetyStock(Integer safetyStock) {
        this.safetyStock = safetyStock;
    }

    public Integer getSuggestQty() {
        return suggestQty;
    }

    public void setSuggestQty(Integer suggestQty) {
        this.suggestQty = suggestQty;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getClosedAt() {
        return closedAt;
    }

    public void setClosedAt(LocalDateTime closedAt) {
        this.closedAt = closedAt;
    }

    public SkuSourceView getDefaultSource() {
        return defaultSource;
    }

    public void setDefaultSource(SkuSourceView defaultSource) {
        this.defaultSource = defaultSource;
    }
}
