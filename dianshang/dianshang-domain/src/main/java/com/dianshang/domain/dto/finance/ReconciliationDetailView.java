package com.dianshang.domain.dto.finance;

import com.dianshang.domain.entity.Payment;
import com.dianshang.domain.entity.Reconciliation;

import java.util.List;

/**
 * 对账单详情视图
 */
public class ReconciliationDetailView {

    private Reconciliation reconciliation;
    private String poNo;
    private String shopName;
    /** 供应商/采购申报已发数量 */
    private Integer supplierClaimedQty;
    /** 采购单状态（RECEIVED 已收齐 / SHORT_CLOSED 短收结束） */
    private String poStatus;
    /** 已付款时对应的付款记录 */
    private Payment payment;
    private List<ReconciliationItemView> items;

    public Integer getSupplierClaimedQty() {
        return supplierClaimedQty;
    }

    public void setSupplierClaimedQty(Integer supplierClaimedQty) {
        this.supplierClaimedQty = supplierClaimedQty;
    }

    public String getPoStatus() {
        return poStatus;
    }

    public void setPoStatus(String poStatus) {
        this.poStatus = poStatus;
    }

    public Reconciliation getReconciliation() {
        return reconciliation;
    }

    public void setReconciliation(Reconciliation reconciliation) {
        this.reconciliation = reconciliation;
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

    public Payment getPayment() {
        return payment;
    }

    public void setPayment(Payment payment) {
        this.payment = payment;
    }

    public List<ReconciliationItemView> getItems() {
        return items;
    }

    public void setItems(List<ReconciliationItemView> items) {
        this.items = items;
    }
}
