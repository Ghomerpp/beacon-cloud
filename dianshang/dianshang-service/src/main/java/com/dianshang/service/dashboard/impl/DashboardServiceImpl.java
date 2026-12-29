package com.dianshang.service.dashboard.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dianshang.domain.dto.dashboard.DashboardOverview;
import com.dianshang.domain.entity.Payment;
import com.dianshang.domain.entity.PurchaseNeed;
import com.dianshang.domain.entity.PurchaseOrder;
import com.dianshang.domain.entity.Reconciliation;
import com.dianshang.domain.entity.ShortageTicket;
import com.dianshang.domain.entity.Sku;
import com.dianshang.domain.entity.Stock;
import com.dianshang.domain.entity.Supplier;
import com.dianshang.domain.mapper.PaymentMapper;
import com.dianshang.domain.mapper.PurchaseNeedMapper;
import com.dianshang.domain.mapper.PurchaseOrderMapper;
import com.dianshang.domain.mapper.ReconciliationMapper;
import com.dianshang.domain.mapper.ShortageTicketMapper;
import com.dianshang.domain.mapper.SkuMapper;
import com.dianshang.domain.mapper.StockMapper;
import com.dianshang.domain.mapper.SupplierMapper;
import com.dianshang.service.dashboard.DashboardService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardServiceImpl implements DashboardService {

    private final SkuMapper skuMapper;
    private final StockMapper stockMapper;
    private final ShortageTicketMapper shortageTicketMapper;
    private final PurchaseNeedMapper purchaseNeedMapper;
    private final PurchaseOrderMapper purchaseOrderMapper;
    private final ReconciliationMapper reconciliationMapper;
    private final PaymentMapper paymentMapper;
    private final SupplierMapper supplierMapper;

    public DashboardServiceImpl(SkuMapper skuMapper,
                                StockMapper stockMapper,
                                ShortageTicketMapper shortageTicketMapper,
                                PurchaseNeedMapper purchaseNeedMapper,
                                PurchaseOrderMapper purchaseOrderMapper,
                                ReconciliationMapper reconciliationMapper,
                                PaymentMapper paymentMapper,
                                SupplierMapper supplierMapper) {
        this.skuMapper = skuMapper;
        this.stockMapper = stockMapper;
        this.shortageTicketMapper = shortageTicketMapper;
        this.purchaseNeedMapper = purchaseNeedMapper;
        this.purchaseOrderMapper = purchaseOrderMapper;
        this.reconciliationMapper = reconciliationMapper;
        this.paymentMapper = paymentMapper;
        this.supplierMapper = supplierMapper;
    }

    @Override
    public DashboardOverview overview() {
        DashboardOverview view = new DashboardOverview();
        List<Sku> skus = skuMapper.selectList(new LambdaQueryWrapper<Sku>().eq(Sku::getStatus, "ACTIVE"));
        view.setSkuTotal(skus.size());
        Map<Long, Sku> skuMap = new HashMap<>();
        for (Sku sku : skus) {
            skuMap.put(sku.getId(), sku);
        }

        // 低库存 SKU 数
        int lowStock = 0;
        for (Sku sku : skus) {
            List<Stock> stocks = stockMapper.selectList(new LambdaQueryWrapper<Stock>().eq(Stock::getSkuId, sku.getId()));
            int available = 0;
            for (Stock stock : stocks) {
                available += stock.getAvailable() == null ? 0 : stock.getAvailable();
            }
            if (available < (sku.getSafetyStock() == null ? 0 : sku.getSafetyStock())) {
                lowStock++;
            }
        }
        view.setLowStockSkus(lowStock);

        // 断货记录
        List<ShortageTicket> tickets = shortageTicketMapper.selectList(new LambdaQueryWrapper<ShortageTicket>()
                .eq(ShortageTicket::getStatus, "OPEN")
                .orderByAsc(ShortageTicket::getStartAt));
        List<Map<String, Object>> shortages = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        for (ShortageTicket ticket : tickets) {
            Sku sku = skuMap.get(ticket.getSkuId());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("ticketId", ticket.getId());
            row.put("skuId", ticket.getSkuId());
            row.put("skuCode", sku == null ? "" : sku.getSkuCode());
            row.put("skuName", sku == null ? "" : sku.getName());
            row.put("startAt", ticket.getStartAt());
            double days = ticket.getStartAt() == null ? 0
                    : Math.round(ChronoUnit.HOURS.between(ticket.getStartAt(), now) / 24.0 * 10) / 10.0;
            row.put("days", days);
            shortages.add(row);
        }
        view.setShortageOpen(tickets.size());
        view.setShortages(shortages);

        // 待处理采购需求
        Long needCount = purchaseNeedMapper.selectCount(new LambdaQueryWrapper<PurchaseNeed>()
                .eq(PurchaseNeed::getStatus, "OPEN"));
        view.setOpenNeeds(needCount == null ? 0 : needCount.intValue());

        // 在途采购单（已下单待支付/已支付/部分到货）
        List<PurchaseOrder> inTransit = purchaseOrderMapper.selectList(new LambdaQueryWrapper<PurchaseOrder>()
                .in(PurchaseOrder::getStatus, "ORDERED", "PAID", "PARTIAL")
                .orderByDesc(PurchaseOrder::getId));
        List<Map<String, Object>> inTransitList = new ArrayList<>();
        for (PurchaseOrder po : inTransit) {
            Supplier supplier = supplierMapper.selectById(po.getSupplierId());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", po.getId());
            row.put("poNo", po.getPoNo());
            row.put("shopName", supplier == null ? "" : supplier.getShopName());
            row.put("status", po.getStatus());
            row.put("totalAmount", po.getTotalAmount());
            inTransitList.add(row);
        }
        view.setInTransitOrders(inTransit.size());
        view.setInTransitOrderList(inTransitList);

        // 待处理对账（待确认/已确认待付）
        List<Reconciliation> recons = reconciliationMapper.selectList(new LambdaQueryWrapper<Reconciliation>()
                .in(Reconciliation::getStatus, "PENDING", "CONFIRMED")
                .orderByDesc(Reconciliation::getId));
        List<Map<String, Object>> reconList = new ArrayList<>();
        BigDecimal payablePending = BigDecimal.ZERO;
        for (Reconciliation recon : recons) {
            PurchaseOrder po = purchaseOrderMapper.selectById(recon.getPoId());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", recon.getId());
            row.put("reconNo", recon.getReconNo());
            row.put("poId", recon.getPoId());
            row.put("poNo", po == null ? "" : po.getPoNo());
            row.put("status", recon.getStatus());
            row.put("payableAmount", recon.getPayableAmount());
            row.put("deductionAmount", recon.getDeductionAmount());
            row.put("generatedAt", recon.getGeneratedAt());
            reconList.add(row);
            if (recon.getPayableAmount() != null) {
                payablePending = payablePending.add(recon.getPayableAmount());
            }
        }
        view.setPendingRecons(recons.size());
        view.setPendingReconList(reconList);
        view.setPayablePendingTotal(payablePending);

        // 已付总额
        List<Payment> payments = paymentMapper.selectList(null);
        BigDecimal paid = BigDecimal.ZERO;
        for (Payment payment : payments) {
            if (payment.getAmount() != null) {
                paid = paid.add(payment.getAmount());
            }
        }
        view.setPaidTotal(paid);
        return view;
    }
}
