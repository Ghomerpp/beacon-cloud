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
    /** 已付款时对应的付款记录 */
    private Payment payment;
    private List<ReconciliationItemView> items;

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
