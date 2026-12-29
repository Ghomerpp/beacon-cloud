package com.dianshang.domain.dto.dashboard;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 老板看板总览
 */
public class DashboardOverview {

    private int skuTotal;
    private int lowStockSkus;
    private int shortageOpen;
    private List<Map<String, Object>> shortages;
    private int openNeeds;
    private int inTransitOrders;
    private List<Map<String, Object>> inTransitOrderList;
    private int pendingRecons;
    private List<Map<String, Object>> pendingReconList;
    private BigDecimal payablePendingTotal;
    private BigDecimal paidTotal;

    public int getSkuTotal() {
        return skuTotal;
    }

    public void setSkuTotal(int skuTotal) {
        this.skuTotal = skuTotal;
    }

    public int getLowStockSkus() {
        return lowStockSkus;
    }

    public void setLowStockSkus(int lowStockSkus) {
        this.lowStockSkus = lowStockSkus;
    }

    public int getShortageOpen() {
        return shortageOpen;
    }

    public void setShortageOpen(int shortageOpen) {
        this.shortageOpen = shortageOpen;
    }

    public List<Map<String, Object>> getShortages() {
        return shortages;
    }

    public void setShortages(List<Map<String, Object>> shortages) {
        this.shortages = shortages;
    }

    public int getOpenNeeds() {
        return openNeeds;
    }

    public void setOpenNeeds(int openNeeds) {
        this.openNeeds = openNeeds;
    }

    public int getInTransitOrders() {
        return inTransitOrders;
    }

    public void setInTransitOrders(int inTransitOrders) {
        this.inTransitOrders = inTransitOrders;
    }

    public List<Map<String, Object>> getInTransitOrderList() {
        return inTransitOrderList;
    }

    public void setInTransitOrderList(List<Map<String, Object>> inTransitOrderList) {
        this.inTransitOrderList = inTransitOrderList;
    }

    public int getPendingRecons() {
        return pendingRecons;
    }

    public void setPendingRecons(int pendingRecons) {
        this.pendingRecons = pendingRecons;
    }

    public List<Map<String, Object>> getPendingReconList() {
        return pendingReconList;
    }

    public void setPendingReconList(List<Map<String, Object>> pendingReconList) {
        this.pendingReconList = pendingReconList;
    }

    public BigDecimal getPayablePendingTotal() {
        return payablePendingTotal;
    }

    public void setPayablePendingTotal(BigDecimal payablePendingTotal) {
        this.payablePendingTotal = payablePendingTotal;
    }

    public BigDecimal getPaidTotal() {
        return paidTotal;
    }

    public void setPaidTotal(BigDecimal paidTotal) {
        this.paidTotal = paidTotal;
    }
}
