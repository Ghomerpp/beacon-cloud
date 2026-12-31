package com.dianshang.web.controller;

import com.dianshang.common.Result;
import com.dianshang.domain.dto.product.SkuPage;
import com.dianshang.domain.dto.product.SkuView;
import com.dianshang.domain.dto.product.UpdateSkuRequest;
import com.dianshang.service.product.ProductService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/product")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/skus")
    public Result<SkuPage> listSkus(@RequestParam(required = false) String keyword,
                                    @RequestParam(defaultValue = "1") int page,
                                    @RequestParam(defaultValue = "20") int size) {
        return Result.ok(productService.listSkus(keyword, page, size));
    }

    /** 编辑 SKU：名称/类目/规格/安全库存/参考售价/启停用 */
    @PutMapping("/skus/{id}")
    public Result<SkuView> updateSku(@PathVariable Long id, @RequestBody UpdateSkuRequest request) {
        return Result.ok(productService.updateSku(id, request));
    }
}
