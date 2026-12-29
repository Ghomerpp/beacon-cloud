package com.dianshang.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

/**
 * 商品图片(AI以图搜品用)
 */
@TableName("sku_image")
public class SkuImage {

    /** 图片ID */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 商品ID */
    private Long skuId;

    /** 图片路径(相对本机data/images) */
    private String imagePath;

    /** 来源：OFFER(1688商品图)/STAFF_PHOTO(员工拍照)/OTHER */
    private String source;

    /** 是否主图 */
    private Boolean isPrimary;

    /** 视觉模型生成的图片描述 */
    private String aiDescription;

    /** 视觉模型提取的关键词(逗号分隔) */
    private String aiKeywords;

    /** 向量(JSON数组) */
    private String embedding;

    /** 创建时间 */
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getSkuId() {
        return skuId;
    }

    public void setSkuId(Long skuId) {
        this.skuId = skuId;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public Boolean getIsPrimary() {
        return isPrimary;
    }

    public void setIsPrimary(Boolean isPrimary) {
        this.isPrimary = isPrimary;
    }

    public String getAiDescription() {
        return aiDescription;
    }

    public void setAiDescription(String aiDescription) {
        this.aiDescription = aiDescription;
    }

    public String getAiKeywords() {
        return aiKeywords;
    }

    public void setAiKeywords(String aiKeywords) {
        this.aiKeywords = aiKeywords;
    }

    public String getEmbedding() {
        return embedding;
    }

    public void setEmbedding(String embedding) {
        this.embedding = embedding;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

}
