package com.property.management.controller;

import com.property.management.common.Result;
import com.property.management.dto.*;
import com.property.management.entity.Staff;
import com.property.management.service.FileService;
import com.property.management.service.RepairService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/repair")
public class RepairController {

    @Autowired
    private RepairService repairService;

    @Autowired
    private FileService fileService;

    @PostMapping("/upload-image")
    public Result<String> uploadImage(@RequestParam("file") MultipartFile file) {
        try {
            String url = fileService.uploadFile(file);
            return Result.success("上传成功", url);
        } catch (IOException e) {
            return Result.error("上传失败：" + e.getMessage());
        }
    }

    @PostMapping("/upload-images")
    public Result<List<String>> uploadImages(@RequestParam("files") List<MultipartFile> files) {
        try {
            List<String> urls = fileService.uploadFiles(files);
            return Result.success("上传成功", urls);
        } catch (IOException e) {
            return Result.error("上传失败：" + e.getMessage());
        }
    }

    @PostMapping("/create")
    public Result<RepairOrderResponse> createRepairOrder(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody RepairOrderRequest request) {
        try {
            RepairOrderResponse response = repairService.createRepairOrder(userDetails.getUsername(), request);
            return Result.success("报修单创建成功", response);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/my-orders")
    public Result<List<RepairOrderResponse>> getMyRepairOrders(
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            List<RepairOrderResponse> orders = repairService.getOwnerRepairOrders(userDetails.getUsername());
            return Result.success(orders);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/my-work-orders")
    public Result<List<RepairOrderResponse>> getMyWorkOrders(
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            List<RepairOrderResponse> orders = repairService.getMyWorkOrders(userDetails.getUsername());
            return Result.success(orders);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/all")
    public Result<List<RepairOrderResponse>> getAllRepairOrders() {
        try {
            List<RepairOrderResponse> orders = repairService.getAllRepairOrders();
            return Result.success(orders);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/pending")
    public Result<List<RepairOrderResponse>> getPendingRepairOrders() {
        try {
            List<RepairOrderResponse> orders = repairService.getPendingRepairOrders();
            return Result.success(orders);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public Result<RepairOrderResponse> getRepairOrderDetail(@PathVariable Long id) {
        try {
            RepairOrderResponse order = repairService.getRepairOrderDetail(id);
            return Result.success(order);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/assign")
    public Result<RepairOrderResponse> assignWorkOrder(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody AssignWorkOrderRequest request) {
        try {
            RepairOrderResponse response = repairService.assignWorkOrder(userDetails.getUsername(), request);
            return Result.success("工单分配成功", response);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/update-progress")
    public Result<RepairOrderResponse> updateProgress(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody UpdateProgressRequest request) {
        try {
            RepairOrderResponse response = repairService.updateWorkOrderProgress(userDetails.getUsername(), request);
            return Result.success("进度更新成功", response);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/staff/list")
    public Result<List<Staff>> getAllStaff() {
        try {
            List<Staff> staffList = repairService.getAllStaff();
            return Result.success(staffList);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }
}
