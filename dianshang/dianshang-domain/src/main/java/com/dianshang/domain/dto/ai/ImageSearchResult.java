package com.dianshang.domain.dto.ai;

import java.util.List;

/**
 * 以图搜品结果
 */
public class ImageSearchResult {

    /** 视觉模型识别出的商品名 */
    private String recognizedName;
    /** 视觉模型生成的描述 */
    private String recognizedDescription;
    /** 视觉模型提取的关键词 */
    private List<String> keywords;
    /** 上传图片保存路径（相对 data/images） */
    private String uploadedImagePath;
    /** 命中候选（按相似度降序，最多5个） */
    private List<ImageMatchView> matches;

    public String getRecognizedName() {
        return recognizedName;
    }

    public void setRecognizedName(String recognizedName) {
        this.recognizedName = recognizedName;
    }

    public String getRecognizedDescription() {
        return recognizedDescription;
    }

    public void setRecognizedDescription(String recognizedDescription) {
        this.recognizedDescription = recognizedDescription;
    }

    public List<String> getKeywords() {
        return keywords;
    }

    public void setKeywords(List<String> keywords) {
        this.keywords = keywords;
    }

    public String getUploadedImagePath() {
        return uploadedImagePath;
    }

    public void setUploadedImagePath(String uploadedImagePath) {
        this.uploadedImagePath = uploadedImagePath;
    }

    public List<ImageMatchView> getMatches() {
        return matches;
    }

    public void setMatches(List<ImageMatchView> matches) {
        this.matches = matches;
    }
}
