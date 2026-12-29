package com.dianshang.service.ai;

import com.dianshang.domain.dto.ai.ImageSearchResult;
import com.dianshang.domain.dto.ai.IndexResult;

/**
 * 以图搜品：SKU 图片建索引（视觉描述 + 向量），上传图片检索相似 SKU 并找供应商
 */
public interface AiImageService {

    /** 为没有描述/向量的 SKU 图片批量建立索引 */
    IndexResult indexImages();

    /** 上传图片搜索相似 SKU（返回视觉识别结果 + Top5 候选 SKU 及默认货源） */
    ImageSearchResult searchByImage(byte[] imageBytes, String filename);
}
