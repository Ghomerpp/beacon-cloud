package com.dianshang.web.controller;

import com.dianshang.common.Result;
import com.dianshang.domain.dto.finance.GenerateReconciliationRequest;
import com.dianshang.domain.dto.finance.ReconciliationDetailView;
import com.dianshang.domain.dto.finance.UpdateHandleWayRequest;
import com.dianshang.domain.entity.Payment;
import com.dianshang.service.finance.FinanceService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/finance")
public class FinanceController {

    private final FinanceService financeService;

    public FinanceController(FinanceService financeService) {
        this.financeService = financeService;
    }

    @PostMapping("/reconciliations")
    public Result<ReconciliationDetailView> generate(@RequestBody GenerateReconciliationRequest request) {
        return Result.ok(financeService.generate(request.getPoId()));
    }

    @GetMapping("/reconciliations")
    public Result<List<ReconciliationDetailView>> list(@RequestParam(required = false) String status) {
        return Result.ok(financeService.list(status));
    }

    @GetMapping("/reconciliations/{id}")
    public Result<ReconciliationDetailView> get(@PathVariable Long id) {
        return Result.ok(financeService.get(id));
    }

    @PostMapping("/reconciliations/{id}/items/{itemId}/handle")
    public Result<ReconciliationDetailView> updateHandleWay(@PathVariable Long id,
                                                            @PathVariable Long itemId,
                                                            @RequestBody UpdateHandleWayRequest request) {
        return Result.ok(financeService.updateHandleWay(id, itemId, request.getHandleWay()));
    }

    @PostMapping("/reconciliations/{id}/confirm")
    public Result<ReconciliationDetailView> confirm(@PathVariable Long id) {
        return Result.ok(financeService.confirm(id));
    }

    @PostMapping("/reconciliations/{id}/pay")
    public Result<ReconciliationDetailView> pay(@PathVariable Long id) {
        return Result.ok(financeService.pay(id));
    }

    @GetMapping("/payments")
    public Result<List<Payment>> listPayments() {
        return Result.ok(financeService.listPayments());
    }
}
