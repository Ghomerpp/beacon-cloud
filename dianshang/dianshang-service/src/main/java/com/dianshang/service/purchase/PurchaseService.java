package com.dianshang.service.purchase;

import com.dianshang.domain.dto.purchase.CreatePurchaseOrderRequest;
import com.dianshang.domain.dto.purchase.PurchaseNeedView;
import com.dianshang.domain.dto.purchase.PurchaseOrderDetailView;
import com.dianshang.domain.dto.purchase.SkuSourceView;
import com.dianshang.domain.entity.Supplier;

import java.util.List;

/**
 * 采购链路：缺货/低库存 → 采购需求 → 采购单 → 1688 模拟下单 → 同步订单(视为已支付)
 */
public interface PurchaseService {

    /** 采购需求列表（可按状态过滤） */
    List<PurchaseNeedView> listNeeds(String status);

    /** 扫描断货/低库存商品并生成采购需求，返回新生成数量 */
    int scanAndCreateNeeds();

    /** 某商品的货源列表 */
    List<SkuSourceView> listSourcesBySku(Long skuId);

    /** 供应商列表 */
    List<Supplier> listSuppliers();

    /** 创建采购单（草稿） */
    PurchaseOrderDetailView createOrder(CreatePurchaseOrderRequest request);

    /** 采购单列表（可按状态过滤） */
    List<PurchaseOrderDetailView> listOrders(String status);

    /** 采购单详情 */
    PurchaseOrderDetailView getOrderDetail(Long poId);

    /** 调 1688 模拟下单：DRAFT → ORDERED */
    PurchaseOrderDetailView placeOrder(Long poId);

    /** 拉取 1688 订单数据，已支付则：ORDERED → PAID */
    PurchaseOrderDetailView syncOrder(Long poId);

    /** 确认收货结束：全部收齐 → RECEIVED(已收齐)，有未发 → SHORT_CLOSED(短收结束)；记录供应商/采购申报已发数 */
    PurchaseOrderDetailView finishReceiving(Long poId, Integer supplierClaimedQty);
}
