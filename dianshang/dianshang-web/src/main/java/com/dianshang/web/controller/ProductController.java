package com.dianshang.web.controller;

import com.dianshang.common.Result;
import com.dianshang.domain.dto.product.SkuView;
import com.dianshang.service.product.ProductService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/product")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/skus")
    public Result<List<SkuView>> listSkus() {
        return Result.ok(productService.listSkus());
    }
}
