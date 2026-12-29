package com.dianshang.domain.dto.finance;

/**
 * 生成对账单请求
 */
public class GenerateReconciliationRequest {

    /** 采购单ID */
    private Long poId;

    public Long getPoId() {
        return poId;
    }

    public void setPoId(Long poId) {
        this.poId = poId;
    }
}
