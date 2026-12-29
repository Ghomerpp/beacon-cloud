package com.dianshang.web.controller;

import com.dianshang.common.Result;
import com.dianshang.domain.dto.offer.ImportResult;
import com.dianshang.service.demo.DemoDataService;
import com.dianshang.service.offer.OfferImportService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class OfferAdminController {

    private final OfferImportService offerImportService;
    private final DemoDataService demoDataService;

    public OfferAdminController(OfferImportService offerImportService, DemoDataService demoDataService) {
        this.offerImportService = offerImportService;
        this.demoDataService = demoDataService;
    }

    /** 导入 data/json_1688 下采集到的 1688 商品数据 */
    @PostMapping("/import-1688")
    public Result<ImportResult> import1688() {
        return Result.ok(offerImportService.importAll());
    }

    /** 一键重置演示数据（清业务单据，回到初始场景；保留 1688 真实数据与 AI 索引） */
    @PostMapping("/reset-demo")
    public Result<Void> resetDemo() {
        demoDataService.resetDemoData();
        return Result.ok();
    }
}
