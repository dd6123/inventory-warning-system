package com.ali.invwarn.warning.mq;

import com.ali.invwarn.warning.entity.AlertRecord;
import com.ali.invwarn.warning.entity.Inventory;
import com.ali.invwarn.warning.entity.TransferSuggestion;
import com.ali.invwarn.warning.mapper.AlertRecordMapper;
import com.ali.invwarn.warning.mapper.InventoryMapper;
import com.ali.invwarn.warning.mapper.TransferSuggestionMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
@RocketMQMessageListener(topic = "inv-stock-events", consumerGroup = "inv-warning-consumer")
public class StockEventListener implements RocketMQListener<Map<String, Object>> {

    private final InventoryMapper inventoryMapper;
    private final AlertRecordMapper alertRecordMapper;
    private final TransferSuggestionMapper transferSuggestionMapper;

    @Override
    public void onMessage(Map<String, Object> msg) {
        String skuCode = String.valueOf(msg.get("skuCode"));
        String nodeType = String.valueOf(msg.get("nodeType"));
        String nodeId = String.valueOf(msg.get("nodeId"));

        Inventory inv = inventoryMapper.selectOne(new LambdaQueryWrapper<Inventory>()
                .eq(Inventory::getSkuCode, skuCode)
                .eq(Inventory::getNodeType, nodeType)
                .eq(Inventory::getNodeId, nodeId));

        if (inv == null) {
            log.warn("inventory not found for event: {}", msg);
            return;
        }

        Integer safe = inv.getSafeStock();
        Integer cur = inv.getCurrentQty();

        // simple rule: cur < safe => alert, cur < safe*0.5 => RED else YELLOW
        if (safe != null && cur != null && cur < safe) {
            String level = (cur * 2 < safe) ? "RED" : "YELLOW";
            String text = (level.equals("RED"))
                    ? String.format("当前库存(%d)低于安全库存(%d)的50%%，紧急缺货！", cur, safe)
                    : String.format("当前库存(%d)低于安全库存(%d)，建议补货", cur, safe);

            AlertRecord ar = new AlertRecord();
            ar.setSkuCode(skuCode);
            ar.setNodeId(nodeId);
            ar.setAlertLevel(level);
            ar.setMessage(text);
            ar.setCreatedAt(LocalDateTime.now());

            alertRecordMapper.insert(ar);
            log.info("created alert: {}", ar);

            createTransferSuggestionIfPossible(inv, safe, cur);
        }
    }

    private void createTransferSuggestionIfPossible(Inventory target, int safe, int cur) {
        int shortage = safe - cur;
        if (shortage <= 0) {
            return;
        }

        Optional<Inventory> sourceOpt = findBestSource(target);
        if (sourceOpt.isEmpty()) {
            log.info("no transfer source found for {} {}", target.getSkuCode(), target.getNodeId());
            return;
        }

        Inventory source = sourceOpt.get();
        int surplus = source.getCurrentQty() - source.getSafeStock() * 2;
        int suggestedQty = Math.min(shortage, surplus);
        if (suggestedQty <= 0 || hasPendingSuggestion(source.getNodeId(), target.getNodeId(), target.getSkuCode())) {
            return;
        }

        TransferSuggestion suggestion = new TransferSuggestion();
        suggestion.setFromNode(source.getNodeId());
        suggestion.setToNode(target.getNodeId());
        suggestion.setSkuCode(target.getSkuCode());
        suggestion.setSuggestedQty(suggestedQty);
        suggestion.setStatus("PENDING");
        suggestion.setCreatedAt(LocalDateTime.now());
        transferSuggestionMapper.insert(suggestion);

        AlertRecord green = new AlertRecord();
        green.setSkuCode(target.getSkuCode());
        green.setNodeId(source.getNodeId());
        green.setAlertLevel("GREEN_SUGGESTION");
        green.setMessage(String.format("可向 %s 调剂库存 %d 件（%s 冗余量充足）",
                target.getNodeId(), suggestedQty, source.getNodeId()));
        green.setCreatedAt(LocalDateTime.now());
        alertRecordMapper.insert(green);

        log.info("created transfer suggestion: {}", suggestion);
    }

    private Optional<Inventory> findBestSource(Inventory target) {
        List<Inventory> candidates = inventoryMapper.selectList(new LambdaQueryWrapper<Inventory>()
                .eq(Inventory::getSkuCode, target.getSkuCode())
                .ne(Inventory::getNodeId, target.getNodeId())
                .in(Inventory::getNodeType, "WAREHOUSE", "SUPPLIER"));

        return candidates.stream()
                .filter(inv -> inv.getCurrentQty() != null && inv.getSafeStock() != null)
                .filter(inv -> inv.getCurrentQty() > inv.getSafeStock() * 2)
                .max(Comparator.comparingInt(inv -> inv.getCurrentQty() - inv.getSafeStock() * 2));
    }

    private boolean hasPendingSuggestion(String fromNode, String toNode, String skuCode) {
        Long count = transferSuggestionMapper.selectCount(new LambdaQueryWrapper<TransferSuggestion>()
                .eq(TransferSuggestion::getFromNode, fromNode)
                .eq(TransferSuggestion::getToNode, toNode)
                .eq(TransferSuggestion::getSkuCode, skuCode)
                .eq(TransferSuggestion::getStatus, "PENDING"));
        return count != null && count > 0;
    }
}
