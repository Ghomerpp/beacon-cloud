package com.dianshang.service.ai.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dianshang.common.BusinessException;
import com.dianshang.domain.dto.ai.ImageMatchView;
import com.dianshang.domain.dto.ai.ImageSearchResult;
import com.dianshang.domain.dto.ai.IndexResult;
import com.dianshang.domain.dto.purchase.SkuSourceView;
import com.dianshang.domain.entity.Sku;
import com.dianshang.domain.entity.SkuImage;
import com.dianshang.domain.mapper.SkuImageMapper;
import com.dianshang.domain.mapper.SkuMapper;
import com.dianshang.domain.mapper.SkuSourceMapper;
import com.dianshang.domain.entity.SkuSource;
import com.dianshang.service.ai.AiImageService;
import com.dianshang.service.ai.ZhipuClient;
import com.dianshang.service.purchase.PurchaseService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class AiImageServiceImpl implements AiImageService {

    private static final Logger log = LoggerFactory.getLogger(AiImageServiceImpl.class);
    private static final DateTimeFormatter FILE_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private final SkuImageMapper skuImageMapper;
    private final SkuMapper skuMapper;
    private final SkuSourceMapper skuSourceMapper;
    private final PurchaseService purchaseService;
    private final ZhipuClient zhipuClient;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String dataDir;

    public AiImageServiceImpl(SkuImageMapper skuImageMapper,
                              SkuMapper skuMapper,
                              SkuSourceMapper skuSourceMapper,
                              PurchaseService purchaseService,
                              ZhipuClient zhipuClient,
                              @Value("${dianshang.data-dir:data}") String dataDir) {
        this.skuImageMapper = skuImageMapper;
        this.skuMapper = skuMapper;
        this.skuSourceMapper = skuSourceMapper;
        this.purchaseService = purchaseService;
        this.zhipuClient = zhipuClient;
        this.dataDir = dataDir;
    }

    @Override
    public IndexResult indexImages() {
        List<SkuImage> images = skuImageMapper.selectList(new LambdaQueryWrapper<SkuImage>()
                .orderByAsc(SkuImage::getId));
        IndexResult result = new IndexResult();
        result.setTotal(images.size());
        for (SkuImage image : images) {
            boolean needDesc = isBlank(image.getAiDescription());
            boolean needEmb = isBlank(image.getEmbedding());
            if (!needDesc && !needEmb) {
                result.setSkipped(result.getSkipped() + 1);
                continue;
            }
            File file = new File(dataDir + "/images/" + image.getImagePath());
            if (!file.isFile()) {
                log.warn("图片文件不存在，跳过: {}", file.getAbsolutePath());
                result.setFailed(result.getFailed() + 1);
                continue;
            }
            try {
                byte[] bytes = Files.readAllBytes(file.toPath());
                if (needDesc) {
                    ZhipuClient.ImageDesc desc = zhipuClient.describeImage(bytes, mimeOf(image.getImagePath()));
                    image.setAiDescription(desc.getDescription());
                    image.setAiKeywords(String.join(",", desc.getKeywords()));
                    String text = desc.getName() + " " + desc.getDescription() + " "
                            + String.join(",", desc.getAttributes()) + " " + String.join(",", desc.getKeywords());
                    image.setEmbedding(objectMapper.writeValueAsString(zhipuClient.embed(text)));
                } else {
                    String text = image.getAiDescription() + " " + (image.getAiKeywords() == null ? "" : image.getAiKeywords());
                    image.setEmbedding(objectMapper.writeValueAsString(zhipuClient.embed(text)));
                }
                skuImageMapper.updateById(image);
                result.setIndexed(result.getIndexed() + 1);
            } catch (BusinessException e) {
                // Key 失效/接口异常直接抛出，避免整批无效调用
                throw e;
            } catch (Exception e) {
                log.warn("图片索引失败 id={} path={}", image.getId(), image.getImagePath(), e);
                result.setFailed(result.getFailed() + 1);
            }
        }
        return result;
    }

    @Override
    public ImageSearchResult searchByImage(byte[] imageBytes, String filename) {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new BusinessException("上传的图片为空");
        }
        String ext = extOf(filename);
        String relativePath = "search/" + LocalDateTime.now().format(FILE_FMT) + ext;
        try {
            Path target = Paths.get(dataDir, "images", relativePath);
            Files.createDirectories(target.getParent());
            Files.write(target, imageBytes);
        } catch (Exception e) {
            throw new BusinessException("保存上传图片失败：" + e.getMessage());
        }

        ZhipuClient.ImageDesc desc = zhipuClient.describeImage(imageBytes, mimeOf(relativePath));
        String queryText = desc.getName() + " " + desc.getDescription() + " "
                + String.join(",", desc.getAttributes()) + " " + String.join(",", desc.getKeywords());
        float[] queryVec = zhipuClient.embed(queryText);

        List<SkuImage> indexed = skuImageMapper.selectList(new LambdaQueryWrapper<SkuImage>()
                .isNotNull(SkuImage::getEmbedding)
                .orderByAsc(SkuImage::getId));
        List<SkuImage> usable = new ArrayList<>();
        for (SkuImage image : indexed) {
            if (!isBlank(image.getEmbedding())) {
                usable.add(image);
            }
        }
        if (usable.isEmpty()) {
            throw new BusinessException("还没有任何已建索引的 SKU 图片，请先建索引");
        }

        // 按 SKU 聚合，取该 SKU 下相似度最高的一张图
        Map<Long, ImageMatchView> bestBySku = new LinkedHashMap<>();
        for (SkuImage image : usable) {
            try {
                float[] vec = objectMapper.readValue(image.getEmbedding(), float[].class);
                double score = cosine(queryVec, vec);
                ImageMatchView current = bestBySku.get(image.getSkuId());
                if (current == null || score > current.getScore()) {
                    ImageMatchView match = new ImageMatchView();
                    match.setSkuId(image.getSkuId());
                    match.setImagePath(image.getImagePath());
                    match.setImageDescription(image.getAiDescription());
                    match.setScore(round4(score));
                    bestBySku.put(image.getSkuId(), match);
                }
            } catch (Exception e) {
                log.warn("向量解析失败 imageId={}", image.getId());
            }
        }

        List<ImageMatchView> matches = new ArrayList<>(bestBySku.values());
        matches.sort(Comparator.comparingDouble(ImageMatchView::getScore).reversed());
        if (matches.size() > 5) {
            matches = new ArrayList<>(matches.subList(0, 5));
        }
        for (ImageMatchView match : matches) {
            Sku sku = skuMapper.selectById(match.getSkuId());
            if (sku != null) {
                match.setSkuCode(sku.getSkuCode());
                match.setSkuName(sku.getName());
                match.setSpec(sku.getSpec());
                match.setUnit(sku.getUnit());
            }
            List<SkuSourceView> sources = purchaseService.listSourcesBySku(match.getSkuId());
            if (!sources.isEmpty()) {
                match.setDefaultSource(sources.get(0));
            }
        }

        ImageSearchResult result = new ImageSearchResult();
        result.setRecognizedName(desc.getName());
        result.setRecognizedDescription(desc.getDescription());
        result.setKeywords(desc.getKeywords());
        result.setUploadedImagePath(relativePath);
        result.setMatches(matches);
        return result;
    }

    private double cosine(float[] a, float[] b) {
        if (a == null || b == null || a.length == 0 || a.length != b.length) {
            return 0;
        }
        double dot = 0, na = 0, nb = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            na += a[i] * a[i];
            nb += b[i] * b[i];
        }
        if (na == 0 || nb == 0) {
            return 0;
        }
        return dot / (Math.sqrt(na) * Math.sqrt(nb));
    }

    private double round4(double v) {
        return Math.round(v * 10000.0) / 10000.0;
    }

    private String mimeOf(String path) {
        String ext = extOf(path).toLowerCase(Locale.ROOT);
        switch (ext) {
            case ".png":
                return "image/png";
            case ".webp":
                return "image/webp";
            case ".gif":
                return "image/gif";
            default:
                return "image/jpeg";
        }
    }

    private String extOf(String filename) {
        if (filename == null) {
            return ".jpg";
        }
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) {
            return ".jpg";
        }
        String ext = filename.substring(idx).toLowerCase(Locale.ROOT);
        return ext.matches("\\.[a-z0-9]{1,5}") ? ext : ".jpg";
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
