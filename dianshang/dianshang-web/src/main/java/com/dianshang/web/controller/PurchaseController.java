package com.dianshang.web.controller;

import com.dianshang.common.Result;
import com.dianshang.domain.dto.common.PageResult;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/purchase")
public class PurchaseController {

    private final PurchaseService purchaseService;

    public PurchaseController(PurchaseService purchaseService) {
        this.purchaseService = purchaseService;
    }

    @GetMapping("/needs")
    public Result<PageResult<PurchaseNeedView>> listNeeds(@RequestParam(required = false) String status,
                                                          @RequestParam(defaultValue = "1") int page,
                                                          @RequestParam(defaultValue = "10") int size) {
        return Result.ok(purchaseService.listNeeds(status, page, size));
    }

    @PostMapping("/needs/scan")
    public Result<Map<String, Integer>> scanNeeds() {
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
    public Result<PageResult<PurchaseOrderDetailView>> listOrders(@RequestParam(required = false) String status,
                                                                  @RequestParam(defaultValue = "1") int page,
                                                                  @RequestParam(defaultValue = "10") int size) {
        return Result.ok(purchaseService.listOrders(status, page, size));
    }

    @GetMapping("/orders/{id}")
    public Result<PurchaseOrderDetailView> getOrder(@PathVariable Long id) {
        return Result.ok(purchaseService.getOrderDetail(id));
    }

    /** 编辑采购单（仅待下单状态）：数量/单价/备注，金额自动重算 */
    @PutMapping("/orders/{id}")
    public Result<PurchaseOrderDetailView> updateOrder(@PathVariable Long id,
                                                       @RequestBody com.dianshang.domain.dto.purchase.UpdatePurchaseOrderRequest request) {
        return Result.ok(purchaseService.updateOrder(id, request));
    }

    @PostMapping("/orders/{id}/place")
    public Result<PurchaseOrderDetailView> placeOrder(@PathVariable Long id) {
        return Result.ok(purchaseService.placeOrder(id));
    }

    @PostMapping("/orders/{id}/cancel")
    public Result<PurchaseOrderDetailView> cancelOrder(@PathVariable Long id) {
        return Result.ok(purchaseService.cancelOrder(id));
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
