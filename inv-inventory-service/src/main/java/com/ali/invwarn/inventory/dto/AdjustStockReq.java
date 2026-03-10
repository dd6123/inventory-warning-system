package com.ali.invwarn.inventory.dto;

import lombok.Data;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

@Data
public class AdjustStockReq {

    @NotBlank
    private String skuCode;

    @NotBlank
    private String nodeType;

    @NotBlank
    private String nodeId;

    @NotNull
    @Min(1)
    private Integer qty;
}
