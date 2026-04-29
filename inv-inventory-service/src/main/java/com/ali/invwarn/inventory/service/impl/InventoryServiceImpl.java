package com.ali.invwarn.inventory.service.impl;

import com.ali.invwarn.common.api.BizException;
import com.ali.invwarn.common.api.ResultCode;
import com.ali.invwarn.inventory.dto.AdjustStockReq;
import com.ali.invwarn.inventory.entity.Inventory;
import com.ali.invwarn.inventory.mapper.InventoryMapper;
import com.ali.invwarn.inventory.service.InventoryService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.stream.Collectors;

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
        fillWarningStatus(inv);

        publishEvent("CONSUME", inv, req.getQty());
        return inv;
    }

    @Override
    @Transactional
    public Inventory replenish(AdjustStockReq req) {
        Inventory inv = findOne(req);
        inv.setCurrentQty(inv.getCurrentQty() + req.getQty());
        inventoryMapper.updateById(inv);
        fillWarningStatus(inv);

        publishEvent("REPLENISH", inv, req.getQty());
        return inv;
    }

    @Override
    public List<Inventory> list(String skuCode, String nodeType, String nodeId, String warningStatus) {
        LambdaQueryWrapper<Inventory> qw = new LambdaQueryWrapper<>();
        if (skuCode != null && !skuCode.isBlank()) qw.eq(Inventory::getSkuCode, skuCode);
        if (nodeType != null && !nodeType.isBlank()) qw.eq(Inventory::getNodeType, nodeType);
        if (nodeId != null && !nodeId.isBlank()) qw.eq(Inventory::getNodeId, nodeId);
        List<Inventory> list = inventoryMapper.selectList(qw);
        list.forEach(this::fillWarningStatus);

        if (warningStatus == null || warningStatus.isBlank()) {
            return list;
        }

        String normalizedStatus = warningStatus.trim().toUpperCase(Locale.ROOT);
        return list.stream()
                .filter(inv -> normalizedStatus.equals(inv.getWarningStatus()))
                .collect(Collectors.toList());
    }

    @Override
    public IPage<Inventory> page(long current, long size, String skuCode, String nodeType, String nodeId, String warningStatus) {
        long safeCurrent = Math.max(current, 1);
        long safeSize = Math.min(Math.max(size, 1), 100);
        LambdaQueryWrapper<Inventory> qw = buildQuery(skuCode, nodeType, nodeId);

        if (warningStatus == null || warningStatus.isBlank()) {
            IPage<Inventory> page = inventoryMapper.selectPage(new Page<>(safeCurrent, safeSize), qw);
            page.getRecords().forEach(this::fillWarningStatus);
            return page;
        }

        List<Inventory> filtered = inventoryMapper.selectList(qw);
        filtered.forEach(this::fillWarningStatus);
        String normalizedStatus = warningStatus.trim().toUpperCase(Locale.ROOT);
        filtered = filtered.stream()
                .filter(inv -> normalizedStatus.equals(inv.getWarningStatus()))
                .collect(Collectors.toList());

        int fromIndex = (int) Math.min((safeCurrent - 1) * safeSize, filtered.size());
        int toIndex = (int) Math.min(fromIndex + safeSize, filtered.size());
        Page<Inventory> page = new Page<>(safeCurrent, safeSize, filtered.size());
        page.setRecords(filtered.subList(fromIndex, toIndex));
        return page;
    }

    private Inventory findOne(AdjustStockReq req) {
        LambdaQueryWrapper<Inventory> qw = new LambdaQueryWrapper<Inventory>()
          .eq(Inventory::getSkuCode, req.getSkuCode())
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

    private LambdaQueryWrapper<Inventory> buildQuery(String skuCode, String nodeType, String nodeId) {
        LambdaQueryWrapper<Inventory> qw = new LambdaQueryWrapper<>();
        if (skuCode != null && !skuCode.isBlank()) qw.eq(Inventory::getSkuCode, skuCode);
        if (nodeType != null && !nodeType.isBlank()) qw.eq(Inventory::getNodeType, nodeType);
        if (nodeId != null && !nodeId.isBlank()) qw.eq(Inventory::getNodeId, nodeId);
        return qw;
    }

    private void fillWarningStatus(Inventory inv) {
        Integer cur = inv.getCurrentQty();
        Integer safe = inv.getSafeStock();
        if (cur == null || safe == null || safe <= 0 || cur >= safe) {
            inv.setWarningStatus("GREEN");
            return;
        }

        inv.setWarningStatus(cur * 2 < safe ? "RED" : "YELLOW");
    }
}
