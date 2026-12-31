package com.dianshang.domain.dto.purchase;

import java.math.BigDecimal;
import java.util.List;

/**
 * 编辑采购单（仅待下单状态）：可改备注与各行数量/单价（行金额=单价×数量，总金额自动汇总）
 */
public class UpdatePurchaseOrderRequest {

    private String remark;
    private List<Item> items;

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public List<Item> getItems() {
        return items;
    }

    public void setItems(List<Item> items) {
        this.items = items;
    }

    public static class Item {
        /** 采购单行ID */
        private Long id;
        private Integer quantity;
        private BigDecimal unitPrice;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public Integer getQuantity() {
            return quantity;
        }

        public void setQuantity(Integer quantity) {
            this.quantity = quantity;
        }

        public BigDecimal getUnitPrice() {
            return unitPrice;
        }

        public void setUnitPrice(BigDecimal unitPrice) {
            this.unitPrice = unitPrice;
        }
    }
}
