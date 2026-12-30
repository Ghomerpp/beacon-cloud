package com.dianshang.domain.dto.offer;

/**
 * 批量建档结果
 */
public class BatchCreateSkuResult {

    private int created;
    private int failed;

    public int getCreated() {
        return created;
    }

    public void setCreated(int created) {
        this.created = created;
    }

    public int getFailed() {
        return failed;
    }

    public void setFailed(int failed) {
        this.failed = failed;
    }
}
