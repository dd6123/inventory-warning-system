package com.ali.invwarn.warning.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("alert_record")
public class AlertRecord {
    private Long id;
    private String skuCode;
    private String nodeId;
    private String alertLevel; // RED / YELLOW / GREEN_SUGGESTION
    private String message;
    private LocalDateTime createdAt;
}
