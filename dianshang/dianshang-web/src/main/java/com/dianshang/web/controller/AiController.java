package com.dianshang.web.controller;

import com.dianshang.common.BusinessException;
import com.dianshang.common.Result;
import com.dianshang.domain.dto.ai.ImageSearchResult;
import com.dianshang.domain.dto.ai.IndexResult;
import com.dianshang.service.ai.AiImageService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiImageService aiImageService;

    public AiController(AiImageService aiImageService) {
        this.aiImageService = aiImageService;
    }

    /** 为 SKU 图片批量建索引（视觉描述 + 向量） */
    @PostMapping("/index-images")
    public Result<IndexResult> indexImages() {
        return Result.ok(aiImageService.indexImages());
    }

    /** 以图搜品：上传图片找 SKU 与供应商 */
    @PostMapping("/search-image")
    public Result<ImageSearchResult> searchImage(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要搜索的图片");
        }
        try {
            return Result.ok(aiImageService.searchByImage(file.getBytes(), file.getOriginalFilename()));
        } catch (IOException e) {
            throw new BusinessException("读取上传图片失败：" + e.getMessage());
        }
    }
}
