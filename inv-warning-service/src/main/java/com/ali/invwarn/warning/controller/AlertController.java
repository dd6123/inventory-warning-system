package com.ali.invwarn.warning.controller;

import com.ali.invwarn.common.api.ApiResponse;
import com.ali.invwarn.warning.entity.AlertRecord;
import com.ali.invwarn.warning.entity.TransferSuggestion;
import com.ali.invwarn.warning.mapper.AlertRecordMapper;
import com.ali.invwarn.warning.mapper.TransferSuggestionMapper;
import com.ali.invwarn.warning.service.TransferSuggestionService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/warning")
@RequiredArgsConstructor
public class AlertController {

    private final AlertRecordMapper alertRecordMapper;
    private final TransferSuggestionMapper transferSuggestionMapper;
    private final TransferSuggestionService transferSuggestionService;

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

    @GetMapping("/suggestions")
    public ApiResponse<List<TransferSuggestion>> suggestions(
            @RequestParam(required = false) String skuCode,
            @RequestParam(required = false) String status
    ) {
        LambdaQueryWrapper<TransferSuggestion> qw = new LambdaQueryWrapper<>();
        if (skuCode != null && !skuCode.isBlank()) qw.eq(TransferSuggestion::getSkuCode, skuCode);
        if (status != null && !status.isBlank()) qw.eq(TransferSuggestion::getStatus, status);
        qw.orderByDesc(TransferSuggestion::getCreatedAt);
        return ApiResponse.ok(transferSuggestionMapper.selectList(qw));
    }

    @PostMapping("/suggestions/{id}/accept")
    public ApiResponse<TransferSuggestion> accept(@PathVariable Long id) {
        return ApiResponse.ok(transferSuggestionService.accept(id));
    }

    @PostMapping("/suggestions/{id}/reject")
    public ApiResponse<TransferSuggestion> reject(@PathVariable Long id) {
        return ApiResponse.ok(transferSuggestionService.reject(id));
    }
}
