package com.ali.invwarn.inventory.controller;

import com.ali.invwarn.common.api.ApiResponse;
import com.ali.invwarn.inventory.dto.AdjustStockReq;
import com.ali.invwarn.inventory.entity.Inventory;
import com.ali.invwarn.inventory.service.InventoryService;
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
            @RequestParam(required = false) String nodeId
    ) {
        return ApiResponse.ok(inventoryService.list(skuCode, nodeType, nodeId));
    }
}
