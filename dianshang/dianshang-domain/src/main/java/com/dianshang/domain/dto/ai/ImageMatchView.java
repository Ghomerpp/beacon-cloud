package com.dianshang.domain.dto.ai;

import com.dianshang.domain.dto.purchase.SkuSourceView;

/**
 * 以图搜品命中的 SKU 候选
 */
public class ImageMatchView {

    private Long skuId;
    private String skuCode;
    private String skuName;
    private String spec;
    private String unit;
    /** 命中的商品图片路径（相对 data/images） */
    private String imagePath;
    /** 该图由视觉模型生成的描述 */
    private String imageDescription;
    /** 余弦相似度（0~1） */
    private double score;
    /** 默认采购货源（含供应商/1688 offer） */
    private SkuSourceView defaultSource;

    public Long getSkuId() {
        return skuId;
    }

    public void setSkuId(Long skuId) {
        this.skuId = skuId;
    }

    public String getSkuCode() {
        return skuCode;
    }

    public void setSkuCode(String skuCode) {
        this.skuCode = skuCode;
    }

    public String getSkuName() {
        return skuName;
    }

    public void setSkuName(String skuName) {
        this.skuName = skuName;
    }

    public String getSpec() {
        return spec;
    }

    public void setSpec(String spec) {
        this.spec = spec;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public String getImageDescription() {
        return imageDescription;
    }

    public void setImageDescription(String imageDescription) {
        this.imageDescription = imageDescription;
    }

    public double getScore() {
        return score;
    }

    public void setScore(double score) {
        this.score = score;
    }

    public SkuSourceView getDefaultSource() {
        return defaultSource;
    }

    public void setDefaultSource(SkuSourceView defaultSource) {
        this.defaultSource = defaultSource;
    }
}
