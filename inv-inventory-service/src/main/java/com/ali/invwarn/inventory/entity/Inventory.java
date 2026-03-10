package com.ali.invwarn.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_inventory")
public class Inventory {
    private Long id;

    private String skuCode;
    private String nodeType;  // SUPPLIER / WAREHOUSE / STORE
    private String nodeId;

    private Integer currentQty;
    private BigDecimal avgDailySale;
    private Integer leadTime;

    private Integer safeStock; // generated column

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
