package com.dianshang.service.platform;

import java.math.BigDecimal;

/**
 * 1688 平台客户端：下单、订单查询。
 * 当前为模拟实现，将来换成真实开放平台 API 时只需替换实现类。
 */
public interface Platform1688Client {

    /** 在 1688 下单，返回平台订单号 */
    String createOrder(String poNo, BigDecimal totalAmount);

    /** 拉取 1688 订单数据（订单状态、实付金额） */
    PlatformOrderInfo queryOrder(String platformOrderNo);

    /** 1688 订单信息 */
    class PlatformOrderInfo {
        private final String orderNo;
        private final String status;
        private final BigDecimal paidAmount;

        public PlatformOrderInfo(String orderNo, String status, BigDecimal paidAmount) {
            this.orderNo = orderNo;
            this.status = status;
            this.paidAmount = paidAmount;
        }

        public String getOrderNo() {
            return orderNo;
        }

        public String getStatus() {
            return status;
        }

        public BigDecimal getPaidAmount() {
            return paidAmount;
        }
    }
}
