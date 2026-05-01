package com.property.management.controller;

import com.property.management.common.Result;
import com.property.management.dto.*;
import com.property.management.entity.FeeType;
import com.property.management.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/payment")
public class PaymentController {

    @Autowired
    private PaymentService paymentService;

    @GetMapping("/my-bills")
    public Result<List<BillResponse>> getMyBills(
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            List<BillResponse> bills = paymentService.getMyBills(userDetails.getUsername());
            return Result.success(bills);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/my-pending-bills")
    public Result<List<BillResponse>> getMyPendingBills(
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            List<BillResponse> bills = paymentService.getMyPendingBills(userDetails.getUsername());
            return Result.success(bills);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/bill/{id}")
    public Result<BillResponse> getBillDetail(@PathVariable Long id) {
        try {
            BillResponse bill = paymentService.getBillDetail(id);
            return Result.success(bill);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/my-history")
    public Result<List<PaymentRecordResponse>> getMyPaymentHistory(
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            List<PaymentRecordResponse> history = paymentService.getMyPaymentHistory(userDetails.getUsername());
            return Result.success(history);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/pay")
    public Result<PaymentRecordResponse> payBill(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody PaymentRequest request) {
        try {
            PaymentRecordResponse response = paymentService.payBill(userDetails.getUsername(), request);
            return Result.success("支付成功", response);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/create-bill")
    public Result<BillResponse> createBill(
            @Valid @RequestBody CreateBillRequest request) {
        try {
            BillResponse response = paymentService.createBill(request);
            return Result.success("账单创建成功", response);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/all-bills")
    public Result<List<BillResponse>> getAllBills() {
        try {
            List<BillResponse> bills = paymentService.getAllBills();
            return Result.success(bills);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/fee-types")
    public Result<List<FeeType>> getAllFeeTypes() {
        try {
            List<FeeType> feeTypes = paymentService.getAllFeeTypes();
            return Result.success(feeTypes);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }
}
