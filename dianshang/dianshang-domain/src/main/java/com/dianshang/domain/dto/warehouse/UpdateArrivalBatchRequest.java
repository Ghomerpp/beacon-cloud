package com.dianshang.domain.dto.warehouse;

import java.util.List;

/**
 * 修改未入库批次（已质检未入库）：可改仓库、本批快递单号、各行到货/损耗数量
 */
public class UpdateArrivalBatchRequest {

    private Long warehouseId;
    private String logisticsNo;
    private List<Item> items;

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

    public List<Item> getItems() {
        return items;
    }

    public void setItems(List<Item> items) {
        this.items = items;
    }

    public static class Item {
        private Long receiptItemId;
        private Integer arrivedQty;
        private Integer damagedQty;

        public Long getReceiptItemId() {
            return receiptItemId;
        }

        public void setReceiptItemId(Long receiptItemId) {
            this.receiptItemId = receiptItemId;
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
}
