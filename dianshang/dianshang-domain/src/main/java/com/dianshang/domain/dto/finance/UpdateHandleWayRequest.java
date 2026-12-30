package com.dianshang.domain.dto.finance;

/**
 * 修改差异处理方式请求
 */
public class UpdateHandleWayRequest {

    /** 处理方式：DEDUCT(扣减不付)/CLAIM(标记索赔，仅记录、不影响金额) */
    private String handleWay;

    public String getHandleWay() {
        return handleWay;
    }

    public void setHandleWay(String handleWay) {
        this.handleWay = handleWay;
    }
}
