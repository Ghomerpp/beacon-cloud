package com.dianshang.service.warehouse.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dianshang.common.BusinessException;
import com.dianshang.domain.dto.common.PageResult;
import com.dianshang.domain.dto.warehouse.ArrivalBatchDetailView;
import com.dianshang.domain.dto.warehouse.CheckBatchItem;
import com.dianshang.domain.dto.warehouse.CheckBatchRequest;
import com.dianshang.domain.dto.warehouse.CreateArrivalBatchItem;
import com.dianshang.domain.dto.warehouse.CreateArrivalBatchRequest;
import com.dianshang.domain.dto.warehouse.ReceiptItemView;
import com.dianshang.domain.dto.warehouse.SalesOutRequest;
import com.dianshang.domain.dto.warehouse.StockView;
import com.dianshang.domain.dto.warehouse.UpdateArrivalBatchRequest;
import com.dianshang.domain.entity.ArrivalBatch;
import com.dianshang.domain.entity.InboundOrder;
import com.dianshang.domain.entity.PurchaseOrder;
import com.dianshang.domain.entity.PurchaseOrderItem;
import com.dianshang.domain.entity.ReceiptItem;
import com.dianshang.domain.entity.ShortageTicket;
import com.dianshang.domain.entity.Sku;
import com.dianshang.domain.entity.Stock;
import com.dianshang.domain.entity.StockMovement;
import com.dianshang.domain.entity.Supplier;
import com.dianshang.domain.entity.Warehouse;
import com.dianshang.domain.mapper.ArrivalBatchMapper;
import com.dianshang.domain.mapper.InboundOrderMapper;
import com.dianshang.domain.mapper.PurchaseOrderItemMapper;
import com.dianshang.domain.mapper.PurchaseOrderMapper;
import com.dianshang.domain.mapper.ReceiptItemMapper;
import com.dianshang.domain.mapper.ShortageTicketMapper;
import com.dianshang.domain.mapper.SkuMapper;
import com.dianshang.domain.mapper.StockMapper;
import com.dianshang.domain.mapper.StockMovementMapper;
import com.dianshang.domain.mapper.SupplierMapper;
import com.dianshang.domain.mapper.WarehouseMapper;
import com.dianshang.service.finance.FinanceService;
import com.dianshang.service.warehouse.WarehouseService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class WarehouseServiceImpl implements WarehouseService {

    private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final WarehouseMapper warehouseMapper;
    private final ArrivalBatchMapper arrivalBatchMapper;
    private final ReceiptItemMapper receiptItemMapper;
    private final InboundOrderMapper inboundOrderMapper;
    private final PurchaseOrderMapper purchaseOrderMapper;
    private final PurchaseOrderItemMapper purchaseOrderItemMapper;
    private final SupplierMapper supplierMapper;
    private final SkuMapper skuMapper;
    private final StockMapper stockMapper;
    private final StockMovementMapper stockMovementMapper;
    private final ShortageTicketMapper shortageTicketMapper;
    private final FinanceService financeService;

    public WarehouseServiceImpl(WarehouseMapper warehouseMapper,
                                ArrivalBatchMapper arrivalBatchMapper,
                                ReceiptItemMapper receiptItemMapper,
                                InboundOrderMapper inboundOrderMapper,
                                PurchaseOrderMapper purchaseOrderMapper,
                                PurchaseOrderItemMapper purchaseOrderItemMapper,
                                SupplierMapper supplierMapper,
                                SkuMapper skuMapper,
                                StockMapper stockMapper,
                                StockMovementMapper stockMovementMapper,
                                ShortageTicketMapper shortageTicketMapper,
                                FinanceService financeService) {
        this.warehouseMapper = warehouseMapper;
        this.arrivalBatchMapper = arrivalBatchMapper;
        this.receiptItemMapper = receiptItemMapper;
        this.inboundOrderMapper = inboundOrderMapper;
        this.purchaseOrderMapper = purchaseOrderMapper;
        this.purchaseOrderItemMapper = purchaseOrderItemMapper;
        this.supplierMapper = supplierMapper;
        this.skuMapper = skuMapper;
        this.stockMapper = stockMapper;
        this.stockMovementMapper = stockMovementMapper;
        this.shortageTicketMapper = shortageTicketMapper;
        this.financeService = financeService;
    }

    @Override
    public List<Warehouse> listWarehouses() {
        return warehouseMapper.selectList(new LambdaQueryWrapper<Warehouse>().orderByAsc(Warehouse::getId));
    }

    @Override
    @Transactional
    public ArrivalBatchDetailView createBatch(CreateArrivalBatchRequest request) {
        if (request == null || request.getPoId() == null || request.getWarehouseId() == null) {
            throw new BusinessException("请选择采购单和收货仓库");
        }
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new BusinessException("请填写到货明细");
        }
        PurchaseOrder po = purchaseOrderMapper.selectById(request.getPoId());
        if (po == null) {
            throw new BusinessException("采购单不存在");
        }
        if (!"PAID".equals(po.getStatus()) && !"PARTIAL".equals(po.getStatus())) {
            throw new BusinessException("仅已支付或部分到货的采购单可以登记到货");
        }
        Warehouse warehouse = warehouseMapper.selectById(request.getWarehouseId());
        if (warehouse == null) {
            throw new BusinessException("仓库不存在");
        }

        List<PurchaseOrderItem> poItems = purchaseOrderItemMapper.selectList(
                new LambdaQueryWrapper<PurchaseOrderItem>().eq(PurchaseOrderItem::getPoId, po.getId()));
        Map<Long, PurchaseOrderItem> itemMap = new HashMap<>();
        for (PurchaseOrderItem item : poItems) {
            itemMap.put(item.getId(), item);
        }

        // 未入库批次（待质检/已质检）已登记的到货数也要计入占用，防止重复超收
        Map<Long, Integer> pendingByPoItem = new HashMap<>();
        List<ArrivalBatch> pendingBatches = arrivalBatchMapper.selectList(new LambdaQueryWrapper<ArrivalBatch>()
                .eq(ArrivalBatch::getPoId, po.getId())
                .in(ArrivalBatch::getStatus, "ARRIVED", "CHECKED"));
        if (!pendingBatches.isEmpty()) {
            List<Long> pendingBatchIds = new ArrayList<>();
            for (ArrivalBatch b : pendingBatches) {
                pendingBatchIds.add(b.getId());
            }
            List<ReceiptItem> pendingItems = receiptItemMapper.selectList(
                    new LambdaQueryWrapper<ReceiptItem>().in(ReceiptItem::getBatchId, pendingBatchIds));
            for (ReceiptItem pendingItem : pendingItems) {
                pendingByPoItem.merge(pendingItem.getPoItemId(), nvl(pendingItem.getArrivedQty()), Integer::sum);
            }
        }

        Map<Long, Integer> requestSumByPoItem = new HashMap<>();
        for (CreateArrivalBatchItem reqItem : request.getItems()) {
            if (reqItem.getPoItemId() == null) {
                throw new BusinessException("到货明细缺少采购行");
            }
            PurchaseOrderItem poItem = itemMap.get(reqItem.getPoItemId());
            if (poItem == null) {
                throw new BusinessException("到货明细中的采购行不属于该采购单");
            }
            if (reqItem.getArrivedQty() == null || reqItem.getArrivedQty() <= 0) {
                throw new BusinessException("到货数量必须大于0");
            }
            int damaged = nvl(reqItem.getDamagedQty());
            if (damaged < 0) {
                throw new BusinessException("损耗数量不能为负数");
            }
            if (damaged > reqItem.getArrivedQty()) {
                throw new BusinessException("损耗数量(" + damaged + ")不能超过到货数量(" + reqItem.getArrivedQty() + ")");
            }
            requestSumByPoItem.merge(reqItem.getPoItemId(), reqItem.getArrivedQty(), Integer::sum);
            int remaining = nvl(poItem.getQuantity())
                    - nvl(poItem.getReceivedQty())
                    - pendingByPoItem.getOrDefault(reqItem.getPoItemId(), 0);
            if (requestSumByPoItem.get(reqItem.getPoItemId()) > remaining) {
                throw new BusinessException("到货数量超过该行剩余未到数量(" + Math.max(remaining, 0) + ")");
            }
        }

        LocalDateTime now = LocalDateTime.now();
        ArrivalBatch batch = new ArrivalBatch();
        batch.setBatchNo("AB" + now.format(NO_FMT) + ThreadLocalRandom.current().nextInt(100, 1000));
        batch.setPoId(po.getId());
        batch.setWarehouseId(warehouse.getId());
        // 登记到货时已录入到货数与损耗数，批次直接为已质检，等待入库
        batch.setStatus("CHECKED");
        // 快递单号：优先用请求传入的，否则用采购单上的快递单号
        String logisticsNo = request.getLogisticsNo();
        if (logisticsNo == null || logisticsNo.isBlank()) {
            logisticsNo = po.getLogisticsNo();
        }
        batch.setLogisticsNo(logisticsNo);
        batch.setArrivedAt(now);
        batch.setCreatedAt(now);
        arrivalBatchMapper.insert(batch);

        int qualifiedTotal = 0;
        for (CreateArrivalBatchItem reqItem : request.getItems()) {
            int damaged = nvl(reqItem.getDamagedQty());
            ReceiptItem item = new ReceiptItem();
            item.setBatchId(batch.getId());
            item.setPoItemId(reqItem.getPoItemId());
            item.setSkuId(itemMap.get(reqItem.getPoItemId()).getSkuId());
            item.setArrivedQty(reqItem.getArrivedQty());
            item.setDamagedQty(damaged);
            item.setQualifiedQty(reqItem.getArrivedQty() - damaged);
            item.setCheckedAt(now);
            receiptItemMapper.insert(item);
            qualifiedTotal += item.getQualifiedQty();
        }

        // 登记清点完成即预生成入库单（待入库），确认入库时复用这张单、单号不变
        InboundOrder inbound = new InboundOrder();
        inbound.setInboundNo("IN" + now.format(NO_FMT) + ThreadLocalRandom.current().nextInt(100, 1000));
        inbound.setBatchId(batch.getId());
        inbound.setWarehouseId(warehouse.getId());
        inbound.setTotalQty(qualifiedTotal);
        inbound.setStatus("PENDING");
        inbound.setCreatedAt(now);
        inboundOrderMapper.insert(inbound);

        po.setStatus("PARTIAL");
        po.setUpdatedAt(now);
        purchaseOrderMapper.updateById(po);

        return buildDetail(batch);
    }

    @Override
    public PageResult<ArrivalBatchDetailView> listBatches(Long poId, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        LambdaQueryWrapper<ArrivalBatch> qw = new LambdaQueryWrapper<>();
        if (poId != null) {
            qw.eq(ArrivalBatch::getPoId, poId);
        }
        Long total = arrivalBatchMapper.selectCount(qw);
        qw.orderByDesc(ArrivalBatch::getId).last("LIMIT " + (safePage - 1) * safeSize + "," + safeSize);
        List<ArrivalBatch> batches = arrivalBatchMapper.selectList(qw);
        List<ArrivalBatchDetailView> views = new ArrayList<>();
        for (ArrivalBatch batch : batches) {
            views.add(buildDetail(batch));
        }
        return new PageResult<>(total == null ? 0 : total, views);
    }

    @Override
    public List<ArrivalBatchDetailView> listPendingInboundBatches() {
        List<ArrivalBatch> batches = arrivalBatchMapper.selectList(new LambdaQueryWrapper<ArrivalBatch>()
                .in(ArrivalBatch::getStatus, "ARRIVED", "CHECKED")
                .orderByDesc(ArrivalBatch::getId)
                .last("LIMIT 100"));
        List<ArrivalBatchDetailView> views = new ArrayList<>();
        for (ArrivalBatch batch : batches) {
            views.add(buildDetail(batch));
        }
        return views;
    }

    @Override
    public ArrivalBatchDetailView getBatch(Long batchId) {
        return buildDetail(requireBatch(batchId));
    }

    @Override
    @Transactional
    public ArrivalBatchDetailView checkBatch(Long batchId, CheckBatchRequest request) {
        ArrivalBatch batch = requireBatch(batchId);
        if (!"ARRIVED".equals(batch.getStatus())) {
            throw new BusinessException("仅待质检的批次可以质检");
        }
        if (request == null || request.getItems() == null || request.getItems().isEmpty()) {
            throw new BusinessException("请填写质检明细");
        }
        Map<Long, CheckBatchItem> reqMap = new HashMap<>();
        for (CheckBatchItem item : request.getItems()) {
            if (item.getReceiptItemId() == null) {
                throw new BusinessException("质检明细缺少收货行");
            }
            if (reqMap.put(item.getReceiptItemId(), item) != null) {
                throw new BusinessException("质检明细存在重复的收货行");
            }
        }

        List<ReceiptItem> items = receiptItemMapper.selectList(
                new LambdaQueryWrapper<ReceiptItem>().eq(ReceiptItem::getBatchId, batch.getId()));
        int matched = 0;
        for (ReceiptItem item : items) {
            CheckBatchItem reqItem = reqMap.get(item.getId());
            if (reqItem == null) {
                throw new BusinessException("质检明细缺少到货批次中的商品行");
            }
            matched++;
            int qualified = reqItem.getQualifiedQty() == null ? -1 : reqItem.getQualifiedQty();
            int damaged = reqItem.getDamagedQty() == null ? 0 : reqItem.getDamagedQty();
            if (qualified < 0 || damaged < 0) {
                throw new BusinessException("合格数和破损数不能为负数");
            }
            if (qualified + damaged != nvl(item.getArrivedQty())) {
                throw new BusinessException("合格数(" + qualified + ") + 破损数(" + damaged + ") 必须等于到货数(" + item.getArrivedQty() + ")");
            }
            item.setQualifiedQty(qualified);
            item.setDamagedQty(damaged);
            item.setRemark(reqItem.getRemark());
            item.setCheckedAt(LocalDateTime.now());
            receiptItemMapper.updateById(item);
        }
        if (matched != reqMap.size()) {
            throw new BusinessException("质检明细包含不属于该批次的商品行");
        }

        batch.setStatus("CHECKED");
        arrivalBatchMapper.updateById(batch);
        return buildDetail(batch);
    }

    @Override
    @Transactional
    public ArrivalBatchDetailView inbound(Long batchId) {
        ArrivalBatch batch = requireBatch(batchId);
        if (!"CHECKED".equals(batch.getStatus())) {
            throw new BusinessException("仅已质检的批次可以入库");
        }
        List<ReceiptItem> items = receiptItemMapper.selectList(
                new LambdaQueryWrapper<ReceiptItem>().eq(ReceiptItem::getBatchId, batch.getId()));
        int totalQty = 0;
        for (ReceiptItem item : items) {
            totalQty += nvl(item.getQualifiedQty());
        }

        LocalDateTime now = LocalDateTime.now();
        InboundOrder inbound = inboundOrderMapper.selectOne(new LambdaQueryWrapper<InboundOrder>()
                .eq(InboundOrder::getBatchId, batch.getId())
                .last("LIMIT 1"));
        if (inbound == null) {
            inbound = new InboundOrder();
            inbound.setInboundNo("IN" + now.format(NO_FMT) + ThreadLocalRandom.current().nextInt(100, 1000));
            inbound.setBatchId(batch.getId());
            inbound.setWarehouseId(batch.getWarehouseId());
            inbound.setTotalQty(totalQty);
            inbound.setStatus("STORED");
            inbound.setCreatedAt(now);
            inboundOrderMapper.insert(inbound);
        } else {
            // 复用登记时预生成的待入库单：单号不变，状态改为已入库
            inbound.setWarehouseId(batch.getWarehouseId());
            inbound.setTotalQty(totalQty);
            inbound.setStatus("STORED");
            inbound.setCreatedAt(now);
            inboundOrderMapper.updateById(inbound);
        }

        for (ReceiptItem item : items) {
            PurchaseOrderItem poItem = purchaseOrderItemMapper.selectById(item.getPoItemId());
            if (poItem != null) {
                poItem.setReceivedQty(nvl(poItem.getReceivedQty()) + nvl(item.getArrivedQty()));
                poItem.setQualifiedQty(nvl(poItem.getQualifiedQty()) + nvl(item.getQualifiedQty()));
                poItem.setDamagedQty(nvl(poItem.getDamagedQty()) + nvl(item.getDamagedQty()));
                purchaseOrderItemMapper.updateById(poItem);
            }

            // 在途量随到货入库扣减（在途记在 SKU 的第一条库存记录上，SKU 级口径）
            adjustInTransit(item.getSkuId(), -nvl(item.getArrivedQty()));

            int qualified = nvl(item.getQualifiedQty());
            if (qualified > 0) {
                Stock stock = stockMapper.selectOne(new LambdaQueryWrapper<Stock>()
                        .eq(Stock::getSkuId, item.getSkuId())
                        .eq(Stock::getWarehouseId, batch.getWarehouseId()));
                int before = stock == null ? 0 : nvl(stock.getAvailable());
                if (stock == null) {
                    stock = new Stock();
                    stock.setSkuId(item.getSkuId());
                    stock.setWarehouseId(batch.getWarehouseId());
                    stock.setOnHand(qualified);
                    stock.setAvailable(qualified);
                    stock.setInTransit(0);
                    stock.setUpdatedAt(now);
                    stockMapper.insert(stock);
                } else {
                    stock.setOnHand(nvl(stock.getOnHand()) + qualified);
                    stock.setAvailable(before + qualified);
                    stock.setUpdatedAt(now);
                    stockMapper.updateById(stock);
                }

                StockMovement movement = new StockMovement();
                movement.setSkuId(item.getSkuId());
                movement.setWarehouseId(batch.getWarehouseId());
                movement.setChangeType("INBOUND");
                movement.setQuantity(qualified);
                movement.setBeforeQty(before);
                movement.setAfterQty(before + qualified);
                movement.setSourceType("INBOUND_ORDER");
                movement.setSourceNo(inbound.getInboundNo());
                movement.setRemark("到货批次 " + batch.getBatchNo() + " 入库");
                movement.setCreatedAt(now);
                stockMovementMapper.insert(movement);

                // 可卖状态由库存派生：总可用 > 0 才可卖；恢复可卖时关闭该 SKU 的断货记录
                Sku sku = skuMapper.selectById(item.getSkuId());
                if (sku != null) {
                    boolean shouldSell = totalAvailable(item.getSkuId()) > 0;
                    if (!Boolean.valueOf(shouldSell).equals(sku.getSellable())) {
                        sku.setSellable(shouldSell);
                        sku.setUpdatedAt(now);
                        skuMapper.updateById(sku);
                    }
                    if (shouldSell) {
                        List<ShortageTicket> openTickets = shortageTicketMapper.selectList(
                                new LambdaQueryWrapper<ShortageTicket>()
                                        .eq(ShortageTicket::getSkuId, item.getSkuId())
                                        .eq(ShortageTicket::getStatus, "OPEN"));
                        for (ShortageTicket ticket : openTickets) {
                            ticket.setStatus("RESOLVED");
                            ticket.setEndAt(now);
                            shortageTicketMapper.updateById(ticket);
                        }
                    }
                }
            }
        }

        batch.setStatus("STORED");
        arrivalBatchMapper.updateById(batch);

        PurchaseOrder po = purchaseOrderMapper.selectById(batch.getPoId());
        if (po != null && ("PAID".equals(po.getStatus()) || "PARTIAL".equals(po.getStatus()))) {
            List<PurchaseOrderItem> allItems = purchaseOrderItemMapper.selectList(
                    new LambdaQueryWrapper<PurchaseOrderItem>().eq(PurchaseOrderItem::getPoId, po.getId()));
            boolean allDone = !allItems.isEmpty();
            int orderedTotal = 0;
            for (PurchaseOrderItem item : allItems) {
                orderedTotal += nvl(item.getQuantity());
                if (nvl(item.getReceivedQty()) < nvl(item.getQuantity())) {
                    allDone = false;
                }
            }
            po.setStatus(allDone ? "RECEIVED" : "PARTIAL");
            if (allDone) {
                // 全部收齐：申报已发数默认等于采购总数
                po.setSupplierClaimedQty(orderedTotal);
            }
            po.setUpdatedAt(now);
            purchaseOrderMapper.updateById(po);
            if (allDone) {
                // 全部收齐即收货结束 → 自动生成对账单（待老板确认）
                financeService.generate(po.getId());
            }
        }

        return buildDetail(batch);
    }

    @Override
    public PageResult<StockView> listStock(int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Long total = stockMapper.selectCount(new LambdaQueryWrapper<Stock>());
        List<Stock> stocks = stockMapper.selectList(new LambdaQueryWrapper<Stock>()
                .orderByAsc(Stock::getSkuId).orderByAsc(Stock::getWarehouseId)
                .last("LIMIT " + (safePage - 1) * safeSize + "," + safeSize));
        List<StockView> views = new ArrayList<>();
        for (Stock stock : stocks) {
            StockView view = new StockView();
            view.setId(stock.getId());
            view.setSkuId(stock.getSkuId());
            Sku sku = skuMapper.selectById(stock.getSkuId());
            if (sku != null) {
                view.setSkuCode(sku.getSkuCode());
                view.setSkuName(sku.getName());
                view.setUnit(sku.getUnit());
            }
            view.setWarehouseId(stock.getWarehouseId());
            Warehouse warehouse = warehouseMapper.selectById(stock.getWarehouseId());
            view.setWarehouseName(warehouse == null ? null : warehouse.getName());
            view.setOnHand(stock.getOnHand());
            view.setAvailable(stock.getAvailable());
            view.setInTransit(stock.getInTransit());
            views.add(view);
        }
        return new PageResult<>(total == null ? 0 : total, views);
    }

    @Override
    public PageResult<StockMovement> listMovements(Long skuId, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        LambdaQueryWrapper<StockMovement> qw = new LambdaQueryWrapper<>();
        if (skuId != null) {
            qw.eq(StockMovement::getSkuId, skuId);
        }
        Long total = stockMovementMapper.selectCount(qw);
        qw.orderByDesc(StockMovement::getId).last("LIMIT " + (safePage - 1) * safeSize + "," + safeSize);
        return new PageResult<>(total == null ? 0 : total, stockMovementMapper.selectList(qw));
    }

    @Override
    @Transactional
    public ArrivalBatchDetailView updateBatch(Long batchId, UpdateArrivalBatchRequest request) {
        ArrivalBatch batch = requireBatch(batchId);
        if (!"CHECKED".equals(batch.getStatus())) {
            throw new BusinessException("仅「已质检未入库」的批次可以修改，已入库的批次不能再改");
        }
        if (request == null || request.getItems() == null || request.getItems().isEmpty()) {
            throw new BusinessException("请填写到货明细");
        }
        PurchaseOrder po = purchaseOrderMapper.selectById(batch.getPoId());
        if (po == null) {
            throw new BusinessException("采购单不存在");
        }
        List<PurchaseOrderItem> poItems = purchaseOrderItemMapper.selectList(
                new LambdaQueryWrapper<PurchaseOrderItem>().eq(PurchaseOrderItem::getPoId, po.getId()));
        Map<Long, PurchaseOrderItem> poItemMap = new HashMap<>();
        for (PurchaseOrderItem it : poItems) {
            poItemMap.put(it.getId(), it);
        }
        // 其他未入库批次占用（不含本批次）
        Map<Long, Integer> otherPendingByPoItem = new HashMap<>();
        List<ArrivalBatch> pendingOthers = arrivalBatchMapper.selectList(new LambdaQueryWrapper<ArrivalBatch>()
                .eq(ArrivalBatch::getPoId, batch.getPoId())
                .in(ArrivalBatch::getStatus, "ARRIVED", "CHECKED")
                .ne(ArrivalBatch::getId, batch.getId()));
        if (!pendingOthers.isEmpty()) {
            List<Long> otherIds = new ArrayList<>();
            for (ArrivalBatch b : pendingOthers) {
                otherIds.add(b.getId());
            }
            List<ReceiptItem> otherItems = receiptItemMapper.selectList(
                    new LambdaQueryWrapper<ReceiptItem>().in(ReceiptItem::getBatchId, otherIds));
            for (ReceiptItem other : otherItems) {
                otherPendingByPoItem.merge(other.getPoItemId(), nvl(other.getArrivedQty()), Integer::sum);
            }
        }
        List<ReceiptItem> items = receiptItemMapper.selectList(
                new LambdaQueryWrapper<ReceiptItem>().eq(ReceiptItem::getBatchId, batch.getId()));
        Map<Long, ReceiptItem> itemMap = new HashMap<>();
        for (ReceiptItem it : items) {
            itemMap.put(it.getId(), it);
        }

        LocalDateTime now = LocalDateTime.now();
        Map<Long, Integer> reqSumByPoItem = new HashMap<>();
        Set<Long> seen = new HashSet<>();
        int totalArrived = 0;
        int qualifiedTotal = 0;
        for (UpdateArrivalBatchRequest.Item reqItem : request.getItems()) {
            if (reqItem.getReceiptItemId() == null) {
                throw new BusinessException("修改明细缺少行ID");
            }
            ReceiptItem item = itemMap.get(reqItem.getReceiptItemId());
            if (item == null) {
                throw new BusinessException("修改明细中的行不属于该批次");
            }
            if (!seen.add(reqItem.getReceiptItemId())) {
                throw new BusinessException("修改明细存在重复行");
            }
            int arrived = reqItem.getArrivedQty() == null ? 0 : reqItem.getArrivedQty();
            int damaged = reqItem.getDamagedQty() == null ? 0 : reqItem.getDamagedQty();
            if (arrived < 0 || damaged < 0) {
                throw new BusinessException("到货数量和损耗数量不能为负数");
            }
            if (damaged > arrived) {
                throw new BusinessException("损耗数量(" + damaged + ")不能超过到货数量(" + arrived + ")");
            }
            PurchaseOrderItem poItem = poItemMap.get(item.getPoItemId());
            if (poItem == null) {
                throw new BusinessException("采购行不存在");
            }
            reqSumByPoItem.merge(item.getPoItemId(), arrived, Integer::sum);
            int remaining = nvl(poItem.getQuantity()) - nvl(poItem.getReceivedQty())
                    - otherPendingByPoItem.getOrDefault(item.getPoItemId(), 0);
            if (reqSumByPoItem.get(item.getPoItemId()) > remaining) {
                throw new BusinessException("到货数量超过该行剩余未到数量(" + Math.max(remaining, 0) + ")");
            }
            item.setArrivedQty(arrived);
            item.setDamagedQty(damaged);
            item.setQualifiedQty(arrived - damaged);
            item.setCheckedAt(now);
            receiptItemMapper.updateById(item);
            totalArrived += arrived;
            qualifiedTotal += arrived - damaged;
        }
        if (seen.size() != items.size()) {
            throw new BusinessException("修改明细必须包含批次中的全部商品行");
        }
        if (totalArrived <= 0) {
            throw new BusinessException("本批到货数量合计必须大于0");
        }

        if (request.getWarehouseId() != null) {
            Warehouse warehouse = warehouseMapper.selectById(request.getWarehouseId());
            if (warehouse == null) {
                throw new BusinessException("仓库不存在");
            }
            batch.setWarehouseId(warehouse.getId());
        }
        if (request.getLogisticsNo() != null) {
            batch.setLogisticsNo(request.getLogisticsNo().trim());
        }
        arrivalBatchMapper.updateById(batch);

        // 同步刷新预生成的待入库单（单号不变）
        InboundOrder inbound = inboundOrderMapper.selectOne(new LambdaQueryWrapper<InboundOrder>()
                .eq(InboundOrder::getBatchId, batch.getId()).last("LIMIT 1"));
        if (inbound != null && !"STORED".equals(inbound.getStatus())) {
            inbound.setWarehouseId(batch.getWarehouseId());
            inbound.setTotalQty(qualifiedTotal);
            inboundOrderMapper.updateById(inbound);
        }
        return buildDetail(batch);
    }

    private ArrivalBatch requireBatch(Long batchId) {
        ArrivalBatch batch = batchId == null ? null : arrivalBatchMapper.selectById(batchId);
        if (batch == null) {
            throw new BusinessException("到货批次不存在");
        }
        return batch;
    }

    private ArrivalBatchDetailView buildDetail(ArrivalBatch batch) {
        ArrivalBatchDetailView view = new ArrivalBatchDetailView();
        view.setBatch(batch);
        PurchaseOrder po = purchaseOrderMapper.selectById(batch.getPoId());
        if (po != null) {
            view.setPoNo(po.getPoNo());
            Supplier supplier = supplierMapper.selectById(po.getSupplierId());
            view.setShopName(supplier == null ? null : supplier.getShopName());
        }
        Warehouse warehouse = warehouseMapper.selectById(batch.getWarehouseId());
        view.setWarehouseName(warehouse == null ? null : warehouse.getName());
        InboundOrder inbound = inboundOrderMapper.selectOne(new LambdaQueryWrapper<InboundOrder>()
                .eq(InboundOrder::getBatchId, batch.getId())
                .last("LIMIT 1"));
        view.setInbound(inbound);

        List<ReceiptItem> items = receiptItemMapper.selectList(new LambdaQueryWrapper<ReceiptItem>()
                .eq(ReceiptItem::getBatchId, batch.getId())
                .orderByAsc(ReceiptItem::getId));
        List<ReceiptItemView> itemViews = new ArrayList<>();
        for (ReceiptItem item : items) {
            ReceiptItemView itemView = new ReceiptItemView();
            itemView.setId(item.getId());
            itemView.setBatchId(item.getBatchId());
            itemView.setPoItemId(item.getPoItemId());
            itemView.setSkuId(item.getSkuId());
            Sku sku = skuMapper.selectById(item.getSkuId());
            if (sku != null) {
                itemView.setSkuCode(sku.getSkuCode());
                itemView.setSkuName(sku.getName());
                itemView.setUnit(sku.getUnit());
            }
            PurchaseOrderItem poItem = purchaseOrderItemMapper.selectById(item.getPoItemId());
            if (poItem != null) {
                itemView.setOrderedQty(poItem.getQuantity());
                itemView.setPoReceivedQty(poItem.getReceivedQty());
            }
            itemView.setArrivedQty(item.getArrivedQty());
            itemView.setQualifiedQty(item.getQualifiedQty());
            itemView.setDamagedQty(item.getDamagedQty());
            itemView.setRemark(item.getRemark());
            itemView.setCheckedAt(item.getCheckedAt());
            itemViews.add(itemView);
        }
        view.setItems(itemViews);
        return view;
    }

    @Override
    @Transactional
    public void salesOut(SalesOutRequest request) {
        if (request == null || request.getSkuId() == null || request.getWarehouseId() == null) {
            throw new BusinessException("请选择商品和出库仓库");
        }
        if (request.getQuantity() == null || request.getQuantity() <= 0) {
            throw new BusinessException("出库数量必须大于0");
        }
        Sku sku = skuMapper.selectById(request.getSkuId());
        if (sku == null) {
            throw new BusinessException("商品不存在");
        }
        Warehouse warehouse = warehouseMapper.selectById(request.getWarehouseId());
        if (warehouse == null) {
            throw new BusinessException("仓库不存在");
        }
        Stock stock = stockMapper.selectOne(new LambdaQueryWrapper<Stock>()
                .eq(Stock::getSkuId, request.getSkuId())
                .eq(Stock::getWarehouseId, request.getWarehouseId()));
        int available = stock == null ? 0 : nvl(stock.getAvailable());
        if (available < request.getQuantity()) {
            throw new BusinessException("该仓可用库存不足（当前可卖 " + available + " 件）");
        }

        LocalDateTime now = LocalDateTime.now();
        int qty = request.getQuantity();
        int before = available;
        stock.setAvailable(before - qty);
        stock.setOnHand(Math.max(nvl(stock.getOnHand()) - qty, 0));
        stock.setUpdatedAt(now);
        stockMapper.updateById(stock);

        StockMovement movement = new StockMovement();
        movement.setSkuId(request.getSkuId());
        movement.setWarehouseId(request.getWarehouseId());
        movement.setChangeType("SALES_OUT");
        movement.setQuantity(-qty);
        movement.setBeforeQty(before);
        movement.setAfterQty(before - qty);
        movement.setSourceType("SALES_ORDER");
        movement.setSourceNo("SO" + now.format(NO_FMT) + ThreadLocalRandom.current().nextInt(100, 1000));
        movement.setRemark(request.getRemark() == null || request.getRemark().isBlank() ? "模拟店铺销售出库" : request.getRemark().trim());
        movement.setCreatedAt(now);
        stockMovementMapper.insert(movement);

        // 可卖状态由库存派生：所有仓总可用归零 → 不可卖，并新建断货记录
        if (totalAvailable(request.getSkuId()) <= 0) {
            if (!Boolean.FALSE.equals(sku.getSellable())) {
                sku.setSellable(false);
                sku.setUpdatedAt(now);
                skuMapper.updateById(sku);
            }
            Long openCount = shortageTicketMapper.selectCount(new LambdaQueryWrapper<ShortageTicket>()
                    .eq(ShortageTicket::getSkuId, request.getSkuId())
                    .eq(ShortageTicket::getStatus, "OPEN"));
            if (openCount == null || openCount == 0) {
                ShortageTicket ticket = new ShortageTicket();
                ticket.setSkuId(request.getSkuId());
                ticket.setStartAt(now);
                ticket.setStatus("OPEN");
                ticket.setRemark("店铺断货（销售出库耗尽库存）");
                shortageTicketMapper.insert(ticket);
            }
        }
    }

    /** 某 SKU 所有仓库可用数量合计 */
    private int totalAvailable(Long skuId) {
        List<Stock> stocks = stockMapper.selectList(new LambdaQueryWrapper<Stock>().eq(Stock::getSkuId, skuId));
        int total = 0;
        for (Stock stock : stocks) {
            total += nvl(stock.getAvailable());
        }
        return total;
    }

    private int nvl(Integer v) {
        return v == null ? 0 : v;
    }

    /** 维护库存表的在途数（记在 SKU 的第一条库存记录上），不会减成负数 */
    private void adjustInTransit(Long skuId, int delta) {
        List<Stock> rows = stockMapper.selectList(new LambdaQueryWrapper<Stock>()
                .eq(Stock::getSkuId, skuId).orderByAsc(Stock::getId).last("LIMIT 1"));
        if (rows.isEmpty()) {
            return;
        }
        Stock stock = rows.get(0);
        stock.setInTransit(Math.max(nvl(stock.getInTransit()) + delta, 0));
        stock.setUpdatedAt(LocalDateTime.now());
        stockMapper.updateById(stock);
    }
}
