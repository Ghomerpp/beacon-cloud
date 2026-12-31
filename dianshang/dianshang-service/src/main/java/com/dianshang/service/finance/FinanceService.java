package com.dianshang.service.finance;

import com.dianshang.domain.dto.common.PageResult;
import com.dianshang.domain.dto.finance.ReconciliationDetailView;
import com.dianshang.domain.entity.Payment;

/**
 * 财务对账：生成对账单(PENDING) → 老板确认(CONFIRMED) → 财务付款(PAID)
 */
public interface FinanceService {

    /** 按采购单生成对账单（仅收货结束的采购单，一单一账单） */
    ReconciliationDetailView generate(Long poId);

    /** 对账单分页列表（可按状态过滤） */
    PageResult<ReconciliationDetailView> list(String status, int page, int size);

    /** 对账单详情 */
    ReconciliationDetailView get(Long reconId);

    /** 修改某行差异处理方式（仅待老板确认状态）：DEDUCT/CLAIM */
    ReconciliationDetailView updateHandleWay(Long reconId, Long itemId, String handleWay);

    /** 老板确认对账单：PENDING → CONFIRMED */
    ReconciliationDetailView confirm(Long reconId);

    /** 财务付款：CONFIRMED → PAID，生成付款记录，采购单置 SETTLED */
    ReconciliationDetailView pay(Long reconId);

    /** 付款记录分页列表 */
    PageResult<Payment> listPayments(int page, int size);
}
