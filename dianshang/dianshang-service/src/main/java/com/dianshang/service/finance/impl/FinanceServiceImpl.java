package com.dianshang.service.finance.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dianshang.common.BusinessException;
import com.dianshang.domain.dto.common.PageResult;
import com.dianshang.domain.dto.finance.ReconciliationDetailView;
import com.dianshang.domain.dto.finance.ReconciliationItemView;
import com.dianshang.domain.entity.Payment;
import com.dianshang.domain.entity.PurchaseOrder;
import com.dianshang.domain.entity.PurchaseOrderItem;
import com.dianshang.domain.entity.Reconciliation;
import com.dianshang.domain.entity.ReconciliationItem;
import com.dianshang.domain.entity.Sku;
import com.dianshang.domain.entity.Supplier;
import com.dianshang.domain.mapper.PaymentMapper;
import com.dianshang.domain.mapper.PurchaseOrderItemMapper;
import com.dianshang.domain.mapper.PurchaseOrderMapper;
import com.dianshang.domain.mapper.ReconciliationItemMapper;
import com.dianshang.domain.mapper.ReconciliationMapper;
import com.dianshang.domain.mapper.SkuMapper;
import com.dianshang.domain.mapper.SupplierMapper;
import com.dianshang.service.finance.FinanceService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class FinanceServiceImpl implements FinanceService {

    private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final ReconciliationMapper reconciliationMapper;
    private final ReconciliationItemMapper reconciliationItemMapper;
    private final PaymentMapper paymentMapper;
    private final PurchaseOrderMapper purchaseOrderMapper;
    private final PurchaseOrderItemMapper purchaseOrderItemMapper;
    private final SupplierMapper supplierMapper;
    private final SkuMapper skuMapper;

    public FinanceServiceImpl(ReconciliationMapper reconciliationMapper,
                              ReconciliationItemMapper reconciliationItemMapper,
                              PaymentMapper paymentMapper,
                              PurchaseOrderMapper purchaseOrderMapper,
                              PurchaseOrderItemMapper purchaseOrderItemMapper,
                              SupplierMapper supplierMapper,
                              SkuMapper skuMapper) {
        this.reconciliationMapper = reconciliationMapper;
        this.reconciliationItemMapper = reconciliationItemMapper;
        this.paymentMapper = paymentMapper;
        this.purchaseOrderMapper = purchaseOrderMapper;
        this.purchaseOrderItemMapper = purchaseOrderItemMapper;
        this.supplierMapper = supplierMapper;
        this.skuMapper = skuMapper;
    }

    @Override
    @Transactional
    public ReconciliationDetailView generate(Long poId) {
        PurchaseOrder po = poId == null ? null : purchaseOrderMapper.selectById(poId);
        if (po == null) {
            throw new BusinessException("采购单不存在");
        }
        if (!"RECEIVED".equals(po.getStatus()) && !"SHORT_CLOSED".equals(po.getStatus())) {
            throw new BusinessException("仅收货已结束（已收齐/短收结束）的采购单可以生成对账单");
        }
        Long exists = reconciliationMapper.selectCount(new LambdaQueryWrapper<Reconciliation>()
                .eq(Reconciliation::getPoId, po.getId()));
        if (exists != null && exists > 0) {
            throw new BusinessException("该采购单已生成过对账单，不能重复生成");
        }

        List<PurchaseOrderItem> poItems = purchaseOrderItemMapper.selectList(
                new LambdaQueryWrapper<PurchaseOrderItem>()
                        .eq(PurchaseOrderItem::getPoId, po.getId())
                        .orderByAsc(PurchaseOrderItem::getId));
        if (poItems.isEmpty()) {
            throw new BusinessException("采购单没有明细行");
        }

        LocalDateTime now = LocalDateTime.now();
        Reconciliation recon = new Reconciliation();
        recon.setReconNo("RC" + now.format(NO_FMT) + ThreadLocalRandom.current().nextInt(100, 1000));
        recon.setPoId(po.getId());
        recon.setStatus("PENDING");
        recon.setGeneratedAt(now);

        BigDecimal purchasedTotal = BigDecimal.ZERO;
        BigDecimal payableTotal = BigDecimal.ZERO;
        BigDecimal deductionTotal = BigDecimal.ZERO;
        List<ReconciliationItem> items = new ArrayList<>();

        for (PurchaseOrderItem poItem : poItems) {
            int ordered = nvl(poItem.getQuantity());
            int received = nvl(poItem.getReceivedQty());
            int qualified = nvl(poItem.getQualifiedQty());
            int damaged = nvl(poItem.getDamagedQty());
            int missing = Math.max(ordered - received, 0);
            BigDecimal unitPrice = poItem.getUnitPrice() == null ? BigDecimal.ZERO : poItem.getUnitPrice();

            BigDecimal purchased = unitPrice.multiply(BigDecimal.valueOf(ordered)).setScale(2, RoundingMode.HALF_UP);
            BigDecimal payable = unitPrice.multiply(BigDecimal.valueOf(qualified)).setScale(2, RoundingMode.HALF_UP);
            BigDecimal deduction = unitPrice.multiply(BigDecimal.valueOf(damaged + missing))
                    .setScale(2, RoundingMode.HALF_UP);

            String diffType;
            if (damaged > 0 && missing > 0) {
                diffType = "MIXED";
            } else if (damaged > 0) {
                diffType = "DAMAGED";
            } else if (missing > 0) {
                diffType = "MISSING";
            } else {
                diffType = "NONE";
            }

            ReconciliationItem item = new ReconciliationItem();
            item.setPoItemId(poItem.getId());
            item.setSkuId(poItem.getSkuId());
            item.setOrderedQty(ordered);
            item.setReceivedQty(received);
            item.setQualifiedQty(qualified);
            item.setDamagedQty(damaged);
            item.setMissingQty(missing);
            item.setUnitPrice(unitPrice);
            item.setPayableAmount(payable);
            item.setDeductionAmount(deduction);
            item.setDiffType(diffType);
            item.setHandleWay("DEDUCT");
            items.add(item);

            purchasedTotal = purchasedTotal.add(purchased);
            payableTotal = payableTotal.add(payable);
            deductionTotal = deductionTotal.add(deduction);
        }

        recon.setPurchasedAmount(purchasedTotal);
        recon.setPayableAmount(payableTotal);
        recon.setDeductionAmount(deductionTotal);
        reconciliationMapper.insert(recon);

        for (ReconciliationItem item : items) {
            item.setReconId(recon.getId());
            reconciliationItemMapper.insert(item);
        }
        return buildDetail(recon);
    }

    @Override
    public PageResult<ReconciliationDetailView> list(String status, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        LambdaQueryWrapper<Reconciliation> qw = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            qw.eq(Reconciliation::getStatus, status);
        }
        Long total = reconciliationMapper.selectCount(qw);
        qw.orderByDesc(Reconciliation::getId).last("LIMIT " + (safePage - 1) * safeSize + "," + safeSize);
        List<Reconciliation> list = reconciliationMapper.selectList(qw);
        List<ReconciliationDetailView> views = new ArrayList<>();
        for (Reconciliation recon : list) {
            views.add(buildDetail(recon));
        }
        return new PageResult<>(total == null ? 0 : total, views);
    }

    @Override
    public ReconciliationDetailView get(Long reconId) {
        return buildDetail(requireRecon(reconId));
    }

    @Override
    @Transactional
    public ReconciliationDetailView updateHandleWay(Long reconId, Long itemId, String handleWay) {
        Reconciliation recon = requireRecon(reconId);
        if (!"PENDING".equals(recon.getStatus())) {
            throw new BusinessException("仅待老板确认的对账单可以修改差异处理方式");
        }
        if (!"DEDUCT".equals(handleWay) && !"CLAIM".equals(handleWay)) {
            throw new BusinessException("处理方式只能是 DEDUCT(扣减不付) 或 CLAIM(标记索赔)");
        }
        ReconciliationItem item = itemId == null ? null : reconciliationItemMapper.selectById(itemId);
        if (item == null || !recon.getId().equals(item.getReconId())) {
            throw new BusinessException("对账明细不存在");
        }
        item.setHandleWay(handleWay);
        reconciliationItemMapper.updateById(item);
        return buildDetail(recon);
    }

    @Override
    @Transactional
    public ReconciliationDetailView confirm(Long reconId) {
        Reconciliation recon = requireRecon(reconId);
        if (!"PENDING".equals(recon.getStatus())) {
            throw new BusinessException("仅待确认状态的对账单可以确认");
        }
        recon.setStatus("CONFIRMED");
        recon.setConfirmedAt(LocalDateTime.now());
        reconciliationMapper.updateById(recon);
        return buildDetail(recon);
    }

    @Override
    @Transactional
    public ReconciliationDetailView pay(Long reconId) {
        Reconciliation recon = requireRecon(reconId);
        if (!"CONFIRMED".equals(recon.getStatus())) {
            throw new BusinessException("仅已确认待付的对账单可以付款");
        }
        LocalDateTime now = LocalDateTime.now();
        Payment payment = new Payment();
        payment.setPaymentNo("PAY" + now.format(NO_FMT) + ThreadLocalRandom.current().nextInt(100, 1000));
        payment.setReconId(recon.getId());
        payment.setPoId(recon.getPoId());
        payment.setAmount(recon.getPayableAmount());
        payment.setStatus("PAID");
        payment.setPaidAt(now);
        paymentMapper.insert(payment);

        recon.setStatus("PAID");
        reconciliationMapper.updateById(recon);

        PurchaseOrder po = purchaseOrderMapper.selectById(recon.getPoId());
        if (po != null && !"SETTLED".equals(po.getStatus())) {
            po.setStatus("SETTLED");
            po.setUpdatedAt(now);
            purchaseOrderMapper.updateById(po);
        }
        return buildDetail(recon);
    }

    @Override
    public PageResult<Payment> listPayments(int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Long total = paymentMapper.selectCount(new LambdaQueryWrapper<Payment>());
        List<Payment> payments = paymentMapper.selectList(new LambdaQueryWrapper<Payment>()
                .orderByDesc(Payment::getId)
                .last("LIMIT " + (safePage - 1) * safeSize + "," + safeSize));
        return new PageResult<>(total == null ? 0 : total, payments);
    }

    private Reconciliation requireRecon(Long reconId) {
        Reconciliation recon = reconId == null ? null : reconciliationMapper.selectById(reconId);
        if (recon == null) {
            throw new BusinessException("对账单不存在");
        }
        return recon;
    }

    private ReconciliationDetailView buildDetail(Reconciliation recon) {
        ReconciliationDetailView view = new ReconciliationDetailView();
        view.setReconciliation(recon);

        PurchaseOrder po = purchaseOrderMapper.selectById(recon.getPoId());
        if (po != null) {
            view.setPoNo(po.getPoNo());
            view.setSupplierClaimedQty(po.getSupplierClaimedQty());
            view.setPoStatus(po.getStatus());
            Supplier supplier = supplierMapper.selectById(po.getSupplierId());
            view.setShopName(supplier == null ? null : supplier.getShopName());
        }
        Payment payment = paymentMapper.selectOne(new LambdaQueryWrapper<Payment>()
                .eq(Payment::getReconId, recon.getId())
                .last("LIMIT 1"));
        view.setPayment(payment);

        List<ReconciliationItem> items = reconciliationItemMapper.selectList(
                new LambdaQueryWrapper<ReconciliationItem>()
                        .eq(ReconciliationItem::getReconId, recon.getId())
                        .orderByAsc(ReconciliationItem::getId));
        List<ReconciliationItemView> itemViews = new ArrayList<>();
        for (ReconciliationItem item : items) {
            ReconciliationItemView itemView = new ReconciliationItemView();
            itemView.setId(item.getId());
            itemView.setReconId(item.getReconId());
            itemView.setPoItemId(item.getPoItemId());
            itemView.setSkuId(item.getSkuId());
            Sku sku = skuMapper.selectById(item.getSkuId());
            if (sku != null) {
                itemView.setSkuCode(sku.getSkuCode());
                itemView.setSkuName(sku.getName());
                itemView.setUnit(sku.getUnit());
            }
            itemView.setOrderedQty(item.getOrderedQty());
            itemView.setReceivedQty(item.getReceivedQty());
            itemView.setQualifiedQty(item.getQualifiedQty());
            itemView.setDamagedQty(item.getDamagedQty());
            itemView.setMissingQty(item.getMissingQty());
            itemView.setUnitPrice(item.getUnitPrice());
            itemView.setPayableAmount(item.getPayableAmount());
            itemView.setDeductionAmount(item.getDeductionAmount());
            itemView.setDiffType(item.getDiffType());
            itemView.setHandleWay(item.getHandleWay());
            itemView.setRemark(item.getRemark());
            itemViews.add(itemView);
        }
        view.setItems(itemViews);
        return view;
    }

    private int nvl(Integer v) {
        return v == null ? 0 : v;
    }
}
