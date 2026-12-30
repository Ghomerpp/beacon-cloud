package com.dianshang.domain.dto.purchase;

/**
 * 确认收货结束请求：记录供应商/采购申报已发数量（不填默认等于采购数量）
 */
public class FinishReceivingRequest {

    /** 供应商/采购申报已发数量 */
    private Integer supplierClaimedQty;

    public Integer getSupplierClaimedQty() {
        return supplierClaimedQty;
    }

    public void setSupplierClaimedQty(Integer supplierClaimedQty) {
        this.supplierClaimedQty = supplierClaimedQty;
    }
}
