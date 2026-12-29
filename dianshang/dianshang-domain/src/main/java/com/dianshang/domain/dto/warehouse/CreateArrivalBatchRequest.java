package com.dianshang.domain.dto.warehouse;

import java.util.List;

/**
 * 登记到货批次请求
 */
public class CreateArrivalBatchRequest {

    /** 采购单ID */
    private Long poId;

    /** 收货仓库ID */
    private Long warehouseId;

    /** 物流单号（模拟） */
    private String logisticsNo;

    /** 本批到货明细 */
    private List<CreateArrivalBatchItem> items;

    public Long getPoId() {
        return poId;
    }

    public void setPoId(Long poId) {
        this.poId = poId;
    }

    public Long getWarehouseId() {
        return warehouseId;
    }

    public void setWarehouseId(Long warehouseId) {
        this.warehouseId = warehouseId;
    }

    public String getLogisticsNo() {
        return logisticsNo;
    }

    public void setLogisticsNo(String logisticsNo) {
        this.logisticsNo = logisticsNo;
    }

    public List<CreateArrivalBatchItem> getItems() {
        return items;
    }

    public void setItems(List<CreateArrivalBatchItem> items) {
        this.items = items;
    }
}
