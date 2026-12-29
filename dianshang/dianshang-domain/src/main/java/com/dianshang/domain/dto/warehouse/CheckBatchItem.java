package com.dianshang.domain.dto.warehouse;

/**
 * 质检明细行：合格数 + 破损数 必须等于到货数
 */
public class CheckBatchItem {

    /** 收货质检行ID */
    private Long receiptItemId;

    /** 合格数量 */
    private Integer qualifiedQty;

    /** 破损数量 */
    private Integer damagedQty;

    /** 备注 */
    private String remark;

    public Long getReceiptItemId() {
        return receiptItemId;
    }

    public void setReceiptItemId(Long receiptItemId) {
        this.receiptItemId = receiptItemId;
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
}
