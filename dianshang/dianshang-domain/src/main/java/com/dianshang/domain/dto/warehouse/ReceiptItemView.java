package com.dianshang.domain.dto.warehouse;

import java.time.LocalDateTime;

/**
 * 收货质检行视图（含商品信息与采购数量）
 */
public class ReceiptItemView {

    private Long id;
    private Long batchId;
    private Long poItemId;
    private Long skuId;
    private String skuCode;
    private String skuName;
    private String unit;
    /** 对应采购单行的采购数量 */
    private Integer orderedQty;
    /** 采购单行已累计到货数量 */
    private Integer poReceivedQty;
    private Integer arrivedQty;
    private Integer qualifiedQty;
    private Integer damagedQty;
    private String remark;
    private LocalDateTime checkedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getBatchId() {
        return batchId;
    }

    public void setBatchId(Long batchId) {
        this.batchId = batchId;
    }

    public Long getPoItemId() {
        return poItemId;
    }

    public void setPoItemId(Long poItemId) {
        this.poItemId = poItemId;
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

    public Integer getOrderedQty() {
        return orderedQty;
    }

    public void setOrderedQty(Integer orderedQty) {
        this.orderedQty = orderedQty;
    }

    public Integer getPoReceivedQty() {
        return poReceivedQty;
    }

    public void setPoReceivedQty(Integer poReceivedQty) {
        this.poReceivedQty = poReceivedQty;
    }

    public Integer getArrivedQty() {
        return arrivedQty;
    }

    public void setArrivedQty(Integer arrivedQty) {
        this.arrivedQty = arrivedQty;
    }

    public Integer getQualifiedQty() {
        return qualifiedQty;
    }

    public void setQualifiedQty(Integer qualifiedQty) {
        this.qualifiedQty = qualifiedQty;
    }

    public Integer getDamagedQty() {
        return damagedQty;
    }

    public void setDamagedQty(Integer damagedQty) {
        this.damagedQty = damagedQty;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public LocalDateTime getCheckedAt() {
        return checkedAt;
    }

    public void setCheckedAt(LocalDateTime checkedAt) {
        this.checkedAt = checkedAt;
    }
}
