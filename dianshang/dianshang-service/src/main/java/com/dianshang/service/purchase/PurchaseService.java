package com.dianshang.service.purchase;

import com.dianshang.domain.dto.common.PageResult;
import com.dianshang.domain.dto.purchase.CreatePurchaseOrderRequest;
import com.dianshang.domain.dto.purchase.PurchaseNeedView;
import com.dianshang.domain.dto.purchase.PurchaseOrderDetailView;
import com.dianshang.domain.dto.purchase.SkuSourceView;
import com.dianshang.domain.dto.purchase.UpdatePurchaseOrderRequest;
import com.dianshang.domain.entity.Supplier;

import java.util.List;
import java.util.Map;

/**
 * 采购链路：缺货/低库存 → 采购需求 → 采购单 → 1688 模拟下单 → 同步订单(视为已支付)
 */
public interface PurchaseService {

    /** 采购需求分页列表（可按状态过滤） */
    PageResult<PurchaseNeedView> listNeeds(String status, int page, int size);

    /** 扫描断货/低库存：新增/刷新/关闭采购需求（增减同步），返回 {created, closed} */
    Map<String, Integer> scanAndCreateNeeds();

    /** 某商品的货源列表 */
    List<SkuSourceView> listSourcesBySku(Long skuId);

    /** 供应商列表 */
    List<Supplier> listSuppliers();

    /** 创建采购单（草稿） */
    PurchaseOrderDetailView createOrder(CreatePurchaseOrderRequest request);

    /** 编辑采购单（仅待下单状态）：备注 + 各行数量/单价，行金额与总金额自动重算 */
    PurchaseOrderDetailView updateOrder(Long poId, UpdatePurchaseOrderRequest request);

    /** 采购单分页列表（可按状态过滤） */
    PageResult<PurchaseOrderDetailView> listOrders(String status, int page, int size);

    /** 待收货订单分页列表：已支付(PAID) + 部分到货(PARTIAL) 的采购单 */
    PageResult<PurchaseOrderDetailView> listPendingReceiptOrders(int page, int size);

    /** 采购单详情 */
    PurchaseOrderDetailView getOrderDetail(Long poId);

    /** 调 1688 模拟下单：DRAFT → ORDERED */
    PurchaseOrderDetailView placeOrder(Long poId);

    /** 取消采购单（仅待下单/已下单待支付）：置 CLOSED，已下单的退回在途量 */
    PurchaseOrderDetailView cancelOrder(Long poId);

    /** 拉取 1688 订单数据，已支付则：ORDERED → PAID */
    PurchaseOrderDetailView syncOrder(Long poId);

    /** 确认收货结束：全部收齐 → RECEIVED(已收齐)，有未发 → SHORT_CLOSED(短收结束)；记录供应商/采购申报已发数 */
    PurchaseOrderDetailView finishReceiving(Long poId, Integer supplierClaimedQty);
}
