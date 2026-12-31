package com.dianshang.web.controller;

import com.dianshang.common.Result;
import com.dianshang.domain.dto.offer.BatchCreateSkuRequest;
import com.dianshang.domain.dto.offer.BatchCreateSkuResult;
import com.dianshang.domain.dto.offer.CreateSkuFromOfferRequest;
import com.dianshang.domain.dto.offer.OfferPoolPage;
import com.dianshang.domain.dto.product.SkuView;
import com.dianshang.service.offer.OfferPoolService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/offer")
public class OfferPoolController {

    private final OfferPoolService offerPoolService;

    public OfferPoolController(OfferPoolService offerPoolService) {
        this.offerPoolService = offerPoolService;
    }

    @GetMapping("/pool")
    public Result<OfferPoolPage> list(@RequestParam(required = false) String keyword,
                                      @RequestParam(required = false) String offerId,
                                      @RequestParam(defaultValue = "false") boolean onlyUnbound,
                                      @RequestParam(defaultValue = "1") int page,
                                      @RequestParam(defaultValue = "20") int size) {
        return Result.ok(offerPoolService.list(keyword, offerId, onlyUnbound, page, size));
    }

    @PostMapping("/pool/create-sku")
    public Result<SkuView> createSku(@RequestBody CreateSkuFromOfferRequest request) {
        return Result.ok(offerPoolService.createSku(request.getOfferId(), request.getName(), request.getSafetyStock(),
                Boolean.TRUE.equals(request.getForce())));
    }

    @PostMapping("/pool/batch-create")
    public Result<BatchCreateSkuResult> batchCreate(@RequestBody BatchCreateSkuRequest request) {
        return Result.ok(offerPoolService.batchCreate(request.getCount() == null ? 10 : request.getCount()));
    }
}
