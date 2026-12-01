package com.asc.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ExchangeDTO {

    @NotNull(message = "请选择学生")
    private Long studentId;

    @NotNull(message = "请选择奖品")
    private Long prizeId;

    private Long pickupId;
}
