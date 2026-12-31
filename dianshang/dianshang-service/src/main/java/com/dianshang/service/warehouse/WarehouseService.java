package com.dianshang.service.warehouse;

import com.dianshang.domain.dto.common.PageResult;
import com.dianshang.domain.dto.warehouse.ArrivalBatchDetailView;
import com.dianshang.domain.dto.warehouse.CheckBatchRequest;
import com.dianshang.domain.dto.warehouse.CreateArrivalBatchRequest;
import com.dianshang.domain.dto.warehouse.SalesOutRequest;
import com.dianshang.domain.dto.warehouse.StockView;
import com.dianshang.domain.dto.warehouse.UpdateArrivalBatchRequest;
import com.dianshang.domain.entity.StockMovement;
import com.dianshang.domain.entity.Warehouse;

import java.util.List;

/**
 * 仓储链路：登记到货批次 → 质检 → 入库（入库即可卖、关闭断货）
 */
public interface WarehouseService {

    /** 仓库列表 */
    List<Warehouse> listWarehouses();

    /** 登记到货批次（可多次，支持分批到货） */
    ArrivalBatchDetailView createBatch(CreateArrivalBatchRequest request);

    /** 到货批次分页列表（可按采购单过滤） */
    PageResult<ArrivalBatchDetailView> listBatches(Long poId, int page, int size);

    /** 待入库批次列表：已登记到货但还没确认入库的批次（ARRIVED/CHECKED） */
    List<ArrivalBatchDetailView> listPendingInboundBatches();

    /** 到货批次详情 */
    ArrivalBatchDetailView getBatch(Long batchId);

    /** 批次质检：合格+破损=到货数 */
    ArrivalBatchDetailView checkBatch(Long batchId, CheckBatchRequest request);

    /** 批次入库：合格数入库、写库存流水、回写采购单行（复用登记时预生成的待入库单） */
    ArrivalBatchDetailView inbound(Long batchId);

    /** 修改未入库批次（仅 CHECKED 已质检未入库）：仓库、本批快递单号、各行到货/损耗数量 */
    ArrivalBatchDetailView updateBatch(Long batchId, UpdateArrivalBatchRequest request);

    /** 库存分页列表 */
    PageResult<StockView> listStock(int page, int size);

    /** 库存流水分页列表（可按商品过滤） */
    PageResult<StockMovement> listMovements(Long skuId, int page, int size);

    /** 模拟店铺销售出库：扣库存、写 SALES_OUT 流水；总可用归零时 SKU 置为不可卖并新建断货记录 */
    void salesOut(SalesOutRequest request);
}
