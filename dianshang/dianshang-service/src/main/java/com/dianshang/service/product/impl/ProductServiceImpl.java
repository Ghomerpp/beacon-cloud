package com.dianshang.service.product.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.dianshang.common.BusinessException;
import com.dianshang.domain.dto.product.SkuPage;
import com.dianshang.domain.dto.product.SkuView;
import com.dianshang.domain.dto.product.UpdateSkuRequest;
import com.dianshang.domain.dto.purchase.SkuSourceView;
import com.dianshang.domain.entity.ShortageTicket;
import com.dianshang.domain.entity.Sku;
import com.dianshang.domain.entity.SkuImage;
import com.dianshang.domain.entity.Stock;
import com.dianshang.domain.entity.StockMovement;
import com.dianshang.domain.entity.Warehouse;
import com.dianshang.domain.mapper.ShortageTicketMapper;
import com.dianshang.domain.mapper.SkuImageMapper;
import com.dianshang.domain.mapper.SkuMapper;
import com.dianshang.domain.mapper.StockMapper;
import com.dianshang.domain.mapper.StockMovementMapper;
import com.dianshang.domain.mapper.WarehouseMapper;
import com.dianshang.service.product.ProductService;
import com.dianshang.service.purchase.PurchaseService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class ProductServiceImpl implements ProductService {

    private final SkuMapper skuMapper;
    private final SkuImageMapper skuImageMapper;
    private final StockMapper stockMapper;
    private final StockMovementMapper stockMovementMapper;
    private final ShortageTicketMapper shortageTicketMapper;
    private final WarehouseMapper warehouseMapper;
    private final PurchaseService purchaseService;
    /** 二级密码：编辑 SKU 时修改库存需要校验 */
    private final String secondaryPassword;

    public ProductServiceImpl(SkuMapper skuMapper,
                              SkuImageMapper skuImageMapper,
                              StockMapper stockMapper,
                              StockMovementMapper stockMovementMapper,
                              ShortageTicketMapper shortageTicketMapper,
                              WarehouseMapper warehouseMapper,
                              PurchaseService purchaseService,
                              @Value("${dianshang.secondary-password:admin2}") String secondaryPassword) {
        this.skuMapper = skuMapper;
        this.skuImageMapper = skuImageMapper;
        this.stockMapper = stockMapper;
        this.stockMovementMapper = stockMovementMapper;
        this.shortageTicketMapper = shortageTicketMapper;
        this.warehouseMapper = warehouseMapper;
        this.purchaseService = purchaseService;
        this.secondaryPassword = secondaryPassword;
    }

    @Override
    public SkuPage listSkus(String keyword, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);

        LambdaQueryWrapper<Sku> qw = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim();
            qw.and(w -> w.like(Sku::getName, kw).or().like(Sku::getSkuCode, kw));
        }
        Long total = skuMapper.selectCount(qw);

        int offset = (safePage - 1) * safeSize;
        qw.orderByAsc(Sku::getId).last("LIMIT " + offset + "," + safeSize);
        List<Sku> skus = skuMapper.selectList(qw);

        List<SkuView> views = new ArrayList<>();
        for (Sku sku : skus) {
            SkuView view = new SkuView();
            view.setId(sku.getId());
            view.setSkuCode(sku.getSkuCode());
            view.setName(sku.getName());
            view.setCategory(sku.getCategory());
            view.setSpec(sku.getSpec());
            view.setUnit(sku.getUnit());
            view.setCustomFlag(sku.getCustomFlag());
            view.setSafetyStock(sku.getSafetyStock());
            view.setReferencePrice(sku.getReferencePrice());
            view.setSellable(sku.getSellable());
            view.setStatus(sku.getStatus());

            List<SkuImage> images = skuImageMapper.selectList(new LambdaQueryWrapper<SkuImage>()
                    .eq(SkuImage::getSkuId, sku.getId())
                    .orderByDesc(SkuImage::getIsPrimary)
                    .orderByAsc(SkuImage::getId));
            if (!images.isEmpty()) {
                view.setImagePath(images.get(0).getImagePath());
            }

            List<Stock> stocks = stockMapper.selectList(new LambdaQueryWrapper<Stock>().eq(Stock::getSkuId, sku.getId()));
            int available = 0;
            for (Stock stock : stocks) {
                available += stock.getAvailable() == null ? 0 : stock.getAvailable();
            }
            view.setAvailableStock(available);

            List<SkuSourceView> sources = purchaseService.listSourcesBySku(sku.getId());
            if (!sources.isEmpty()) {
                view.setDefaultSource(sources.get(0));
            }
            views.add(view);
        }

        SkuPage result = new SkuPage();
        result.setTotal(total == null ? 0 : total);
        result.setRecords(views);
        return result;
    }

    @Override
    @Transactional
    public SkuView updateSku(Long skuId, UpdateSkuRequest request) {
        if (request == null) {
            throw new BusinessException("请求不能为空");
        }
        Sku sku = skuId == null ? null : skuMapper.selectById(skuId);
        if (sku == null) {
            throw new BusinessException("商品不存在");
        }
        if (request.getName() == null || request.getName().isBlank()) {
            throw new BusinessException("商品名称不能为空");
        }
        String name = request.getName().trim();
        if (name.length() > 200) {
            throw new BusinessException("商品名称不能超过200字");
        }
        if (request.getSafetyStock() == null || request.getSafetyStock() < 0) {
            throw new BusinessException("安全库存必须是大于等于 0 的整数");
        }
        if (!"ACTIVE".equals(request.getStatus()) && !"DISABLED".equals(request.getStatus())) {
            throw new BusinessException("状态只能是 ACTIVE（启用）或 DISABLED（停用）");
        }
        if (request.getReferencePrice() != null && request.getReferencePrice().signum() < 0) {
            throw new BusinessException("参考售价不能为负数");
        }
        // 修改库存需二级密码：先校验
        Integer targetStock = request.getAvailableStock();
        List<Stock> stocks = stockMapper.selectList(new LambdaQueryWrapper<Stock>().eq(Stock::getSkuId, skuId));
        int currentTotal = stocks.stream().mapToInt(s -> s.getAvailable() == null ? 0 : s.getAvailable()).sum();
        boolean stockChanged = targetStock != null && targetStock != currentTotal;
        if (targetStock != null && targetStock < 0) {
            throw new BusinessException("库存数量不能为负数");
        }
        if (stockChanged && (request.getSecondaryPassword() == null
                || !secondaryPassword.equals(request.getSecondaryPassword()))) {
            throw new BusinessException("二级密码错误，无法修改库存");
        }
        LambdaUpdateWrapper<Sku> uw = new LambdaUpdateWrapper<Sku>()
                .eq(Sku::getId, skuId)
                .set(Sku::getName, name)
                .set(Sku::getCategory, trimToNull(request.getCategory()))
                .set(Sku::getSpec, trimToNull(request.getSpec()))
                .set(Sku::getSafetyStock, request.getSafetyStock())
                .set(Sku::getReferencePrice, request.getReferencePrice() == null ? null
                        : request.getReferencePrice().setScale(2, RoundingMode.HALF_UP))
                .set(Sku::getStatus, request.getStatus())
                .set(Sku::getUpdatedAt, LocalDateTime.now());
        skuMapper.update(null, uw);
        if (stockChanged) {
            adjustStock(sku, stocks, targetStock - currentTotal, targetStock);
        }
        return buildView(skuMapper.selectById(skuId));
    }

    /** 手动调整库存：差额记到 SKU 的第一条库存记录，写 ADJUST 流水，联动可卖/断货 */
    private void adjustStock(Sku sku, List<Stock> stocks, int delta, int newTotal) {
        LocalDateTime now = LocalDateTime.now();
        Stock row;
        if (stocks.isEmpty()) {
            List<Warehouse> whs = warehouseMapper.selectList(new LambdaQueryWrapper<Warehouse>()
                    .orderByAsc(Warehouse::getId).last("LIMIT 1"));
            if (whs.isEmpty()) {
                throw new BusinessException("没有可用仓库，无法调整库存");
            }
            row = new Stock();
            row.setSkuId(sku.getId());
            row.setWarehouseId(whs.get(0).getId());
            row.setOnHand(Math.max(delta, 0));
            row.setAvailable(Math.max(delta, 0));
            row.setInTransit(0);
            row.setUpdatedAt(now);
            stockMapper.insert(row);
        } else {
            row = stocks.get(0);
            int after = nvl(row.getAvailable()) + delta;
            if (after < 0) {
                after = 0;
            }
            int onHand = nvl(row.getOnHand()) + delta;
            row.setOnHand(Math.max(onHand, after));
            row.setAvailable(after);
            row.setUpdatedAt(now);
            stockMapper.updateById(row);
        }

        StockMovement mv = new StockMovement();
        mv.setSkuId(sku.getId());
        mv.setWarehouseId(row.getWarehouseId());
        mv.setChangeType("ADJUST");
        mv.setQuantity(delta);
        mv.setBeforeQty(newTotal - delta);
        mv.setAfterQty(newTotal);
        mv.setSourceType("MANUAL");
        mv.setSourceNo("ADJ" + System.currentTimeMillis());
        mv.setRemark("商品与货源编辑：手动调整库存（二级密码校验）");
        mv.setCreatedAt(now);
        stockMovementMapper.insert(mv);

        // 可卖状态由总可用库存派生；总可用归零 → 不可卖 + 新建断货记录；恢复 → 可卖 + 关闭断货
        Sku fresh = skuMapper.selectById(sku.getId());
        if (fresh != null) {
            boolean sellable = newTotal > 0;
            if (!Boolean.valueOf(sellable).equals(fresh.getSellable())) {
                fresh.setSellable(sellable);
                fresh.setUpdatedAt(now);
                skuMapper.updateById(fresh);
            }
        }
        if (newTotal > 0) {
            List<ShortageTicket> openTickets = shortageTicketMapper.selectList(new LambdaQueryWrapper<ShortageTicket>()
                    .eq(ShortageTicket::getSkuId, sku.getId())
                    .eq(ShortageTicket::getStatus, "OPEN"));
            for (ShortageTicket ticket : openTickets) {
                ticket.setStatus("RESOLVED");
                ticket.setEndAt(now);
                shortageTicketMapper.updateById(ticket);
            }
        } else {
            Long openCount = shortageTicketMapper.selectCount(new LambdaQueryWrapper<ShortageTicket>()
                    .eq(ShortageTicket::getSkuId, sku.getId())
                    .eq(ShortageTicket::getStatus, "OPEN"));
            if (openCount == null || openCount == 0) {
                ShortageTicket ticket = new ShortageTicket();
                ticket.setSkuId(sku.getId());
                ticket.setStartAt(now);
                ticket.setStatus("OPEN");
                ticket.setRemark("库存手动调整为0，店铺断货");
                shortageTicketMapper.insert(ticket);
            }
        }
    }

    private int nvl(Integer v) {
        return v == null ? 0 : v;
    }

    private SkuView buildView(Sku sku) {
        SkuView view = new SkuView();
        view.setId(sku.getId());
        view.setSkuCode(sku.getSkuCode());
        view.setName(sku.getName());
        view.setCategory(sku.getCategory());
        view.setSpec(sku.getSpec());
        view.setUnit(sku.getUnit());
        view.setCustomFlag(sku.getCustomFlag());
        view.setSafetyStock(sku.getSafetyStock());
        view.setReferencePrice(sku.getReferencePrice());
        view.setSellable(sku.getSellable());
        view.setStatus(sku.getStatus());

        List<SkuImage> images = skuImageMapper.selectList(new LambdaQueryWrapper<SkuImage>()
                .eq(SkuImage::getSkuId, sku.getId())
                .orderByDesc(SkuImage::getIsPrimary)
                .orderByAsc(SkuImage::getId));
        if (!images.isEmpty()) {
            view.setImagePath(images.get(0).getImagePath());
        }

        List<Stock> stocks = stockMapper.selectList(new LambdaQueryWrapper<Stock>().eq(Stock::getSkuId, sku.getId()));
        int available = 0;
        for (Stock stock : stocks) {
            available += stock.getAvailable() == null ? 0 : stock.getAvailable();
        }
        view.setAvailableStock(available);

        List<SkuSourceView> sources = purchaseService.listSourcesBySku(sku.getId());
        if (!sources.isEmpty()) {
            view.setDefaultSource(sources.get(0));
        }
        return view;
    }

    private String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
