package com.meganar.hrms.controller;

import com.meganar.hrms.dto.PayrollSalaryResponse;
import com.meganar.hrms.service.PayrollService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payroll")
public class PayrollController {

    private final PayrollService payrollService;

    public PayrollController(PayrollService payrollService) {
        this.payrollService = payrollService;
    }

    /** Salary rows for a period ('YYYY-MM'); defaults to the current month. */
    @GetMapping("/salaries")
    public ResponseEntity<List<PayrollSalaryResponse>> getSalaries(
            @RequestParam(required = false) String period) {
        return ResponseEntity.ok(payrollService.getSalaries(period));
    }

    /** Writes a payroll row per active employee for the period. */
    @PostMapping("/generate")
    public ResponseEntity<List<PayrollSalaryResponse>> generate(
            @RequestParam(required = false) String period) {
        return ResponseEntity.ok(payrollService.generate(period));
    }
}
