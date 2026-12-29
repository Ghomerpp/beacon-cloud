package com.dianshang.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

/**
 * 采购需求(缺货/低库存触发)
 */
@TableName("purchase_need")
public class PurchaseNeed {

    /** 需求ID */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 需求单号 */
    private String needNo;

    /** 商品ID */
    private Long skuId;

    /** 触发时库存 */
    private Integer currentStock;

    /** 触发时安全库存 */
    private Integer safetyStock;

    /** 建议采购量 */
    private Integer suggestQty;

    /** 触发原因：SHORTAGE(断货)/LOW_STOCK(低库存) */
    private String reason;

    /** 状态：OPEN(待处理)/CONVERTED(已生成采购单)/CLOSED */
    private String status;

    /** 创建人 */
    private Long createdBy;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 关闭/处理时间 */
    private LocalDateTime closedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNeedNo() {
        return needNo;
    }

    public void setNeedNo(String needNo) {
        this.needNo = needNo;
    }

    public Long getSkuId() {
        return skuId;
    }

    public void setSkuId(Long skuId) {
        this.skuId = skuId;
    }

    public Integer getCurrentStock() {
        return currentStock;
    }

    public void setCurrentStock(Integer currentStock) {
        this.currentStock = currentStock;
    }

    public Integer getSafetyStock() {
        return safetyStock;
    }

    public void setSafetyStock(Integer safetyStock) {
        this.safetyStock = safetyStock;
    }

    public Integer getSuggestQty() {
        return suggestQty;
    }

    public void setSuggestQty(Integer suggestQty) {
        this.suggestQty = suggestQty;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(Long createdBy) {
        this.createdBy = createdBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getClosedAt() {
        return closedAt;
    }

    public void setClosedAt(LocalDateTime closedAt) {
        this.closedAt = closedAt;
    }

}
