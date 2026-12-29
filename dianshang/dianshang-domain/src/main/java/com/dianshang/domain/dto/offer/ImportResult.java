package com.dianshang.domain.dto.offer;

/**
 * 1688 采集数据导入结果
 */
public class ImportResult {

    private int files;
    private int offersNew;
    private int offersUpdated;
    private int suppliersNew;

    public int getFiles() {
        return files;
    }

    public void setFiles(int files) {
        this.files = files;
    }

    public int getOffersNew() {
        return offersNew;
    }

    public void setOffersNew(int offersNew) {
        this.offersNew = offersNew;
    }

    public int getOffersUpdated() {
        return offersUpdated;
    }

    public void setOffersUpdated(int offersUpdated) {
        this.offersUpdated = offersUpdated;
    }

    public int getSuppliersNew() {
        return suppliersNew;
    }

    public void setSuppliersNew(int suppliersNew) {
        this.suppliersNew = suppliersNew;
    }
}
