package com.ali.invwarn.warning.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("transfer_suggestion")
public class TransferSuggestion {
    private Long id;
    private String fromNode;
    private String toNode;
    private String skuCode;
    private Integer suggestedQty;
    private String status; // PENDING / ACCEPTED / REJECTED
    private LocalDateTime createdAt;
}
