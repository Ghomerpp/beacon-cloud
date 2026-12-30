package com.dianshang.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;

/**
 * 对账明细(含差异)
 */
@TableName("reconciliation_item")
public class ReconciliationItem {

    /** 对账明细ID */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 对账单ID */
    private Long reconId;

    /** 采购单行ID */
    private Long poItemId;

    /** 商品ID */
    private Long skuId;

    /** 采购数量 */
    private Integer orderedQty;

    /** 累计到货数量 */
    private Integer receivedQty;

    /** 累计合格数量 */
    private Integer qualifiedQty;

    /** 累计破损数量 */
    private Integer damagedQty;

    /** 未发数量(采购数-到货数) */
    private Integer missingQty;

    /** 采购单价 */
    private BigDecimal unitPrice;

    /** 应付金额(合格数×单价) */
    private BigDecimal payableAmount;

    /** 扣减金额((破损+未发)×单价) */
    private BigDecimal deductionAmount;

    /** 差异类型：NONE/DAMAGED/MISSING/MIXED */
    private String diffType;

    /** 处理方式(仅跟进标记，不影响金额)：DEDUCT(扣减不付)/CLAIM(标记索赔) */
    private String handleWay;

    /** 备注 */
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
