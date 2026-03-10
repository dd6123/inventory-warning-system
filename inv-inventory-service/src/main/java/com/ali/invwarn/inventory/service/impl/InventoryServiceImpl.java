package com.ali.invwarn.inventory.service.impl;

import com.ali.invwarn.common.api.BizException;
import com.ali.invwarn.common.api.ResultCode;
import com.ali.invwarn.inventory.dto.AdjustStockReq;
import com.ali.invwarn.inventory.entity.Inventory;
import com.ali.invwarn.inventory.mapper.InventoryMapper;
import com.ali.invwarn.inventory.service.InventoryService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryServiceImpl implements InventoryService {

    private final InventoryMapper inventoryMapper;
    private final RocketMQTemplate rocketMQTemplate;

    private static final String TOPIC = "inv-stock-events";

    @Override
    @Transactional
    public Inventory consume(AdjustStockReq req) {
        Inventory inv = findOne(req);
        int after = inv.getCurrentQty() - req.getQty();
        if (after < 0) {
            throw new BizException(ResultCode.STOCK_NOT_ENOUGH, "库存不足，无法扣减");
        }
        inv.setCurrentQty(after);

        // demo avgDailySale update (real project should use 7d sliding window)
        inv.setAvgDailySale(inv.getAvgDailySale().max(BigDecimal.valueOf(0.01)));

        inventoryMapper.updateById(inv);

        publishEvent("CONSUME", inv, req.getQty());
        return inv;
    }

    @Override
    @Transactional
    public Inventory replenish(AdjustStockReq req) {
        Inventory inv = findOne(req);
        inv.setCurrentQty(inv.getCurrentQty() + req.getQty());
        inventoryMapper.updateById(inv);

        publishEvent("REPLENISH", inv, req.getQty());
        return inv;
    }

    @Override
    public List<Inventory> list(String skuCode, String nodeType, String nodeId) {
        LambdaQueryWrapper<Inventory> qw = new LambdaQueryWrapper<>();
        if (skuCode != null && !skuCode.isBlank()) qw.eq(Inventory::getSkuCode, skuCode);
        if (nodeType != null && !nodeType.isBlank()) qw.eq(Inventory::getNodeType, nodeType);
        if (nodeId != null && !nodeId.isBlank()) qw.eq(Inventory::getNodeId, nodeId);
        return inventoryMapper.selectList(qw);
    }

    private Inventory findOne(AdjustStockReq req) {
        LambdaQueryWrapper<Inventory> qw = new LambdaQueryWrapper<>();
        qw.eq(Inventory::getSkuCode, req.getSkuCode())
          .eq(Inventory::getNodeType, req.getNodeType())
          .eq(Inventory::getNodeId, req.getNodeId());
        Inventory inv = inventoryMapper.selectOne(qw);
        if (inv == null) {
            throw new BizException(ResultCode.NOT_FOUND, "未找到对应库存记录");
        }
        return inv;
    }

    private void publishEvent(String type, Inventory inv, int qty) {
        Map<String, Object> msg = new HashMap<>();
        msg.put("type", type);
        msg.put("skuCode", inv.getSkuCode());
        msg.put("nodeType", inv.getNodeType());
        msg.put("nodeId", inv.getNodeId());
        msg.put("qty", qty);

        rocketMQTemplate.convertAndSend(TOPIC, msg);
        log.info("published event to {}: {}", TOPIC, msg);
    }
}
