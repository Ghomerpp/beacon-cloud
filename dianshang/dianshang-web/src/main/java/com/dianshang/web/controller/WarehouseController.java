package com.dianshang.web.controller;

import com.dianshang.common.Result;
import com.dianshang.domain.dto.warehouse.ArrivalBatchDetailView;
import com.dianshang.domain.dto.warehouse.CheckBatchRequest;
import com.dianshang.domain.dto.warehouse.CreateArrivalBatchRequest;
import com.dianshang.domain.dto.warehouse.SalesOutRequest;
import com.dianshang.domain.dto.warehouse.StockView;
import com.dianshang.domain.entity.StockMovement;
import com.dianshang.domain.entity.Warehouse;
import com.dianshang.service.warehouse.WarehouseService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/warehouse")
public class WarehouseController {

    private final WarehouseService warehouseService;

    public WarehouseController(WarehouseService warehouseService) {
        this.warehouseService = warehouseService;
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
    public Result<List<ArrivalBatchDetailView>> listBatches(@RequestParam(required = false) Long poId) {
        return Result.ok(warehouseService.listBatches(poId));
    }

    @GetMapping("/batches/{id}")
    public Result<ArrivalBatchDetailView> getBatch(@PathVariable Long id) {
        return Result.ok(warehouseService.getBatch(id));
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
    public Result<List<StockView>> listStock() {
        return Result.ok(warehouseService.listStock());
    }

    @GetMapping("/movements")
    public Result<List<StockMovement>> listMovements(@RequestParam(required = false) Long skuId) {
        return Result.ok(warehouseService.listMovements(skuId));
    }

    /** 模拟店铺销售出库（扣库存、可卖/断货联动） */
    @PostMapping("/sales-out")
    public Result<Void> salesOut(@RequestBody SalesOutRequest request) {
        warehouseService.salesOut(request);
        return Result.ok();
    }
}
