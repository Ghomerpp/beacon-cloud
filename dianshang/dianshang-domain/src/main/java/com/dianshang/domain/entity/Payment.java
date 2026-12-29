package com.dianshang.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 付款记录
 */
@TableName("payment")
public class Payment {

    /** 付款ID */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 付款单号 */
    private String paymentNo;

    /** 对账单ID */
    private Long reconId;

    /** 采购单ID */
    private Long poId;

    /** 付款金额 */
    private BigDecimal amount;

    /** 状态：PAID(已付款) */
    private String status;

    /** 付款操作人 */
    private Long paidBy;

    /** 付款时间 */
    private LocalDateTime paidAt;

    /** 备注 */
    private String remark;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPaymentNo() {
        return paymentNo;
    }

    public void setPaymentNo(String paymentNo) {
        this.paymentNo = paymentNo;
    }

    public Long getReconId() {
        return reconId;
    }

    public void setReconId(Long reconId) {
        this.reconId = reconId;
    }

    public Long getPoId() {
        return poId;
    }

    public void setPoId(Long poId) {
        this.poId = poId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getPaidBy() {
        return paidBy;
    }

    public void setPaidBy(Long paidBy) {
        this.paidBy = paidBy;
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

}
