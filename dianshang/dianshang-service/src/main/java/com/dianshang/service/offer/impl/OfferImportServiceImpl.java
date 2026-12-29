package com.dianshang.service.offer.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dianshang.common.BusinessException;
import com.dianshang.domain.dto.offer.ImportResult;
import com.dianshang.domain.entity.Offer1688;
import com.dianshang.domain.entity.Supplier;
import com.dianshang.domain.mapper.Offer1688Mapper;
import com.dianshang.domain.mapper.SupplierMapper;
import com.dianshang.service.offer.OfferImportService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

@Service
public class OfferImportServiceImpl implements OfferImportService {

    private static final DateTimeFormatter COLLECT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SupplierMapper supplierMapper;
    private final Offer1688Mapper offer1688Mapper;
    private final ObjectMapper objectMapper;
    private final String dataDir;

    public OfferImportServiceImpl(SupplierMapper supplierMapper,
                                  Offer1688Mapper offer1688Mapper,
                                  ObjectMapper objectMapper,
                                  @Value("${dianshang.data-dir:data}") String dataDir) {
        this.supplierMapper = supplierMapper;
        this.offer1688Mapper = offer1688Mapper;
        this.objectMapper = objectMapper;
        this.dataDir = dataDir;
    }

    @Override
    @Transactional
    public ImportResult importAll() {
        File dir = new File(dataDir, "json_1688");
        if (!dir.isDirectory()) {
            throw new BusinessException("未找到采集数据目录：" + dir.getAbsolutePath());
        }
        File[] files = dir.listFiles((d, name) -> name.endsWith(".json"));
        if (files == null || files.length == 0) {
            throw new BusinessException("采集数据目录为空：" + dir.getAbsolutePath());
        }
        Arrays.sort(files, Comparator.comparing(File::getName));

        ImportResult result = new ImportResult();
        for (File file : files) {
            try {
                JsonNode root = objectMapper.readTree(file);
                String keyword = root.path("keyword").asText("");
                LocalDateTime collectedAt = parseTime(root.path("collectedAt").asText(""));
                for (JsonNode item : root.path("items")) {
                    importItem(keyword, item, collectedAt, result);
                }
                result.setFiles(result.getFiles() + 1);
            } catch (BusinessException e) {
                throw e;
            } catch (Exception e) {
                throw new BusinessException("导入文件失败：" + file.getName() + "，" + e.getMessage());
            }
        }
        return result;
    }

    private void importItem(String keyword, JsonNode item, LocalDateTime collectedAt, ImportResult result) {
        String offerId = item.path("offerId").asText("");
        String title = item.path("title").asText("");
        if (offerId.isBlank() || title.isBlank()) {
            return;
        }

        Long supplierId = resolveSupplier(item, keyword, result);

        Offer1688 existing = offer1688Mapper.selectOne(new LambdaQueryWrapper<Offer1688>()
                .eq(Offer1688::getOfferId, offerId));
        Offer1688 offer = existing == null ? new Offer1688() : existing;
        offer.setOfferId(offerId);
        offer.setTitle(title);
        offer.setPriceMin(parseDecimal(item.path("priceMin").asText("")));
        offer.setPriceMax(parseDecimal(item.path("priceMax").asText("")));
        JsonNode moqNode = item.path("moq");
        offer.setMoq(moqNode.isNumber() ? moqNode.asInt() : null);
        offer.setUnit(item.path("unit").asText(""));
        offer.setMainImageUrl(item.path("mainImageUrl").asText(""));
        offer.setImageUrls(item.path("imageUrls").toString());
        offer.setSupplierId(supplierId);
        offer.setSourceUrl(item.path("sourceUrl").asText(""));
        offer.setCategory(keyword);
        offer.setSalesInfo(item.path("salesInfo").asText(""));
        offer.setRawJson(item.toString());
        offer.setCollectedAt(collectedAt);

        if (existing == null) {
            offer1688Mapper.insert(offer);
            result.setOffersNew(result.getOffersNew() + 1);
        } else {
            offer1688Mapper.updateById(offer);
            result.setOffersUpdated(result.getOffersUpdated() + 1);
        }
    }

    private Long resolveSupplier(JsonNode item, String keyword, ImportResult result) {
        String companyName = item.path("companyName").asText("");
        String loginId = item.path("supplierLoginId").asText("");
        String shopName = companyName.isBlank() ? loginId : companyName;
        if (shopName.isBlank()) {
            return null;
        }
        Supplier existing = supplierMapper.selectOne(new LambdaQueryWrapper<Supplier>()
                .eq(Supplier::getShopName, shopName)
                .last("LIMIT 1"));
        if (existing != null) {
            return existing.getId();
        }
        Supplier supplier = new Supplier();
        supplier.setShopName(shopName);
        supplier.setLoginId(loginId);
        supplier.setCompanyName(companyName);
        supplier.setLocation(item.path("location").asText(""));
        supplier.setMainBusiness(keyword);
        supplier.setSourceUrl(item.path("shopLinkUrl").asText(""));
        supplier.setCooperationStatus("ACTIVE");
        supplier.setCreatedAt(LocalDateTime.now());
        supplierMapper.insert(supplier);
        result.setSuppliersNew(result.getSuppliersNew() + 1);
        return supplier.getId();
    }

    private BigDecimal parseDecimal(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private LocalDateTime parseTime(String s) {
        if (s == null || s.isBlank()) {
            return LocalDateTime.now();
        }
        try {
            return LocalDateTime.parse(s.trim(), COLLECT_FMT);
        } catch (Exception e) {
            return LocalDateTime.now();
        }
    }
}
