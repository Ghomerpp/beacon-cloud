package com.dianshang.service.demo.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dianshang.common.BusinessException;
import com.dianshang.domain.entity.Offer1688;
import com.dianshang.domain.entity.ShortageTicket;
import com.dianshang.domain.entity.Sku;
import com.dianshang.domain.entity.SkuImage;
import com.dianshang.domain.entity.SkuSource;
import com.dianshang.domain.entity.Stock;
import com.dianshang.domain.entity.SysUser;
import com.dianshang.domain.entity.Warehouse;
import com.dianshang.domain.mapper.Offer1688Mapper;
import com.dianshang.domain.mapper.ShortageTicketMapper;
import com.dianshang.domain.mapper.SkuImageMapper;
import com.dianshang.domain.mapper.SkuMapper;
import com.dianshang.domain.mapper.SkuSourceMapper;
import com.dianshang.domain.mapper.StockMapper;
import com.dianshang.domain.mapper.SysUserMapper;
import com.dianshang.domain.mapper.WarehouseMapper;
import com.dianshang.service.auth.PasswordUtil;
import com.dianshang.service.auth.TokenStore;
import com.dianshang.service.demo.DemoDataService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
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

@Service
public class DemoDataServiceImpl implements DemoDataService {

    private static final Logger log = LoggerFactory.getLogger(DemoDataServiceImpl.class);
    private static final String DEFAULT_PASSWORD = "123456";

    /** 需要清空的业务表（不含 supplier / offer_1688 真实采集数据） */
    private static final String[] CLEAR_TABLES = {
            "payment", "reconciliation_item", "reconciliation", "stock_movement", "stock",
            "inbound_order", "receipt_item", "arrival_batch", "purchase_order_item", "purchase_order",
            "purchase_need", "shortage_ticket", "sku_source", "sku_image", "sku", "warehouse", "sys_user"
    };

    private final SysUserMapper sysUserMapper;
    private final WarehouseMapper warehouseMapper;
    private final SkuMapper skuMapper;
    private final SkuSourceMapper skuSourceMapper;
    private final SkuImageMapper skuImageMapper;
    private final Offer1688Mapper offer1688Mapper;
    private final StockMapper stockMapper;
    private final ShortageTicketMapper shortageTicketMapper;
    private final JdbcTemplate jdbcTemplate;
    private final TokenStore tokenStore;
    private final String dataDir;

    public DemoDataServiceImpl(SysUserMapper sysUserMapper,
                               WarehouseMapper warehouseMapper,
                               SkuMapper skuMapper,
                               SkuSourceMapper skuSourceMapper,
                               SkuImageMapper skuImageMapper,
                               Offer1688Mapper offer1688Mapper,
                               StockMapper stockMapper,
                               ShortageTicketMapper shortageTicketMapper,
                               JdbcTemplate jdbcTemplate,
                               TokenStore tokenStore,
                               @Value("${dianshang.data-dir:data}") String dataDir) {
        this.sysUserMapper = sysUserMapper;
        this.warehouseMapper = warehouseMapper;
        this.skuMapper = skuMapper;
        this.skuSourceMapper = skuSourceMapper;
        this.skuImageMapper = skuImageMapper;
        this.offer1688Mapper = offer1688Mapper;
        this.stockMapper = stockMapper;
        this.shortageTicketMapper = shortageTicketMapper;
        this.jdbcTemplate = jdbcTemplate;
        this.tokenStore = tokenStore;
        this.dataDir = dataDir;
    }

    /** 演示 SKU 配置：商品主数据与货源来自真实 1688 offer，库存/断货为自备业务场景数据 */
    private static class SkuSeed {
        String code;
        String name;
        String category;
        String spec;
        String unit;
        boolean custom;
        int safetyStock;
        String referencePrice;
        String offerId;
        String purchasePrice;
        String warehouseCode;
        int stock;
        boolean sellable;
        int shortageDays;

