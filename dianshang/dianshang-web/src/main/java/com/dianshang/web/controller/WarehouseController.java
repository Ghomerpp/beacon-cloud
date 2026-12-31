package com.dianshang.web.controller;

import com.dianshang.common.Result;
import com.dianshang.domain.dto.common.PageResult;
import com.dianshang.domain.dto.warehouse.ArrivalBatchDetailView;
import com.dianshang.domain.dto.warehouse.CheckBatchRequest;
import com.dianshang.domain.dto.warehouse.CreateArrivalBatchRequest;
import com.dianshang.domain.dto.warehouse.SalesOutRequest;
import com.dianshang.domain.dto.warehouse.StockView;
import com.dianshang.domain.dto.warehouse.UpdateArrivalBatchRequest;
import com.dianshang.domain.dto.purchase.PurchaseOrderDetailView;
import com.dianshang.domain.entity.StockMovement;
import com.dianshang.domain.entity.Warehouse;
import com.dianshang.service.purchase.PurchaseService;
import com.dianshang.service.warehouse.WarehouseService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/warehouse")
public class WarehouseController {

    private final WarehouseService warehouseService;
    private final PurchaseService purchaseService;

    public WarehouseController(WarehouseService warehouseService, PurchaseService purchaseService) {
        this.warehouseService = warehouseService;
        this.purchaseService = purchaseService;
    }

    /** 待收货订单分页列表：已支付/部分到货的采购单（支付后自动出现） */
    @GetMapping("/pending-orders")
    public Result<PageResult<PurchaseOrderDetailView>> pendingOrders(@RequestParam(defaultValue = "1") int page,
                                                                      @RequestParam(defaultValue = "10") int size) {
        return Result.ok(purchaseService.listPendingReceiptOrders(page, size));
    }

    /** 待入库批次：已登记到货但还没确认入库的批次 */
    @GetMapping("/pending-inbound-batches")
    public Result<List<ArrivalBatchDetailView>> pendingInboundBatches() {
        return Result.ok(warehouseService.listPendingInboundBatches());
    }

    @GetMapping("/warehouses")
    public Result<List<Warehouse>> listWarehouses() {
        return Result.ok(warehouseService.listWarehouses());
    }

    @PostMapping("/batches")
    public Result<ArrivalBatchDetailView> createBatch(@RequestBody CreateArrivalBatchRequest request) {
        return Result.ok(warehouseService.createBatch(request));
    }

    @GetMapping("/batches")
    public Result<PageResult<ArrivalBatchDetailView>> listBatches(@RequestParam(required = false) Long poId,
                                                                  @RequestParam(defaultValue = "1") int page,
                                                                  @RequestParam(defaultValue = "10") int size) {
        return Result.ok(warehouseService.listBatches(poId, page, size));
    }

    @GetMapping("/batches/{id}")
    public Result<ArrivalBatchDetailView> getBatch(@PathVariable Long id) {
        return Result.ok(warehouseService.getBatch(id));
    }

    /** 修改未入库批次（仅已质检未入库）：仓库/快递单号/到货数量/损耗数量 */
    @PutMapping("/batches/{id}")
    public Result<ArrivalBatchDetailView> updateBatch(@PathVariable Long id,
                                                      @RequestBody UpdateArrivalBatchRequest request) {
        return Result.ok(warehouseService.updateBatch(id, request));
    }

    @PostMapping("/batches/{id}/check")
    public Result<ArrivalBatchDetailView> checkBatch(@PathVariable Long id, @RequestBody CheckBatchRequest request) {
        return Result.ok(warehouseService.checkBatch(id, request));
    }

    @PostMapping("/batches/{id}/inbound")
    public Result<ArrivalBatchDetailView> inbound(@PathVariable Long id) {
        return Result.ok(warehouseService.inbound(id));
    }

    @GetMapping("/stock")
    public Result<PageResult<StockView>> listStock(@RequestParam(defaultValue = "1") int page,
                                                   @RequestParam(defaultValue = "10") int size) {
        return Result.ok(warehouseService.listStock(page, size));
    }

    @GetMapping("/movements")
    public Result<PageResult<StockMovement>> listMovements(@RequestParam(required = false) Long skuId,
                                                           @RequestParam(defaultValue = "1") int page,
                                                           @RequestParam(defaultValue = "10") int size) {
        return Result.ok(warehouseService.listMovements(skuId, page, size));
    }

    /** 模拟店铺销售出库（扣库存、可卖/断货联动） */
    @PostMapping("/sales-out")
    public Result<Void> salesOut(@RequestBody SalesOutRequest request) {
        warehouseService.salesOut(request);
        return Result.ok();
    }
}
