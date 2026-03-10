package com.ali.invwarn.warning.controller;

import com.ali.invwarn.common.api.ApiResponse;
import com.ali.invwarn.warning.entity.AlertRecord;
import com.ali.invwarn.warning.mapper.AlertRecordMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/warning")
@RequiredArgsConstructor
public class AlertController {

    private final AlertRecordMapper alertRecordMapper;

    @GetMapping("/alerts")
    public ApiResponse<List<AlertRecord>> list(
            @RequestParam(required = false) String skuCode,
            @RequestParam(required = false) String nodeId
    ) {
        LambdaQueryWrapper<AlertRecord> qw = new LambdaQueryWrapper<>();
        if (skuCode != null && !skuCode.isBlank()) qw.eq(AlertRecord::getSkuCode, skuCode);
        if (nodeId != null && !nodeId.isBlank()) qw.eq(AlertRecord::getNodeId, nodeId);
        qw.orderByDesc(AlertRecord::getCreatedAt);
        return ApiResponse.ok(alertRecordMapper.selectList(qw));
    }
}
