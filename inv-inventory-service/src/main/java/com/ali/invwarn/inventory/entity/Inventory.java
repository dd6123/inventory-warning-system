package com.ali.invwarn.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;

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

    @TableField(value = "safe_stock", insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER)
    private Integer safeStock; // generated column, read-only

    @TableField(exist = false)
    private String warningStatus; // RED / YELLOW / GREEN

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
