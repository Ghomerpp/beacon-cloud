package com.dianshang.domain.dto.warehouse;

/**
 * 到货批次明细行：登记到货时直接录入到货数量与损耗数量（合格数=到货-损耗）
 */
public class CreateArrivalBatchItem {

    /** 采购单行ID */
    private Long poItemId;

    /** 本批到货数量 */
    private Integer arrivedQty;

    /** 本批损耗数量（可空，默认 0） */
    private Integer damagedQty;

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

    public Integer getDamagedQty() {
        return damagedQty;
    }

    public void setDamagedQty(Integer damagedQty) {
        this.damagedQty = damagedQty;
    }
}
