package com.dianshang.domain.dto.warehouse;

import com.dianshang.domain.entity.ArrivalBatch;
import com.dianshang.domain.entity.InboundOrder;

import java.util.List;

/**
 * 到货批次详情视图
 */
public class ArrivalBatchDetailView {

    private ArrivalBatch batch;
    private String poNo;
    private String shopName;
    private String warehouseName;
    /** 已入库时对应的入库单 */
    private InboundOrder inbound;
    private List<ReceiptItemView> items;

    public ArrivalBatch getBatch() {
        return batch;
    }

    public void setBatch(ArrivalBatch batch) {
        this.batch = batch;
    }

    public String getPoNo() {
        return poNo;
    }

    public void setPoNo(String poNo) {
        this.poNo = poNo;
    }

    public String getShopName() {
        return shopName;
    }

    public void setShopName(String shopName) {
        this.shopName = shopName;
    }

    public String getWarehouseName() {
        return warehouseName;
    }

    public void setWarehouseName(String warehouseName) {
        this.warehouseName = warehouseName;
    }

    public InboundOrder getInbound() {
        return inbound;
    }

    public void setInbound(InboundOrder inbound) {
        this.inbound = inbound;
    }

    public List<ReceiptItemView> getItems() {
        return items;
    }

    public void setItems(List<ReceiptItemView> items) {
        this.items = items;
    }
}
