package com.dianshang.domain.dto.purchase;

import java.util.List;

/**
 * 创建采购单请求
 */
public class CreatePurchaseOrderRequest {

    /** 供应商ID */
    private Long supplierId;

    /** 采购行列表 */
    private List<CreatePurchaseOrderItem> items;

    /** 由哪个采购需求转化（可选） */
    private Long needId;

    /** 备注 */
    private String remark;

    public Long getSupplierId() {
        return supplierId;
    }

    public void setSupplierId(Long supplierId) {
        this.supplierId = supplierId;
    }

    public List<CreatePurchaseOrderItem> getItems() {
        return items;
    }

    public void setItems(List<CreatePurchaseOrderItem> items) {
        this.items = items;
    }

    public Long getNeedId() {
        return needId;
    }

    public void setNeedId(Long needId) {
        this.needId = needId;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
