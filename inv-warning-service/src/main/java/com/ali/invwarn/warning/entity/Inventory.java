package com.ali.invwarn.warning.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("t_inventory")
public class Inventory {
    private Long id;
    private String skuCode;
    private String nodeType;
    private String nodeId;
    private Integer currentQty;
    private BigDecimal avgDailySale;
    private Integer leadTime;

    @TableField(value = "safe_stock", insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER)
    private Integer safeStock;
}
