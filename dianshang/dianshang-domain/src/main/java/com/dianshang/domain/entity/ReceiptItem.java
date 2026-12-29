package com.dianshang.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

/**
 * 收货质检行
 */
@TableName("receipt_item")
public class ReceiptItem {

    /** 质检行ID */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 到货批次ID */
    private Long batchId;

    /** 采购单行ID */
    private Long poItemId;

    /** 商品ID */
    private Long skuId;

    /** 本批到货数(点数) */
    private Integer arrivedQty;

    /** 本批合格数 */
    private Integer qualifiedQty;

    /** 本批破损数 */
    private Integer damagedQty;

    /** 备注 */
    private String remark;

    /** 质检时间 */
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
