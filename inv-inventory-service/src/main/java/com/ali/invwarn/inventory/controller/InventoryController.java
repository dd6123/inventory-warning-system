package com.ali.invwarn.inventory.controller;

import com.ali.invwarn.common.api.ApiResponse;
import com.ali.invwarn.inventory.dto.AdjustStockReq;
import com.ali.invwarn.inventory.entity.Inventory;
import com.ali.invwarn.inventory.service.InventoryService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    @PostMapping("/consume")
    public ApiResponse<Inventory> consume(@Validated @RequestBody AdjustStockReq req) {
        return ApiResponse.ok(inventoryService.consume(req));
    }

    @PostMapping("/replenish")
    public ApiResponse<Inventory> replenish(@Validated @RequestBody AdjustStockReq req) {
        return ApiResponse.ok(inventoryService.replenish(req));
    }

    @GetMapping("/list")
    public ApiResponse<List<Inventory>> list(
            @RequestParam(required = false) String skuCode,
            @RequestParam(required = false) String nodeType,
            @RequestParam(required = false) String nodeId,
            @RequestParam(required = false) String warningStatus,
            @RequestParam(required = false) String alertStatus
    ) {
        String status = warningStatus != null ? warningStatus : alertStatus;
        return ApiResponse.ok(inventoryService.list(skuCode, nodeType, nodeId, status));
    }

    @GetMapping("/page")
    public ApiResponse<IPage<Inventory>> page(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String skuCode,
            @RequestParam(required = false) String nodeType,
            @RequestParam(required = false) String nodeId,
            @RequestParam(required = false) String warningStatus,
            @RequestParam(required = false) String alertStatus
    ) {
        String status = warningStatus != null ? warningStatus : alertStatus;
        return ApiResponse.ok(inventoryService.page(current, size, skuCode, nodeType, nodeId, status));
    }
}
