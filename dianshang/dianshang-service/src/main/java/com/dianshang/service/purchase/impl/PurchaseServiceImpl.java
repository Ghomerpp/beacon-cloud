package com.dianshang.service.purchase.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dianshang.common.BusinessException;
import com.dianshang.domain.dto.purchase.CreatePurchaseOrderItem;
import com.dianshang.domain.dto.purchase.CreatePurchaseOrderRequest;
import com.dianshang.domain.dto.purchase.PurchaseNeedView;
import com.dianshang.domain.dto.purchase.PurchaseOrderDetailView;
import com.dianshang.domain.dto.purchase.PurchaseOrderItemView;
import com.dianshang.domain.dto.purchase.SkuSourceView;
import com.dianshang.domain.entity.ArrivalBatch;
import com.dianshang.domain.entity.Offer1688;
import com.dianshang.domain.entity.PurchaseNeed;
import com.dianshang.domain.entity.PurchaseOrder;
import com.dianshang.domain.entity.PurchaseOrderItem;
import com.dianshang.domain.entity.Sku;
import com.dianshang.domain.entity.SkuSource;
import com.dianshang.domain.entity.Stock;
import com.dianshang.domain.entity.Supplier;
import com.dianshang.domain.mapper.ArrivalBatchMapper;
import com.dianshang.domain.mapper.Offer1688Mapper;
import com.dianshang.domain.mapper.PurchaseNeedMapper;
import com.dianshang.domain.mapper.PurchaseOrderItemMapper;
import com.dianshang.domain.mapper.PurchaseOrderMapper;
import com.dianshang.domain.mapper.SkuMapper;
import com.dianshang.domain.mapper.SkuSourceMapper;
import com.dianshang.domain.mapper.StockMapper;
import com.dianshang.domain.mapper.SupplierMapper;
import com.dianshang.domain.mapper.WarehouseMapper;
import com.dianshang.domain.entity.Warehouse;
import com.dianshang.service.platform.Platform1688Client;
import com.dianshang.service.purchase.PurchaseService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class PurchaseServiceImpl implements PurchaseService {

    private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final SupplierMapper supplierMapper;
    private final SkuMapper skuMapper;
    private final SkuSourceMapper skuSourceMapper;
    private final Offer1688Mapper offer1688Mapper;
    private final StockMapper stockMapper;
    private final PurchaseNeedMapper purchaseNeedMapper;
    private final PurchaseOrderMapper purchaseOrderMapper;
    private final PurchaseOrderItemMapper purchaseOrderItemMapper;
    private final Platform1688Client platform1688Client;
    private final ArrivalBatchMapper arrivalBatchMapper;
    private final WarehouseMapper warehouseMapper;

    public PurchaseServiceImpl(SupplierMapper supplierMapper,
                               SkuMapper skuMapper,
                               SkuSourceMapper skuSourceMapper,
                               Offer1688Mapper offer1688Mapper,
                               StockMapper stockMapper,
                               PurchaseNeedMapper purchaseNeedMapper,
                               PurchaseOrderMapper purchaseOrderMapper,
                               PurchaseOrderItemMapper purchaseOrderItemMapper,
                               Platform1688Client platform1688Client,
                               ArrivalBatchMapper arrivalBatchMapper,
                               WarehouseMapper warehouseMapper) {
        this.supplierMapper = supplierMapper;
        this.skuMapper = skuMapper;
        this.skuSourceMapper = skuSourceMapper;
        this.offer1688Mapper = offer1688Mapper;
        this.stockMapper = stockMapper;
        this.purchaseNeedMapper = purchaseNeedMapper;
        this.purchaseOrderMapper = purchaseOrderMapper;
        this.purchaseOrderItemMapper = purchaseOrderItemMapper;
        this.platform1688Client = platform1688Client;
        this.arrivalBatchMapper = arrivalBatchMapper;
        this.warehouseMapper = warehouseMapper;
    }

    @Override
    public List<PurchaseNeedView> listNeeds(String status) {
        LambdaQueryWrapper<PurchaseNeed> qw = new LambdaQueryWrapper<PurchaseNeed>()
                .orderByDesc(PurchaseNeed::getId);
        if (status != null && !status.isBlank()) {
            qw.eq(PurchaseNeed::getStatus, status);
        }
        List<PurchaseNeed> needs = purchaseNeedMapper.selectList(qw);
        List<PurchaseNeedView> views = new ArrayList<>();
        for (PurchaseNeed need : needs) {
            views.add(toNeedView(need));
        }
        return views;
    }

    @Override
    @Transactional
    public int scanAndCreateNeeds() {
        List<Sku> skus = skuMapper.selectList(new LambdaQueryWrapper<Sku>().eq(Sku::getStatus, "ACTIVE"));
        // 在途量：未结采购单（已下单/已支付/部分到货）中 采购数-已到货 按 SKU 汇总，防止重复采购
        Map<Long, Integer> inTransitBySku = calcInTransitBySku();
        int created = 0;
        for (Sku sku : skus) {
            int safety = sku.getSafetyStock() == null ? 0 : sku.getSafetyStock();
            if (safety <= 0) {
                continue;
            }
            // 已有在途采购的 SKU 不重复生成需求
            int inTransit = inTransitBySku.getOrDefault(sku.getId(), 0);
            if (inTransit > 0) {
                continue;
            }
            List<Stock> stocks = stockMapper.selectList(
                    new LambdaQueryWrapper<Stock>().eq(Stock::getSkuId, sku.getId()));
            int available = stocks.stream().mapToInt(s -> s.getAvailable() == null ? 0 : s.getAvailable()).sum();
            int effective = available + inTransit;

            String reason;
            if (effective <= 0) {
                reason = "SHORTAGE";
            } else if (effective < safety) {
                reason = "LOW_STOCK";
            } else {
                continue;
            }

            Long openCount = purchaseNeedMapper.selectCount(new LambdaQueryWrapper<PurchaseNeed>()
                    .eq(PurchaseNeed::getSkuId, sku.getId())
                    .eq(PurchaseNeed::getStatus, "OPEN"));
            if (openCount != null && openCount > 0) {
                continue;
            }

            PurchaseNeed need = new PurchaseNeed();
            need.setNeedNo("PN" + LocalDateTime.now().format(NO_FMT) + ThreadLocalRandom.current().nextInt(100, 1000));
            need.setSkuId(sku.getId());
            need.setCurrentStock(available);
            need.setSafetyStock(safety);
            need.setSuggestQty(Math.max(safety * 2 - effective, Math.max(safety, 1)));
            need.setReason(reason);
            need.setStatus("OPEN");
            need.setCreatedAt(LocalDateTime.now());
            purchaseNeedMapper.insert(need);
            created++;
        }
        return created;
    }

    /** 按 SKU 汇总在途数量：未结采购单（已下单/已支付/部分到货）每行 采购数 - 已到货 */
    private Map<Long, Integer> calcInTransitBySku() {
        Map<Long, Integer> map = new HashMap<>();
        List<PurchaseOrder> openOrders = purchaseOrderMapper.selectList(new LambdaQueryWrapper<PurchaseOrder>()
                .in(PurchaseOrder::getStatus, "ORDERED", "PAID", "PARTIAL"));
        if (openOrders.isEmpty()) {
            return map;
        }
        List<Long> poIds = new ArrayList<>();
        for (PurchaseOrder po : openOrders) {
            poIds.add(po.getId());
        }
        List<PurchaseOrderItem> items = purchaseOrderItemMapper.selectList(
                new LambdaQueryWrapper<PurchaseOrderItem>().in(PurchaseOrderItem::getPoId, poIds));
        for (PurchaseOrderItem item : items) {
            int remaining = nvl(item.getQuantity()) - nvl(item.getReceivedQty());
            if (remaining > 0) {
                map.merge(item.getSkuId(), remaining, Integer::sum);
            }
        }
        return map;
    }

    /** 维护库存表的在途数（记在 SKU 的第一条库存记录上，SKU 级口径），不会减成负数 */
    private void adjustInTransit(Long skuId, int delta) {
        List<Stock> rows = stockMapper.selectList(new LambdaQueryWrapper<Stock>()
                .eq(Stock::getSkuId, skuId).orderByAsc(Stock::getId).last("LIMIT 1"));
        Stock stock;
        if (rows.isEmpty()) {
            List<Warehouse> warehouses = warehouseMapper.selectList(new LambdaQueryWrapper<Warehouse>()
                    .orderByAsc(Warehouse::getId).last("LIMIT 1"));
            if (warehouses.isEmpty()) {
                return;
            }
            stock = new Stock();
            stock.setSkuId(skuId);
            stock.setWarehouseId(warehouses.get(0).getId());
            stock.setOnHand(0);
            stock.setAvailable(0);
            stock.setInTransit(Math.max(delta, 0));
            stock.setUpdatedAt(LocalDateTime.now());
            stockMapper.insert(stock);
            return;
        }
        stock = rows.get(0);
        int current = nvl(stock.getInTransit());
        stock.setInTransit(Math.max(current + delta, 0));
        stock.setUpdatedAt(LocalDateTime.now());
        stockMapper.updateById(stock);
    }

    private int nvl(Integer v) {
        return v == null ? 0 : v;
    }

    @Override
    public List<SkuSourceView> listSourcesBySku(Long skuId) {
        List<SkuSource> sources = skuSourceMapper.selectList(new LambdaQueryWrapper<SkuSource>()
                .eq(SkuSource::getSkuId, skuId)
                .eq(SkuSource::getStatus, "ACTIVE")
                .orderByDesc(SkuSource::getIsDefault));
        List<SkuSourceView> views = new ArrayList<>();
        for (SkuSource source : sources) {
            views.add(toSourceView(source));
        }
        return views;
    }

    @Override
    public List<Supplier> listSuppliers() {
        return supplierMapper.selectList(new LambdaQueryWrapper<Supplier>()
                .eq(Supplier::getCooperationStatus, "ACTIVE")
                .orderByAsc(Supplier::getId));
    }

    @Override
    @Transactional
    public PurchaseOrderDetailView createOrder(CreatePurchaseOrderRequest request) {
        if (request == null || request.getSupplierId() == null) {
            throw new BusinessException("请选择供应商");
        }
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new BusinessException("请至少添加一个采购商品");
        }
        Supplier supplier = supplierMapper.selectById(request.getSupplierId());
        if (supplier == null || !"ACTIVE".equals(supplier.getCooperationStatus())) {
            throw new BusinessException("供应商不存在或已停止合作");
        }

        List<PurchaseOrderItem> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (CreatePurchaseOrderItem reqItem : request.getItems()) {
            if (reqItem.getSkuId() == null) {
                throw new BusinessException("采购行缺少商品");
            }
            if (reqItem.getQuantity() == null || reqItem.getQuantity() <= 0) {
                throw new BusinessException("采购数量必须大于0");
            }
            Sku sku = skuMapper.selectById(reqItem.getSkuId());
            if (sku == null) {
                throw new BusinessException("商品不存在：" + reqItem.getSkuId());
            }
            SkuSource source = findSource(sku.getId(), supplier.getId(), reqItem.getOfferId());
            if (source == null) {
                throw new BusinessException("商品「" + sku.getName() + "」没有该供应商的货源");
            }
            BigDecimal unitPrice = reqItem.getUnitPrice() != null ? reqItem.getUnitPrice() : source.getPurchasePrice();
            if (unitPrice.signum() < 0) {
                throw new BusinessException("单价不能为负数");
            }
            unitPrice = unitPrice.setScale(2, RoundingMode.HALF_UP);
            BigDecimal amount = unitPrice.multiply(BigDecimal.valueOf(reqItem.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);

            PurchaseOrderItem item = new PurchaseOrderItem();
            item.setSkuId(sku.getId());
            item.setOfferId(source.getOfferId());
            item.setQuantity(reqItem.getQuantity());
            item.setUnitPrice(unitPrice);
            item.setAmount(amount);
            item.setReceivedQty(0);
            item.setQualifiedQty(0);
            item.setDamagedQty(0);
            items.add(item);
            total = total.add(amount);
        }

        PurchaseOrder po = new PurchaseOrder();
        po.setPoNo("PO" + LocalDateTime.now().format(NO_FMT) + ThreadLocalRandom.current().nextInt(100, 1000));
        po.setSupplierId(supplier.getId());
        po.setStatus("DRAFT");
        po.setTotalAmount(total);
        po.setPaidAmount(BigDecimal.ZERO);
        po.setRemark(request.getRemark());
        po.setCreatedAt(LocalDateTime.now());
        po.setUpdatedAt(LocalDateTime.now());
        purchaseOrderMapper.insert(po);

        for (PurchaseOrderItem item : items) {
            item.setPoId(po.getId());
            purchaseOrderItemMapper.insert(item);
        }

        if (request.getNeedId() != null) {
            PurchaseNeed need = purchaseNeedMapper.selectById(request.getNeedId());
            if (need == null) {
                throw new BusinessException("采购需求不存在");
            }
            if (!"OPEN".equals(need.getStatus())) {
                throw new BusinessException("采购需求已处理，不能重复转化");
            }
            need.setStatus("CONVERTED");
            need.setClosedAt(LocalDateTime.now());
            purchaseNeedMapper.updateById(need);
        }

        return getOrderDetail(po.getId());
    }

    @Override
    public List<PurchaseOrderDetailView> listOrders(String status) {
        LambdaQueryWrapper<PurchaseOrder> qw = new LambdaQueryWrapper<PurchaseOrder>()
                .orderByDesc(PurchaseOrder::getId);
        if (status != null && !status.isBlank()) {
            qw.eq(PurchaseOrder::getStatus, status);
        }
        List<PurchaseOrder> orders = purchaseOrderMapper.selectList(qw);
        List<PurchaseOrderDetailView> views = new ArrayList<>();
        for (PurchaseOrder order : orders) {
            views.add(buildDetail(order));
        }
        return views;
    }

    @Override
    public PurchaseOrderDetailView getOrderDetail(Long poId) {
        return buildDetail(requireOrder(poId));
    }

    @Override
    @Transactional
    public PurchaseOrderDetailView placeOrder(Long poId) {
        PurchaseOrder po = requireOrder(poId);
        if (!"DRAFT".equals(po.getStatus())) {
            throw new BusinessException("仅「待下单」状态的采购单可以下单");
        }
        String platformOrderNo = platform1688Client.createOrder(po.getPoNo(), po.getTotalAmount());
        po.setPlatformOrderNo(platformOrderNo);
        po.setOrderedAt(LocalDateTime.now());
        po.setStatus("ORDERED");
        po.setUpdatedAt(LocalDateTime.now());
        purchaseOrderMapper.updateById(po);

        // 下单后记入在途：在途 = 采购数（随到货入库逐批扣减）
        List<PurchaseOrderItem> items = purchaseOrderItemMapper.selectList(
                new LambdaQueryWrapper<PurchaseOrderItem>().eq(PurchaseOrderItem::getPoId, po.getId()));
        for (PurchaseOrderItem item : items) {
            adjustInTransit(item.getSkuId(), nvl(item.getQuantity()));
        }
        return buildDetail(po);
    }

    @Override
    @Transactional
    public PurchaseOrderDetailView syncOrder(Long poId) {
        PurchaseOrder po = requireOrder(poId);
        if (!"ORDERED".equals(po.getStatus())) {
            throw new BusinessException("仅「已下单待支付」状态的采购单可以同步 1688 订单");
        }
        Platform1688Client.PlatformOrderInfo info = platform1688Client.queryOrder(po.getPlatformOrderNo());
        if ("PAID".equals(info.getStatus())) {
            po.setPaidAmount(info.getPaidAmount() != null ? info.getPaidAmount() : po.getTotalAmount());
            po.setPaidAt(LocalDateTime.now());
            po.setStatus("PAID");
            po.setUpdatedAt(LocalDateTime.now());
            purchaseOrderMapper.updateById(po);
        }
        return buildDetail(po);
    }

    @Override
    @Transactional
    public PurchaseOrderDetailView finishReceiving(Long poId, Integer supplierClaimedQty) {
        PurchaseOrder po = requireOrder(poId);
        if (!"PAID".equals(po.getStatus()) && !"PARTIAL".equals(po.getStatus())) {
            throw new BusinessException("仅「已支付」或「部分到货」状态的采购单可以确认收货结束");
        }
        Long pendingBatches = arrivalBatchMapper.selectCount(new LambdaQueryWrapper<ArrivalBatch>()
                .eq(ArrivalBatch::getPoId, po.getId())
                .ne(ArrivalBatch::getStatus, "STORED"));
        if (pendingBatches != null && pendingBatches > 0) {
            throw new BusinessException("还有未完成质检或入库的到货批次，请先处理");
        }

        List<PurchaseOrderItem> items = purchaseOrderItemMapper.selectList(
                new LambdaQueryWrapper<PurchaseOrderItem>().eq(PurchaseOrderItem::getPoId, po.getId()));
        int totalOrdered = 0;
        int totalReceived = 0;
        boolean allDone = !items.isEmpty();
        for (PurchaseOrderItem item : items) {
            totalOrdered += nvl(item.getQuantity());
            totalReceived += nvl(item.getReceivedQty());
            if (nvl(item.getReceivedQty()) < nvl(item.getQuantity())) {
                allDone = false;
            }
        }
        // 供应商/采购申报已发数：不填默认等于采购总数；不能小于仓库实收数
        int claimed = supplierClaimedQty == null ? totalOrdered : supplierClaimedQty;
        if (claimed < 0) {
            throw new BusinessException("申报已发数量不能为负数");
        }
        if (claimed < totalReceived) {
            throw new BusinessException("供应商申报已发数(" + claimed + ")不能小于仓库实收数(" + totalReceived + ")");
        }

        // 全部收齐 → RECEIVED(已收齐)；存在未发 → SHORT_CLOSED(短收结束)
        po.setSupplierClaimedQty(claimed);
        po.setStatus(allDone ? "RECEIVED" : "SHORT_CLOSED");
        po.setUpdatedAt(LocalDateTime.now());
        purchaseOrderMapper.updateById(po);

        // 收货结束时，把剩余未到的在途量清零（记为未发）
        for (PurchaseOrderItem item : items) {
            int remaining = nvl(item.getQuantity()) - nvl(item.getReceivedQty());
            if (remaining > 0) {
                adjustInTransit(item.getSkuId(), -remaining);
            }
        }
        return buildDetail(po);
    }

    private PurchaseOrder requireOrder(Long poId) {
        PurchaseOrder po = poId == null ? null : purchaseOrderMapper.selectById(poId);
        if (po == null) {
            throw new BusinessException("采购单不存在");
        }
        return po;
    }

    private SkuSource findSource(Long skuId, Long supplierId, String offerId) {
        LambdaQueryWrapper<SkuSource> qw = new LambdaQueryWrapper<SkuSource>()
                .eq(SkuSource::getSkuId, skuId)
                .eq(SkuSource::getSupplierId, supplierId)
                .eq(SkuSource::getStatus, "ACTIVE");
        if (offerId != null && !offerId.isBlank()) {
            qw.eq(SkuSource::getOfferId, offerId);
        } else {
            qw.orderByDesc(SkuSource::getIsDefault);
        }
        List<SkuSource> list = skuSourceMapper.selectList(qw);
        return list.isEmpty() ? null : list.get(0);
    }

    private PurchaseOrderDetailView buildDetail(PurchaseOrder po) {
        PurchaseOrderDetailView view = new PurchaseOrderDetailView();
        view.setOrder(po);
        Supplier supplier = supplierMapper.selectById(po.getSupplierId());
        view.setShopName(supplier == null ? null : supplier.getShopName());

        List<PurchaseOrderItem> items = purchaseOrderItemMapper.selectList(new LambdaQueryWrapper<PurchaseOrderItem>()
                .eq(PurchaseOrderItem::getPoId, po.getId())
                .orderByAsc(PurchaseOrderItem::getId));
        List<PurchaseOrderItemView> itemViews = new ArrayList<>();
        for (PurchaseOrderItem item : items) {
            itemViews.add(toItemView(item));
        }
        view.setItems(itemViews);
        return view;
    }

    private PurchaseNeedView toNeedView(PurchaseNeed need) {
        PurchaseNeedView view = new PurchaseNeedView();
        view.setId(need.getId());
        view.setNeedNo(need.getNeedNo());
        view.setSkuId(need.getSkuId());
        Sku sku = skuMapper.selectById(need.getSkuId());
        if (sku != null) {
            view.setSkuCode(sku.getSkuCode());
            view.setSkuName(sku.getName());
            view.setUnit(sku.getUnit());
        }
        view.setCurrentStock(need.getCurrentStock());
        view.setSafetyStock(need.getSafetyStock());
        view.setSuggestQty(need.getSuggestQty());
        view.setReason(need.getReason());
        view.setStatus(need.getStatus());
        view.setCreatedAt(need.getCreatedAt());
        view.setClosedAt(need.getClosedAt());
        view.setDefaultSource(findDefaultSource(need.getSkuId()));
        return view;
    }

    private SkuSourceView findDefaultSource(Long skuId) {
        List<SkuSource> sources = skuSourceMapper.selectList(new LambdaQueryWrapper<SkuSource>()
                .eq(SkuSource::getSkuId, skuId)
                .eq(SkuSource::getStatus, "ACTIVE")
                .orderByDesc(SkuSource::getIsDefault)
                .orderByAsc(SkuSource::getId));
        return sources.isEmpty() ? null : toSourceView(sources.get(0));
    }

    private SkuSourceView toSourceView(SkuSource source) {
        SkuSourceView view = new SkuSourceView();
        view.setSourceId(source.getId());
        view.setSkuId(source.getSkuId());
        view.setOfferId(source.getOfferId());
        view.setSupplierId(source.getSupplierId());
        Supplier supplier = supplierMapper.selectById(source.getSupplierId());
        view.setShopName(supplier == null ? null : supplier.getShopName());
        Offer1688 offer = offer1688Mapper.selectOne(new LambdaQueryWrapper<Offer1688>()
                .eq(Offer1688::getOfferId, source.getOfferId()));
        view.setOfferTitle(offer == null ? null : offer.getTitle());
        view.setPurchasePrice(source.getPurchasePrice());
        view.setMoq(source.getMoq());
        view.setIsDefault(source.getIsDefault());
        return view;
    }

    private PurchaseOrderItemView toItemView(PurchaseOrderItem item) {
        PurchaseOrderItemView view = new PurchaseOrderItemView();
        view.setId(item.getId());
        view.setPoId(item.getPoId());
        view.setSkuId(item.getSkuId());
        Sku sku = skuMapper.selectById(item.getSkuId());
        if (sku != null) {
            view.setSkuCode(sku.getSkuCode());
            view.setSkuName(sku.getName());
            view.setUnit(sku.getUnit());
        }
        view.setOfferId(item.getOfferId());
        view.setQuantity(item.getQuantity());
        view.setUnitPrice(item.getUnitPrice());
        view.setAmount(item.getAmount());
        view.setReceivedQty(item.getReceivedQty());
        view.setQualifiedQty(item.getQualifiedQty());
        view.setDamagedQty(item.getDamagedQty());
        return view;
    }
}