        SkuSeed(String code, String name, String category, String spec, String unit, boolean custom,
                int safetyStock, String referencePrice, String offerId, String purchasePrice,
                String warehouseCode, int stock, boolean sellable, int shortageDays) {
            this.code = code;
            this.name = name;
            this.category = category;
            this.spec = spec;
            this.unit = unit;
            this.custom = custom;
            this.safetyStock = safetyStock;
            this.referencePrice = referencePrice;
            this.offerId = offerId;
            this.purchasePrice = purchasePrice;
            this.warehouseCode = warehouseCode;
            this.stock = stock;
            this.sellable = sellable;
            this.shortageDays = shortageDays;
        }
    }

    private List<SkuSeed> skuSeeds() {
        List<SkuSeed> list = new ArrayList<>();
        // SKU0001：老王故事主角（100 个定制品，断货 2 天，库存 0）
        list.add(new SkuSeed("SKU0001", "750ml 磨砂保温杯（定制款）", "保温杯", "750ml 304不锈钢 磨砂", "个", true,
                30, "39.90", "674035283676", "16.00", "YW", 0, false, 2));
        list.add(new SkuSeed("SKU0002", "316 陶瓷内胆冰霸杯", "保温杯", "大容量 316陶瓷内胆", "个", true,
                20, "32.00", "932062785909", "11.00", "YW", 8, true, 0));
        list.add(new SkuSeed("SKU0003", "迷你吸管保温杯", "保温杯", "小容量 吸管款", "个", false,
                25, "29.90", "1102694187665", "12.50", "YW", 60, true, 0));
        list.add(new SkuSeed("SKU0004", "苹果造型儿童保温杯", "保温杯", "儿童吸管款", "个", false,
                20, "35.00", "1002603545061", "13.00", "SZ", 5, true, 0));
        list.add(new SkuSeed("SKU0005", "巨无霸吸管冰霸杯", "保温杯", "大容量 带手柄", "个", false,
                20, "25.00", "1058314318871", "7.87", "YW", 0, false, 1));
        list.add(new SkuSeed("SKU0006", "卡通马克杯（定制款）", "马克杯", "陶瓷 330ml", "个", true,
                15, "19.90", "955809565161", "2.60", "YW", 40, true, 0));
        return list;
    }

