package com.dianshang.service.platform;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 模拟 1688 下单/查单：下单即生成已支付订单，拉取订单数据时返回 PAID
 */
@Component
public class MockPlatform1688Client implements Platform1688Client {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final Map<String, PlatformOrderInfo> orders = new ConcurrentHashMap<>();

    @Override
    public String createOrder(String poNo, BigDecimal totalAmount) {
        String orderNo = "1688" + LocalDateTime.now().format(FMT) + ThreadLocalRandom.current().nextInt(1000, 10000);
        orders.put(orderNo, new PlatformOrderInfo(orderNo, "PAID", totalAmount));
        return orderNo;
    }

    @Override
    public PlatformOrderInfo queryOrder(String platformOrderNo) {
        PlatformOrderInfo info = orders.get(platformOrderNo);
        if (info != null) {
            return info;
        }
        // 服务重启后内存记录丢失，模拟平台仍返回已支付
        return new PlatformOrderInfo(platformOrderNo, "PAID", null);
    }
}
