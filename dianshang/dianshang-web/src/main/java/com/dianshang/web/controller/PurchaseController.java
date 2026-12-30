package com.dianshang.web.controller;

import com.dianshang.common.Result;
import com.dianshang.domain.dto.purchase.CreatePurchaseOrderRequest;
import com.dianshang.domain.dto.purchase.FinishReceivingRequest;
import com.dianshang.domain.dto.purchase.PurchaseNeedView;
import com.dianshang.domain.dto.purchase.PurchaseOrderDetailView;
import com.dianshang.domain.dto.purchase.SkuSourceView;
import com.dianshang.domain.entity.Supplier;
import com.dianshang.service.purchase.PurchaseService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/purchase")
public class PurchaseController {

    private final PurchaseService purchaseService;

    public PurchaseController(PurchaseService purchaseService) {
        this.purchaseService = purchaseService;
    }

    @GetMapping("/needs")
    public Result<List<PurchaseNeedView>> listNeeds(@RequestParam(required = false) String status) {
        return Result.ok(purchaseService.listNeeds(status));
    }

    @PostMapping("/needs/scan")
    public Result<Integer> scanNeeds() {
        return Result.ok(purchaseService.scanAndCreateNeeds());
    }

    @GetMapping("/sources")
    public Result<List<SkuSourceView>> listSources(@RequestParam Long skuId) {
        return Result.ok(purchaseService.listSourcesBySku(skuId));
    }

    @GetMapping("/suppliers")
    public Result<List<Supplier>> listSuppliers() {
        return Result.ok(purchaseService.listSuppliers());
    }

    @PostMapping("/orders")
    public Result<PurchaseOrderDetailView> createOrder(@RequestBody CreatePurchaseOrderRequest request) {
        return Result.ok(purchaseService.createOrder(request));
    }

    @GetMapping("/orders")
    public Result<List<PurchaseOrderDetailView>> listOrders(@RequestParam(required = false) String status) {
        return Result.ok(purchaseService.listOrders(status));
    }

    @GetMapping("/orders/{id}")
    public Result<PurchaseOrderDetailView> getOrder(@PathVariable Long id) {
        return Result.ok(purchaseService.getOrderDetail(id));
    }

    @PostMapping("/orders/{id}/place")
    public Result<PurchaseOrderDetailView> placeOrder(@PathVariable Long id) {
        return Result.ok(purchaseService.placeOrder(id));
    }

    @PostMapping("/orders/{id}/sync")
    public Result<PurchaseOrderDetailView> syncOrder(@PathVariable Long id) {
        return Result.ok(purchaseService.syncOrder(id));
    }

    @PostMapping("/orders/{id}/finish-receiving")
    public Result<PurchaseOrderDetailView> finishReceiving(@PathVariable Long id,
                                                           @RequestBody(required = false) FinishReceivingRequest request) {
        Integer claimed = request == null ? null : request.getSupplierClaimedQty();
        return Result.ok(purchaseService.finishReceiving(id, claimed));
    }
}
