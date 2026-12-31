package com.dianshang.service.offer.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dianshang.common.BusinessException;
import com.dianshang.domain.dto.offer.BatchCreateSkuResult;
import com.dianshang.domain.dto.offer.OfferPoolPage;
import com.dianshang.domain.dto.offer.OfferPoolView;
import com.dianshang.domain.dto.product.SkuView;
import com.dianshang.domain.dto.purchase.SkuSourceView;
import com.dianshang.domain.entity.Offer1688;
import com.dianshang.domain.entity.Sku;
import com.dianshang.domain.entity.SkuImage;
import com.dianshang.domain.entity.SkuSource;
import com.dianshang.domain.entity.Stock;
import com.dianshang.domain.entity.Supplier;
import com.dianshang.domain.entity.Warehouse;
import com.dianshang.domain.mapper.Offer1688Mapper;
import com.dianshang.domain.mapper.SkuImageMapper;
import com.dianshang.domain.mapper.SkuMapper;
import com.dianshang.domain.mapper.SkuSourceMapper;
import com.dianshang.domain.mapper.StockMapper;
import com.dianshang.domain.mapper.SupplierMapper;
import com.dianshang.domain.mapper.WarehouseMapper;
import com.dianshang.service.offer.OfferPoolService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class OfferPoolServiceImpl implements OfferPoolService {

    private static final Pattern SKU_CODE_NUM = Pattern.compile("^SKU(\\d+)$");

    private final Offer1688Mapper offer1688Mapper;
    private final SkuSourceMapper skuSourceMapper;
    private final SkuMapper skuMapper;
    private final SupplierMapper supplierMapper;
    private final SkuImageMapper skuImageMapper;
    private final StockMapper stockMapper;
    private final WarehouseMapper warehouseMapper;
    private final String dataDir;

    public OfferPoolServiceImpl(Offer1688Mapper offer1688Mapper,
                                SkuSourceMapper skuSourceMapper,
                                SkuMapper skuMapper,
                                SupplierMapper supplierMapper,
                                SkuImageMapper skuImageMapper,
                                StockMapper stockMapper,
                                WarehouseMapper warehouseMapper,
                                @Value("${dianshang.data-dir:data}") String dataDir) {
        this.offer1688Mapper = offer1688Mapper;
        this.skuSourceMapper = skuSourceMapper;
        this.skuMapper = skuMapper;
        this.supplierMapper = supplierMapper;
        this.skuImageMapper = skuImageMapper;
        this.stockMapper = stockMapper;
        this.warehouseMapper = warehouseMapper;
        this.dataDir = dataDir;
    }

    @Override
    public OfferPoolPage list(String keyword, String offerId, boolean onlyUnbound, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);

        LambdaQueryWrapper<Offer1688> qw = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.like(Offer1688::getTitle, keyword.trim());
        }
        if (offerId != null && !offerId.isBlank()) {
            qw.eq(Offer1688::getOfferId, offerId.trim());
        }
        if (onlyUnbound) {
            qw.notInSql(Offer1688::getOfferId, "SELECT offer_id FROM sku_source WHERE status = 'ACTIVE'");
        }
        Long total = offer1688Mapper.selectCount(qw);

        int offset = (safePage - 1) * safeSize;
        qw.orderByAsc(Offer1688::getId).last("LIMIT " + offset + "," + safeSize);
        List<Offer1688> offers = offer1688Mapper.selectList(qw);

        // 已建档映射：offerId -> skuCode
        Map<String, String> boundMap = new HashMap<>();
        List<SkuSource> sources = skuSourceMapper.selectList(new LambdaQueryWrapper<SkuSource>()
                .eq(SkuSource::getStatus, "ACTIVE"));
        Map<Long, String> skuCodeCache = new HashMap<>();
        for (SkuSource source : sources) {
            String code = skuCodeCache.computeIfAbsent(source.getSkuId(), id -> {
                Sku sku = skuMapper.selectById(id);
                return sku == null ? "" : sku.getSkuCode();
            });
            boundMap.put(source.getOfferId(), code);
        }

        Map<Long, Supplier> supplierCache = new HashMap<>();
        List<OfferPoolView> records = new ArrayList<>();
        for (Offer1688 offer : offers) {
            OfferPoolView view = new OfferPoolView();
            view.setOfferId(offer.getOfferId());
            view.setTitle(offer.getTitle());
            view.setPriceMin(offer.getPriceMin());
            view.setPriceMax(offer.getPriceMax());
            view.setMoq(offer.getMoq());
            view.setUnit(offer.getUnit());
            view.setMainImageUrl(offer.getMainImageUrl());
            view.setLocalImage(localImagePath(offer.getOfferId()));
            view.setCategory(offer.getCategory());
            view.setSourceUrl(offer.getSourceUrl());
            if (offer.getSupplierId() != null) {
                Supplier supplier = supplierCache.computeIfAbsent(offer.getSupplierId(), supplierMapper::selectById);
                if (supplier != null) {
                    view.setSupplierId(String.valueOf(supplier.getId()));
                    view.setShopName(supplier.getShopName());
                    view.setCompanyName(supplier.getCompanyName());
                    view.setLocation(supplier.getLocation());
                }
            }
            String boundSkuCode = boundMap.get(offer.getOfferId());
            view.setBound(boundSkuCode != null);
            view.setBoundSkuCode(boundSkuCode);
            records.add(view);
        }

        OfferPoolPage result = new OfferPoolPage();
        result.setTotal(total == null ? 0 : total);
        result.setRecords(records);
        return result;
    }

    @Override
    @Transactional
    public SkuView createSku(String offerId, String name, Integer safetyStock, boolean force) {
        if (offerId == null || offerId.isBlank()) {
            throw new BusinessException("缺少 1688 商品ID");
        }
        Offer1688 offer = offer1688Mapper.selectOne(new LambdaQueryWrapper<Offer1688>()
                .eq(Offer1688::getOfferId, offerId)
                .last("LIMIT 1"));
        if (offer == null) {
            throw new BusinessException("1688 商品不存在：" + offerId);
        }
        if (offer.getSupplierId() == null) {
            throw new BusinessException("该 1688 商品缺少供应商信息，无法建档");
        }
        if (offer.getPriceMin() == null) {
            throw new BusinessException("该 1688 商品缺少价格信息，无法建档");
        }
        Long bound = skuSourceMapper.selectCount(new LambdaQueryWrapper<SkuSource>()
                .eq(SkuSource::getOfferId, offerId)
                .eq(SkuSource::getStatus, "ACTIVE"));
        if (bound != null && bound > 0 && !force) {
            Sku exist = findSkuByOffer(offerId);
            throw new BusinessException("该 1688 商品已建档为 " + (exist == null ? "SKU" : exist.getSkuCode()) + "，无需重复建档");
        }

        LocalDateTime now = LocalDateTime.now();
        Sku sku = new Sku();
        sku.setSkuCode(nextSkuCode());
        String skuName = (name == null || name.isBlank()) ? truncate(offer.getTitle(), 60) : name.trim();
        sku.setName(skuName);
        sku.setCategory(offer.getCategory());
        sku.setSpec(offer.getMoq() != null ? "起订 " + offer.getMoq() + (offer.getUnit() == null ? "件" : offer.getUnit()) : null);
        sku.setUnit(offer.getUnit() == null || offer.getUnit().isBlank() ? "个" : offer.getUnit());
        sku.setCustomFlag(false);
        // 新建档默认安全库存 0，避免批量建档后产生大量低库存预警（需要时可再配置）
        sku.setSafetyStock(safetyStock == null ? 0 : Math.max(safetyStock, 0));
        sku.setSellable(false);
        sku.setStatus("ACTIVE");
        sku.setCreatedAt(now);
        sku.setUpdatedAt(now);
        skuMapper.insert(sku);

        SkuSource source = new SkuSource();
        source.setSkuId(sku.getId());
        source.setOfferId(offerId);
        source.setSupplierId(offer.getSupplierId());
        source.setPurchasePrice(offer.getPriceMin());
        source.setMoq(offer.getMoq() == null || offer.getMoq() < 1 ? 1 : offer.getMoq());
        source.setIsDefault(true);
        source.setStatus("ACTIVE");
        source.setCreatedAt(now);
        skuSourceMapper.insert(source);

        String imagePath = copyImageToSkuDir(offerId);
        if (imagePath != null) {
            SkuImage image = new SkuImage();
            image.setSkuId(sku.getId());
            image.setImagePath(imagePath);
            image.setSource("OFFER");
            image.setIsPrimary(true);
            image.setCreatedAt(now);
            skuImageMapper.insert(image);
        }

        // 默认第一个仓库建 0 库存记录
        List<Warehouse> warehouses = warehouseMapper.selectList(new LambdaQueryWrapper<Warehouse>()
                .orderByAsc(Warehouse::getId).last("LIMIT 1"));
        if (!warehouses.isEmpty()) {
            Stock stock = new Stock();
            stock.setSkuId(sku.getId());
            stock.setWarehouseId(warehouses.get(0).getId());
            stock.setOnHand(0);
            stock.setAvailable(0);
            stock.setInTransit(0);
            stock.setUpdatedAt(now);
            stockMapper.insert(stock);
        }

        return toSkuView(sku, offer, source, imagePath);
    }

    @Override
    public BatchCreateSkuResult batchCreate(int count) {
        int safeCount = Math.min(Math.max(count, 1), 200);
        List<Offer1688> candidates = offer1688Mapper.selectList(new LambdaQueryWrapper<Offer1688>()
                .isNotNull(Offer1688::getPriceMin)
                .isNotNull(Offer1688::getSupplierId)
                .notInSql(Offer1688::getOfferId, "SELECT offer_id FROM sku_source WHERE status = 'ACTIVE'")
                .orderByAsc(Offer1688::getId)
                .last("LIMIT " + safeCount));
        BatchCreateSkuResult result = new BatchCreateSkuResult();
        for (Offer1688 offer : candidates) {
            try {
                createSku(offer.getOfferId(), null, 0, false);
                result.setCreated(result.getCreated() + 1);
            } catch (Exception e) {
                result.setFailed(result.getFailed() + 1);
            }
        }
        return result;
    }

    private Sku findSkuByOffer(String offerId) {
        SkuSource source = skuSourceMapper.selectOne(new LambdaQueryWrapper<SkuSource>()
                .eq(SkuSource::getOfferId, offerId)
                .eq(SkuSource::getStatus, "ACTIVE")
                .last("LIMIT 1"));
        return source == null ? null : skuMapper.selectById(source.getSkuId());
    }

    private String nextSkuCode() {
        List<Sku> skus = skuMapper.selectList(new LambdaQueryWrapper<Sku>().select(Sku::getSkuCode));
        int max = 0;
        for (Sku sku : skus) {
            if (sku.getSkuCode() == null) {
                continue;
            }
            Matcher m = SKU_CODE_NUM.matcher(sku.getSkuCode());
            if (m.matches()) {
                max = Math.max(max, Integer.parseInt(m.group(1)));
            }
        }
        return String.format("SKU%04d", max + 1);
    }

    /** 把 offers/<offerId>_0.jpg 复制到 skus/ 下，返回相对路径；本地没有图返回 null */
    private String copyImageToSkuDir(String offerId) {
        try {
            Path src = Paths.get(dataDir, "images", "offers", offerId + "_0.jpg");
            if (!Files.isRegularFile(src)) {
                return null;
            }
            Path dst = Paths.get(dataDir, "images", "skus", offerId + "_0.jpg");
            Files.createDirectories(dst.getParent());
            if (!Files.isRegularFile(dst)) {
                Files.copy(src, dst, StandardCopyOption.REPLACE_EXISTING);
            }
            return "skus/" + offerId + "_0.jpg";
        } catch (Exception e) {
            return null;
        }
    }

    private String localImagePath(String offerId) {
        Path path = Paths.get(dataDir, "images", "offers", offerId + "_0.jpg");
        return Files.isRegularFile(path) ? "offers/" + offerId + "_0.jpg" : null;
    }

    private SkuView toSkuView(Sku sku, Offer1688 offer, SkuSource source, String imagePath) {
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
        view.setImagePath(imagePath);
        view.setAvailableStock(0);
        SkuSourceView srcView = new SkuSourceView();
        srcView.setSourceId(source.getId());
        srcView.setSkuId(sku.getId());
        srcView.setOfferId(offer.getOfferId());
        srcView.setSupplierId(offer.getSupplierId());
        srcView.setOfferTitle(offer.getTitle());
        srcView.setPurchasePrice(offer.getPriceMin());
        srcView.setMoq(source.getMoq());
        srcView.setIsDefault(true);
        Supplier supplier = supplierMapper.selectById(offer.getSupplierId());
        if (supplier != null) {
            srcView.setShopName(supplier.getShopName());
        }
        view.setDefaultSource(srcView);
        return view;
    }

    private String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max);
    }
}
