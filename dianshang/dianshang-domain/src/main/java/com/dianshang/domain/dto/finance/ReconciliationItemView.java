package com.dianshang.domain.dto.finance;

import java.math.BigDecimal;

/**
 * 对账明细行视图（含商品名称）
 */
public class ReconciliationItemView {

    private Long id;
    private Long reconId;
    private Long poItemId;
    private Long skuId;
    private String skuCode;
    private String skuName;
    private String unit;
    private Integer orderedQty;
    private Integer receivedQty;
    private Integer qualifiedQty;
    private Integer damagedQty;
    private Integer missingQty;
    private BigDecimal unitPrice;
    private BigDecimal payableAmount;
    private BigDecimal deductionAmount;
    private String diffType;
    private String handleWay;
    private String remark;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getReconId() {
        return reconId;
    }

    public void setReconId(Long reconId) {
        this.reconId = reconId;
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

    public Integer getReceivedQty() {
        return receivedQty;
    }

    public void setReceivedQty(Integer receivedQty) {
        this.receivedQty = receivedQty;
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

    public Integer getMissingQty() {
        return missingQty;
    }

    public void setMissingQty(Integer missingQty) {
        this.missingQty = missingQty;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public BigDecimal getPayableAmount() {
        return payableAmount;
    }

    public void setPayableAmount(BigDecimal payableAmount) {
        this.payableAmount = payableAmount;
    }

    public BigDecimal getDeductionAmount() {
        return deductionAmount;
    }

    public void setDeductionAmount(BigDecimal deductionAmount) {
        this.deductionAmount = deductionAmount;
    }

    public String getDiffType() {
        return diffType;
    }

    public void setDiffType(String diffType) {
        this.diffType = diffType;
    }

    public String getHandleWay() {
        return handleWay;
    }

    public void setHandleWay(String handleWay) {
        this.handleWay = handleWay;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
