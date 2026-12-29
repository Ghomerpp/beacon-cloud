package com.dianshang.domain.dto.warehouse;

/**
 * 到货批次明细行
 */
public class CreateArrivalBatchItem {

    /** 采购单行ID */
    private Long poItemId;

    /** 本批到货数量 */
    private Integer arrivedQty;

    public Long getPoItemId() {
        return poItemId;
    }

    public void setPoItemId(Long poItemId) {
        this.poItemId = poItemId;
    }

    public Integer getArrivedQty() {
        return arrivedQty;
    }

    public void setArrivedQty(Integer arrivedQty) {
        this.arrivedQty = arrivedQty;
    }
}