    @Override
    @Transactional
    public void resetDemoData() {
        // 1. 备份已有图片 AI 索引（按 image_path 匹配），重置后恢复，避免重复调用 AI
        Map<String, SkuImage> aiBackup = new HashMap<>();
        List<SkuImage> oldImages = skuImageMapper.selectList(null);
        for (SkuImage image : oldImages) {
            if (image.getEmbedding() != null && !image.getEmbedding().isBlank()) {
                aiBackup.put(image.getImagePath(), image);
            }
        }

        // 2. 清空业务表并重置自增
        for (String table : CLEAR_TABLES) {
            jdbcTemplate.execute("DELETE FROM " + table);
            jdbcTemplate.execute("ALTER TABLE " + table + " AUTO_INCREMENT = 1");
        }
        tokenStore.clear();

        // 3. 用户
        seedUser("boss", "老王（老板）", "BOSS");
        seedUser("purchaser", "采购员小李", "PURCHASER");
        seedUser("warehouse", "仓管小张", "WAREHOUSE");
        seedUser("finance", "财务小刘", "FINANCE");

        // 4. 两个国内仓
        Long ywId = seedWarehouse("国内仓-义乌仓", "YW", "浙江省义乌市物流园区 A 区");
        Long szId = seedWarehouse("国内仓-深圳仓", "SZ", "广东省深圳市宝安区物流中心 B 区");
        Map<String, Long> warehouseIds = new java.util.LinkedHashMap<>();
        warehouseIds.put("YW", ywId);
        warehouseIds.put("SZ", szId);

        // 5. SKU + 真实货源 + 图片 + 初始库存 + 断货
        LocalDateTime now = LocalDateTime.now();
        for (SkuSeed seed : skuSeeds()) {
            Offer1688 offer = offer1688Mapper.selectOne(new LambdaQueryWrapper<Offer1688>()
                    .eq(Offer1688::getOfferId, seed.offerId)
                    .last("LIMIT 1"));
            if (offer == null) {
                throw new BusinessException("缺少 1688 货源数据（offer_id=" + seed.offerId
                        + "），请先执行采集脚本并调用 /api/admin/import-1688 导入，再重置演示数据");
            }

            Sku sku = new Sku();
            sku.setSkuCode(seed.code);
            sku.setName(seed.name);
            sku.setCategory(seed.category);
            sku.setSpec(seed.spec);
            sku.setUnit(seed.unit);
            sku.setCustomFlag(seed.custom);
            sku.setSafetyStock(seed.safetyStock);
            sku.setReferencePrice(new BigDecimal(seed.referencePrice));
            sku.setSellable(seed.sellable);
            sku.setStatus("ACTIVE");
            sku.setCreatedAt(now);
            sku.setUpdatedAt(now);
            skuMapper.insert(sku);

            SkuSource source = new SkuSource();
            source.setSkuId(sku.getId());
            source.setOfferId(seed.offerId);
            source.setSupplierId(offer.getSupplierId());
            source.setPurchasePrice(new BigDecimal(seed.purchasePrice));
            source.setMoq(1);
            source.setIsDefault(true);
            source.setStatus("ACTIVE");
            source.setCreatedAt(now);
            skuSourceMapper.insert(source);

            String imagePath = "skus/" + seed.offerId + "_0.jpg";
            copyImageIfAbsent(seed.offerId);
            SkuImage image = new SkuImage();
            image.setSkuId(sku.getId());
            image.setImagePath(imagePath);
            image.setSource("OFFER");
            image.setIsPrimary(true);
            image.setCreatedAt(now);
            SkuImage backup = aiBackup.get(imagePath);
            if (backup != null) {
                image.setAiDescription(backup.getAiDescription());
                image.setAiKeywords(backup.getAiKeywords());
                image.setEmbedding(backup.getEmbedding());
            }
            skuImageMapper.insert(image);

            // 每个 SKU 在两个国内仓都建库存记录：初始库存落在指定仓，另一仓显示 0
            for (Map.Entry<String, Long> wh : warehouseIds.entrySet()) {
                boolean isSeedWarehouse = wh.getKey().equals(seed.warehouseCode);
                Stock stock = new Stock();
                stock.setSkuId(sku.getId());
                stock.setWarehouseId(wh.getValue());
                stock.setOnHand(isSeedWarehouse ? seed.stock : 0);
                stock.setAvailable(isSeedWarehouse ? seed.stock : 0);
                stock.setInTransit(0);
                stock.setUpdatedAt(now);
                stockMapper.insert(stock);
            }

            if (seed.shortageDays > 0) {
                ShortageTicket ticket = new ShortageTicket();
                ticket.setSkuId(sku.getId());
                ticket.setStartAt(now.minusDays(seed.shortageDays));
                ticket.setStatus("OPEN");
                ticket.setRemark("店铺断货待补");
                shortageTicketMapper.insert(ticket);
            }
        }
        log.info("演示数据已重置：4 个账号、2 个仓库、{} 个 SKU", skuSeeds().size());
    }

    private void seedUser(String username, String displayName, String role) {
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(PasswordUtil.hash(DEFAULT_PASSWORD));
        user.setDisplayName(displayName);
        user.setRole(role);
        user.setEnabled(true);
        user.setCreatedAt(LocalDateTime.now());
        sysUserMapper.insert(user);
    }

    private Long seedWarehouse(String name, String code, String address) {
        Warehouse warehouse = new Warehouse();
        warehouse.setName(name);
        warehouse.setCode(code);
        warehouse.setAddress(address);
        warehouse.setCreatedAt(LocalDateTime.now());
        warehouseMapper.insert(warehouse);
        return warehouse.getId();
    }

    private void copyImageIfAbsent(String offerId) {
        try {
            Path src = Paths.get(dataDir, "images", "offers", offerId + "_0.jpg");
            Path dst = Paths.get(dataDir, "images", "skus", offerId + "_0.jpg");
            if (Files.isRegularFile(src) && !Files.isRegularFile(dst)) {
                Files.createDirectories(dst.getParent());
                Files.copy(src, dst, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception e) {
            log.warn("复制商品图片失败 offerId={}: {}", offerId, e.getMessage());
        }
    }
}
