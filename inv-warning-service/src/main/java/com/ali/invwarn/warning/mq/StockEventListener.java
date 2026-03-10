package com.ali.invwarn.warning.mq;

import com.ali.invwarn.warning.entity.AlertRecord;
import com.ali.invwarn.warning.entity.Inventory;
import com.ali.invwarn.warning.mapper.AlertRecordMapper;
import com.ali.invwarn.warning.mapper.InventoryMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
@RocketMQMessageListener(topic = "inv-stock-events", consumerGroup = "inv-warning-consumer")
public class StockEventListener implements RocketMQListener<Map<String, Object>> {

    private final InventoryMapper inventoryMapper;
    private final AlertRecordMapper alertRecordMapper;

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
        }
    }
}
