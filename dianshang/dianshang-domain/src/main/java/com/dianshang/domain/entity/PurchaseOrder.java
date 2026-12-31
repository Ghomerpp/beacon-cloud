package com.dianshang.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 采购单
 */
@TableName("purchase_order")
public class PurchaseOrder {

    /** 采购单ID */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 采购单号 */
    private String poNo;

    /** 供应商ID */
    private Long supplierId;

    /** 状态：DRAFT(待下单)/ORDERED(已下单待支付)/PAID(已支付)/PARTIAL(部分到货)/RECEIVED(已收齐)/SHORT_CLOSED(短收结束)/SETTLED(已对账结算)/CLOSED */
    private String status;

    /** 1688模拟订单号 */
    private String platformOrderNo;

    /** 采购单总金额 */
    private BigDecimal totalAmount;

    /** 1688订单已支付金额(模拟拉取) */
    private BigDecimal paidAmount;

    /** 供应商/采购申报已发数量(收货结束时填写) */
    private Integer supplierClaimedQty;

    /** 快递单号(支付后模拟生成) */
    private String logisticsNo;

    /** 创建人 */
    private Long createdBy;

    /** 1688下单时间 */
    private LocalDateTime orderedAt;

    /** 1688支付时间 */
    private LocalDateTime paidAt;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPoNo() {
        return poNo;
    }

    public void setPoNo(String poNo) {
        this.poNo = poNo;
    }

    public Long getSupplierId() {
        return supplierId;
    }

    public void setSupplierId(Long supplierId) {
        this.supplierId = supplierId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getPlatformOrderNo() {
        return platformOrderNo;
    }

    public void setPlatformOrderNo(String platformOrderNo) {
        this.platformOrderNo = platformOrderNo;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public BigDecimal getPaidAmount() {
        return paidAmount;
    }

    public void setPaidAmount(BigDecimal paidAmount) {
        this.paidAmount = paidAmount;
    }

    public Integer getSupplierClaimedQty() {
        return supplierClaimedQty;
    }

    public void setSupplierClaimedQty(Integer supplierClaimedQty) {
        this.supplierClaimedQty = supplierClaimedQty;
    }

    public String getLogisticsNo() {
        return logisticsNo;
    }

    public void setLogisticsNo(String logisticsNo) {
        this.logisticsNo = logisticsNo;
    }

    public Long getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(Long createdBy) {
        this.createdBy = createdBy;
    }

    public LocalDateTime getOrderedAt() {
        return orderedAt;
    }

    public void setOrderedAt(LocalDateTime orderedAt) {
        this.orderedAt = orderedAt;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

}
