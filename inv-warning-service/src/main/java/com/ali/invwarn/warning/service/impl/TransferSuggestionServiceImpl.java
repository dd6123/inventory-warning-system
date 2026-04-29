package com.ali.invwarn.warning.service.impl;

import com.ali.invwarn.common.api.BizException;
import com.ali.invwarn.common.api.ResultCode;
import com.ali.invwarn.warning.entity.Inventory;
import com.ali.invwarn.warning.entity.TransferSuggestion;
import com.ali.invwarn.warning.mapper.InventoryMapper;
import com.ali.invwarn.warning.mapper.TransferSuggestionMapper;
import com.ali.invwarn.warning.service.TransferSuggestionService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TransferSuggestionServiceImpl implements TransferSuggestionService {

    private final TransferSuggestionMapper transferSuggestionMapper;
    private final InventoryMapper inventoryMapper;

    @Override
    @Transactional
    public TransferSuggestion accept(Long id) {
        TransferSuggestion suggestion = findPending(id);
        Inventory from = findInventory(suggestion.getSkuCode(), suggestion.getFromNode());
        Inventory to = findInventory(suggestion.getSkuCode(), suggestion.getToNode());

        int qty = suggestion.getSuggestedQty();
        if (from.getCurrentQty() == null || from.getCurrentQty() < qty) {
            throw new BizException(ResultCode.STOCK_NOT_ENOUGH, "调出方库存不足，无法接受调剂建议");
        }

        from.setCurrentQty(from.getCurrentQty() - qty);
        to.setCurrentQty((to.getCurrentQty() == null ? 0 : to.getCurrentQty()) + qty);
        inventoryMapper.updateById(from);
        inventoryMapper.updateById(to);

        suggestion.setStatus("ACCEPTED");
        transferSuggestionMapper.updateById(suggestion);
        return suggestion;
    }

    @Override
    @Transactional
    public TransferSuggestion reject(Long id) {
        TransferSuggestion suggestion = findPending(id);
        suggestion.setStatus("REJECTED");
        transferSuggestionMapper.updateById(suggestion);
        return suggestion;
    }

    private TransferSuggestion findPending(Long id) {
        TransferSuggestion suggestion = transferSuggestionMapper.selectById(id);
        if (suggestion == null) {
            throw new BizException(ResultCode.NOT_FOUND, "未找到调剂建议");
        }
        if (!"PENDING".equals(suggestion.getStatus())) {
            throw new BizException(ResultCode.BAD_REQUEST, "只能处理待处理状态的调剂建议");
        }
        return suggestion;
    }

    private Inventory findInventory(String skuCode, String nodeId) {
        Inventory inventory = inventoryMapper.selectOne(new LambdaQueryWrapper<Inventory>()
                .eq(Inventory::getSkuCode, skuCode)
                .eq(Inventory::getNodeId, nodeId));
        if (inventory == null) {
            throw new BizException(ResultCode.NOT_FOUND, "未找到调剂节点库存记录");
        }
        return inventory;
    }
}
