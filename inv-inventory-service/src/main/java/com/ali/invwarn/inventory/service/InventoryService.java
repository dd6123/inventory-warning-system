package com.ali.invwarn.inventory.service;

import com.ali.invwarn.inventory.dto.AdjustStockReq;
import com.ali.invwarn.inventory.entity.Inventory;
import com.baomidou.mybatisplus.core.metadata.IPage;

import java.util.List;

public interface InventoryService {
    Inventory consume(AdjustStockReq req);
    Inventory replenish(AdjustStockReq req);
    List<Inventory> list(String skuCode, String nodeType, String nodeId, String warningStatus);
    IPage<Inventory> page(long current, long size, String skuCode, String nodeType, String nodeId, String warningStatus);
}
